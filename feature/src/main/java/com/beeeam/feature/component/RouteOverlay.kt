package com.beeeam.feature.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.beeeam.domain.model.GeoPoint
import com.beeeam.domain.model.LocationPoint
import com.beeeam.feature.util.AccentOrange
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMapComposable
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberUpdatedMarkerState

/**
 * 지도 위에 그리는 러닝 경로. `GoogleMap` 의 content 안에서 쓴다.
 *
 * 구간마다 선을 따로 그려서, 일시정지한 사이(이전 구간의 끝 → 다음 구간의 처음)는 이어지지 않고 끊겨 보인다.
 * 지점이 하나뿐이라 선이 그려지지 않는 기록도 어디서 기록했는지 보이도록 시작점에는 항상 점을 찍는다.
 *
 * @param showEnd 끝점을 표시할지 여부. 러닝 중처럼 끝점 대신 현재 위치를 따로 표시할 때는 false.
 */
@Composable
@GoogleMapComposable
internal fun RouteOverlay(segments: List<List<LocationPoint>>, showEnd: Boolean) {
    segments.forEach { segment ->
        val line = remember(segment) { segment.map { it.point.toLatLng() } }
        Polyline(points = line, color = AccentOrange, width = ROUTE_WIDTH)
    }
    val start = segments.firstNotNullOfOrNull { it.firstOrNull() } ?: return
    val end = segments.last { it.isNotEmpty() }.last()
    // 끝점을 먼저 그려서, 지점이 하나뿐이거나 출발한 곳으로 돌아온 경우에도 시작 표시가 위에 보이게 한다.
    if (showEnd && end != start) EndPoint(position = end.point.toLatLng())
    RoutePoint(position = start.point.toLatLng(), color = StartColor)
}

/** 확대 정도와 상관없이 같은 크기로 보이는 경로 위의 점. */
@Composable
@GoogleMapComposable
private fun RoutePoint(position: LatLng, color: Color) {
    MarkerComposable(state = rememberUpdatedMarkerState(position), anchor = CenterAnchor) { Dot(color) }
}

/** 현재 위치. 경로의 점과 구분되도록 둘레에 옅은 원을 두르고, 시작점과 겹쳐도 위에 보이게 한다. */
@Composable
@GoogleMapComposable
internal fun CurrentLocationPoint(position: LatLng) {
    MarkerComposable(state = rememberUpdatedMarkerState(position), anchor = CenterAnchor, zIndex = 1f) { HaloDot() }
}

/** 경로의 끝점. 달리다 멈춘 곳이라 러닝 중의 현재 위치와 같은 모양으로 그린다. */
@Composable
@GoogleMapComposable
private fun EndPoint(position: LatLng) {
    MarkerComposable(state = rememberUpdatedMarkerState(position), anchor = CenterAnchor) { HaloDot() }
}

@Composable
private fun HaloDot() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(HALO_SIZE)
            .background(AccentOrange.copy(alpha = 0.25f), CircleShape),
    ) {
        Dot(AccentOrange)
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        modifier = Modifier
            .size(POINT_SIZE)
            .background(color, CircleShape)
            .border(POINT_BORDER, Color.White, CircleShape),
    )
}

/**
 * 경로 전체가 보이게 카메라를 옮긴다. 지점이 없으면 그대로 둔다.
 *
 * 지도 크기를 알아야 하므로 지도가 로드된 뒤(`onMapLoaded`)에 부른다.
 *
 * @param paddingPx 경로와 지도 가장자리 사이의 여백. 양쪽 여백을 뺀 자리가 남지 않으면 예외가 난다.
 */
internal fun CameraPositionState.moveToRoute(segments: List<List<LocationPoint>>, paddingPx: Int) {
    val points = segments.flatten()
    if (points.isEmpty()) return
    val bounds = LatLngBounds.builder().apply { points.forEach { include(it.point.toLatLng()) } }.build()
    move(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx))
    // 지점이 하나뿐이거나 아주 짧은 경로는 최대로 확대되므로 적당한 거리로 되돌린다.
    if (position.zoom > ROUTE_MAX_ZOOM) move(CameraUpdateFactory.zoomTo(ROUTE_MAX_ZOOM))
}

internal fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

/** 경로 전체를 보여 줄 때 경로와 지도 가장자리 사이의 여백. */
internal val RoutePadding = 48.dp

private val CenterAnchor = Offset(0.5f, 0.5f)

// 주황색 경로선 위에서도 출발점이 구분되도록 검정에 가까운 색으로 찍는다.
private val StartColor = Color(0xFF18181B)
private const val ROUTE_WIDTH = 12f
private const val ROUTE_MAX_ZOOM = 17f
private val POINT_SIZE = 16.dp
private val POINT_BORDER = 3.dp
private val HALO_SIZE = 40.dp
