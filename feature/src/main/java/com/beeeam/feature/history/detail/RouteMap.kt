package com.beeeam.feature.history.detail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.beeeam.domain.model.LocationPoint
import com.beeeam.feature.component.RouteOverlay
import com.beeeam.feature.component.RoutePadding
import com.beeeam.feature.component.moveToRoute
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * 기록의 경로를 그린 지도. 카메라는 경로 전체가 보이게 맞춘다.
 *
 * @param contentPadding 지도 위를 덮는 버튼이나 패널의 자리. 경로가 그 아래로 숨지 않게 카메라를 맞출 때 뺀다.
 * @param recenterRequest 값이 바뀔 때마다 경로 전체가 보이도록 카메라를 되돌린다. 지도를 움직인 뒤 내 위치 버튼으로 돌아올 때 쓴다.
 */
@Composable
internal fun RouteMap(
    segments: List<List<LocationPoint>>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    recenterRequest: Int = 0,
) {
    val cameraPositionState = rememberCameraPositionState()
    val paddingPx = with(LocalDensity.current) { RoutePadding.roundToPx() }

    // 처음 한 번은 지도 크기가 정해진 onMapLoaded 에서 맞추므로, 그 뒤의 요청만 처리한다.
    LaunchedEffect(recenterRequest) {
        if (recenterRequest > 0) cameraPositionState.moveToRoute(segments, paddingPx)
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        contentPadding = contentPadding,
        uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
        // 지도 크기가 정해진 뒤에야 경로에 맞춰 카메라를 옮길 수 있다.
        onMapLoaded = { cameraPositionState.moveToRoute(segments, paddingPx) },
    ) {
        RouteOverlay(segments = segments, showEnd = true)
    }
}
