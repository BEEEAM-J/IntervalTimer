package com.beeeam.feature.history.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.beeeam.domain.model.GeoPoint
import com.beeeam.domain.model.LocationPoint
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeDeep
import com.beeeam.feature.util.WorkColor
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * 기록의 경로를 그린 지도. 카메라는 경로 전체가 보이게 맞춘다.
 *
 * 구간마다 선을 따로 그려서, 일시정지한 사이(이전 구간의 끝 → 다음 구간의 처음)는 이어지지 않고 끊겨 보인다.
 * 시작점과 끝점에는 점을 찍는다. 지점이 하나뿐이라 선이 그려지지 않는 기록도 어디서 기록했는지 보이게 하기 위해서다.
 */
@Composable
internal fun RouteMap(segments: List<List<LocationPoint>>, modifier: Modifier = Modifier) {
    val lines = remember(segments) { segments.map { segment -> segment.map { it.point.toLatLng() } } }
    val points = remember(lines) { lines.flatten() }
    val cameraPositionState = rememberCameraPositionState()
    val paddingPx = with(LocalDensity.current) { ROUTE_PADDING.roundToPx() }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
        // 지도 크기가 정해진 뒤에야 경로에 맞춰 카메라를 옮길 수 있다.
        onMapLoaded = {
            if (points.isEmpty()) return@GoogleMap
            val bounds = LatLngBounds.builder().apply { points.forEach(::include) }.build()
            cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx))
            // 지점이 하나뿐이거나 아주 짧은 경로는 최대로 확대되므로 적당한 거리로 되돌린다.
            if (cameraPositionState.position.zoom > MAX_ZOOM) {
                cameraPositionState.move(CameraUpdateFactory.zoomTo(MAX_ZOOM))
            }
        },
    ) {
        lines.forEach { line ->
            Polyline(points = line, color = AccentOrange, width = ROUTE_WIDTH)
        }
        val start = points.firstOrNull() ?: return@GoogleMap
        // 끝점을 먼저 그려서, 지점이 하나뿐이거나 출발한 곳으로 돌아온 경우에도 시작 표시가 위에 보이게 한다.
        if (points.size > 1) RoutePoint(position = points.last(), color = AccentOrangeDeep)
        RoutePoint(position = start, color = WorkColor)
    }
}

/** 확대 정도와 상관없이 같은 크기로 보이는 경로 위의 점. */
@Composable
private fun RoutePoint(position: LatLng, color: Color) {
    val state = remember(position) { MarkerState(position = position) }
    MarkerComposable(state = state, anchor = Offset(0.5f, 0.5f)) {
        Box(
            modifier = Modifier
                .size(POINT_SIZE)
                .background(color, CircleShape)
                .border(POINT_BORDER, Color.White, CircleShape),
        )
    }
}

private fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

private val ROUTE_PADDING = 48.dp
private const val ROUTE_WIDTH = 12f
private const val MAX_ZOOM = 17f
private val POINT_SIZE = 16.dp
private val POINT_BORDER = 3.dp
