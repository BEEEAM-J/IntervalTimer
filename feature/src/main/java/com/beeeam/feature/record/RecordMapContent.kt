package com.beeeam.feature.record

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.beeeam.domain.model.GeoPoint
import com.beeeam.domain.model.LocationPoint
import com.beeeam.domain.model.RunningGoalSetting
import com.beeeam.domain.model.TrackingState
import com.beeeam.feature.component.CurrentLocationPoint
import com.beeeam.feature.component.RouteOverlay
import com.beeeam.feature.component.RoutePadding
import com.beeeam.feature.component.moveToRoute
import com.beeeam.feature.component.toLatLng
import com.beeeam.feature.main.HideBottomBarEffect
import com.beeeam.feature.main.LocalBottomBarInset
import com.beeeam.feature.record.RunningRecordScreen.Event
import com.beeeam.feature.record.component.GoalCard
import com.beeeam.feature.record.component.LocationUnavailableBanner
import com.beeeam.feature.record.component.MyLocationButton
import com.beeeam.feature.record.component.TrackingPanel
import com.beeeam.feature.record.component.StartButton
import com.beeeam.feature.util.AccentOrange
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.roundToInt

/**
 * 위치 권한이 허용된 상태의 화면. 지도에 내 위치와 달린 경로를 표시한다.
 * 카메라는 내 위치를 따라가다가, 사용자가 지도를 직접 움직이면 멈추고 내 위치 버튼을 누르면 다시 따라간다.
 * 러닝을 마치면 달린 경로 전체를 보여 준다.
 * 시작 전에는 지도 가운데에 목표 카드를, 바텀바 위에 시작 버튼을 띄운다. 시작하면 기록 카드를 아래쪽에 띄운다. (v2 디자인, #61)
 * 지도는 바텀바 뒤까지 이어지고, 카메라는 카드에 가리지 않는 위쪽 영역을 기준으로 맞춘다.
 *
 * 러닝을 시작하면 완료 화면을 확인할 때까지 바텀바를 숨긴다. 권한 안내 화면에는 종료 버튼이 없어
 * 거기서도 숨기면 다른 탭으로 나갈 수 없으므로, 패널이 보이는 이 화면에서만 숨긴다.
 *
 * @param onStartTracking 기록 시작. 알림 권한 요청이 필요해 Ui 가 처리하므로 이벤트가 아니라 콜백으로 받는다.
 */
@Composable
internal fun RecordMapContent(
    location: CurrentLocation,
    tracking: TrackingState,
    goal: RunningGoalSetting,
    onStartTracking: () -> Unit,
    eventSink: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    HideBottomBarEffect(hidden = tracking != TrackingState.Idle)

    val cameraPositionState = rememberCameraPositionState {
        // 이미 찾은 위치가 있으면(탭을 이동했다 돌아온 경우 등) 기본 위치를 거치지 않고 바로 그곳에서 시작한다.
        val start = (location as? CurrentLocation.Found)?.point?.toLatLng() ?: DEFAULT_LOCATION
        val zoom = if (location is CurrentLocation.Found) LOCATION_ZOOM else DEFAULT_ZOOM
        position = CameraPosition.fromLatLngZoom(start, zoom)
    }

    val route = tracking.route()
    val currentPoint = currentPoint(location, tracking)
    val isFinished = tracking is TrackingState.Finished
    // 러닝을 시작하면 지도를 움직여 둔 상태였더라도 다시 따라가고, 마치면 멈춘다. 일시정지·재개는 보던 곳을 그대로 둔다.
    // 마치는 순간 따라가기가 한 번 더 실행되면 아래의 경로 전체 보기를 덮으므로, 이펙트가 아니라 키로 바로 바꾼다.
    val followingState = remember(tracking == TrackingState.Idle, isFinished) { mutableStateOf(!isFinished) }
    var isFollowing by followingState
    var isMapLoaded by remember { mutableStateOf(false) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    // 지도 위에 뜬 카드의 위쪽 끝(지도 기준 y). 그 아래는 카드와 버튼에 가려지므로, 카메라와 구글 로고를 그 위쪽에 맞춘다.
    var coveredTop by remember { mutableIntStateOf(0) }
    var mapTopInRoot by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val coveredHeight = with(density) { (mapSize.height - coveredTop).coerceAtLeast(0).toDp() }
    val bottomInset = LocalBottomBarInset.current

    LaunchedEffect(isFinished, isMapLoaded) {
        if (!isFinished || !isMapLoaded) return@LaunchedEffect
        val padding = with(density) {
            // 화면 분할처럼 지도가 낮으면 여백을 뺀 자리가 없어 예외가 나므로, 카드에 가리지 않는 지도 크기에 맞춰 줄인다.
            val visibleHeight = coveredTop
            minOf(RoutePadding.roundToPx(), minOf(mapSize.width, visibleHeight) / 4)
        }
        if (padding > 0) cameraPositionState.moveToRoute(route, padding)
    }
    LaunchedEffect(cameraPositionState, followingState) {
        snapshotFlow {
            cameraPositionState.isMoving && cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE
        }.collect { isMovedByUser -> if (isMovedByUser) isFollowing = false }
    }
    LaunchedEffect(currentPoint, isFollowing) {
        if (currentPoint == null || !isFollowing) return@LaunchedEffect
        // 더 가까이 확대해 둔 상태면 그 확대를 유지한다.
        val zoom = maxOf(cameraPositionState.position.zoom, LOCATION_ZOOM)
        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(currentPoint.toLatLng(), zoom))
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { mapSize = it }
                .onGloballyPositioned { mapTopInRoot = it.positionInRoot().y.roundToInt() },
            onMapLoaded = { isMapLoaded = true },
            cameraPositionState = cameraPositionState,
            // 내 위치는 디자인에 맞춘 점과 버튼으로 직접 보여 준다.
            uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
            // 카드에 가려지는 만큼 비워, 내 위치와 경로가 카드 위쪽에 오고 구글 로고가 가려지지 않게 한다.
            contentPadding = PaddingValues(bottom = coveredHeight),
        ) {
            RouteOverlay(segments = route, showEnd = isFinished)
            // 완료 화면에서는 경로의 끝점을 보여 주므로, 경로가 있으면 현재 위치는 따로 표시하지 않는다.
            if (currentPoint != null && !(isFinished && route.isNotEmpty())) {
                CurrentLocationPoint(position = currentPoint.toLatLng())
            }
        }
        when (location) {
            CurrentLocation.Loading -> CircularProgressIndicator(
                color = AccentOrange,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp),
            )
            CurrentLocation.Unavailable -> LocationUnavailableBanner(
                onRetry = { eventSink(Event.RefreshLocation) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
            )
            CurrentLocation.Idle, is CurrentLocation.Found -> Unit
        }
        // 카드의 위쪽 끝을 지도 기준 y 로 알린다.
        val reportTop = Modifier.onGloballyPositioned { coveredTop = it.positionInRoot().y.roundToInt() - mapTopInRoot }
        val myLocationButton: @Composable (Modifier) -> Unit = { buttonModifier ->
            MyLocationButton(
                onClick = {
                    isFollowing = true
                    if (location !is CurrentLocation.Found) eventSink(Event.RefreshLocation)
                },
                modifier = buttonModifier,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, bottom = bottomInset + 16.dp),
        ) {
            if (tracking == TrackingState.Idle) {
                // 목표 카드는 시작 버튼 위 지도 영역의 세로 가운데에 둔다.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    GoalCard(
                        goal = goal,
                        onSelectType = { eventSink(Event.SelectGoalType(it)) },
                        onIncrease = { eventSink(Event.IncreaseGoal) },
                        onDecrease = { eventSink(Event.DecreaseGoal) },
                        onSelectDistance = { eventSink(Event.SelectGoalDistance(it)) },
                        onSelectDuration = { eventSink(Event.SelectGoalDuration(it)) },
                        modifier = reportTop.align(Alignment.Center),
                    )
                    myLocationButton(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 16.dp),
                    )
                }
                StartButton(onClick = onStartTracking)
            } else {
                Spacer(modifier = Modifier.weight(1f))
                myLocationButton(
                    Modifier
                        .align(Alignment.End)
                        .padding(bottom = 16.dp),
                )
                TrackingPanel(
                    tracking = tracking,
                    onPause = { eventSink(Event.PauseTracking) },
                    onResume = { eventSink(Event.ResumeTracking) },
                    onStop = { eventSink(Event.StopTracking) },
                    onConfirm = { eventSink(Event.ConfirmFinished) },
                    modifier = reportTop,
                )
            }
        }
    }
}

private fun TrackingState.route(): List<List<LocationPoint>> = when (this) {
    TrackingState.Idle -> emptyList()
    is TrackingState.Running -> session.segments
    is TrackingState.Paused -> session.segments
    is TrackingState.Finished -> session.segments
}

/**
 * 지도에 표시할 내 위치.
 *
 * 러닝 중에는 경로에 마지막으로 더한 지점을 쓴다. 노이즈를 거른 위치라 GPS 가 튀어도 점이 경로에서 벗어나지 않는다.
 * 재개한 직후처럼 이번 구간에 아직 지점이 없으면 기기가 알려 준 위치를 쓴다.
 */
private fun currentPoint(location: CurrentLocation, tracking: TrackingState): GeoPoint? {
    val lastRecorded = (tracking as? TrackingState.Running)?.session?.segments?.lastOrNull()?.lastOrNull()
    return lastRecorded?.point ?: (location as? CurrentLocation.Found)?.point
}

/** 위치를 아직 찾지 못했을 때 보여줄 기본 위치. (서울시청) */
private val DEFAULT_LOCATION = LatLng(37.5665, 126.9780)
private const val DEFAULT_ZOOM = 10f
private const val LOCATION_ZOOM = 16f
