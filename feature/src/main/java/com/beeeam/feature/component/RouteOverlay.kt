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
import com.beeeam.feature.util.WorkColor
import com.google.android.gms.maps.model.LatLng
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
 * @param endColor 끝점의 색. 러닝 중처럼 끝점 대신 현재 위치를 따로 표시할 때는 null.
 */
@Composable
@GoogleMapComposable
internal fun RouteOverlay(segments: List<List<LocationPoint>>, endColor: Color?) {
    segments.forEach { segment ->
        val line = remember(segment) { segment.map { it.point.toLatLng() } }
        Polyline(points = line, color = AccentOrange, width = ROUTE_WIDTH)
    }
    val start = segments.firstNotNullOfOrNull { it.firstOrNull() } ?: return
    val end = segments.last { it.isNotEmpty() }.last()
    // 끝점을 먼저 그려서, 지점이 하나뿐이거나 출발한 곳으로 돌아온 경우에도 시작 표시가 위에 보이게 한다.
    if (endColor != null && end != start) RoutePoint(position = end.point.toLatLng(), color = endColor)
    RoutePoint(position = start.point.toLatLng(), color = WorkColor)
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
    MarkerComposable(state = rememberUpdatedMarkerState(position), anchor = CenterAnchor, zIndex = 1f) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(HALO_SIZE)
                .background(AccentOrange.copy(alpha = 0.25f), CircleShape),
        ) {
            Dot(AccentOrange)
        }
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

internal fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

private val CenterAnchor = Offset(0.5f, 0.5f)
private const val ROUTE_WIDTH = 12f
private val POINT_SIZE = 16.dp
private val POINT_BORDER = 3.dp
private val HALO_SIZE = 40.dp
