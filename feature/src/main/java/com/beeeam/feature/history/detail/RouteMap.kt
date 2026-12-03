package com.beeeam.feature.history.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.beeeam.domain.model.GeoPoint
import com.beeeam.domain.model.LocationPoint
import com.beeeam.feature.util.AccentOrange
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * 기록의 경로를 그린 지도. 카메라는 경로 전체가 보이게 맞춘다.
 *
 * 구간마다 선을 따로 그려서, 일시정지한 사이(이전 구간의 끝 → 다음 구간의 처음)는 이어지지 않고 끊겨 보인다.
 */
@Composable
internal fun RouteMap(segments: List<List<LocationPoint>>, modifier: Modifier = Modifier) {
    val lines = remember(segments) { segments.map { segment -> segment.map { it.point.toLatLng() } } }
    val cameraPositionState = rememberCameraPositionState()
    val paddingPx = with(LocalDensity.current) { ROUTE_PADDING.roundToPx() }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
        // 지도 크기가 정해진 뒤에야 경로에 맞춰 카메라를 옮길 수 있다.
        onMapLoaded = {
            val points = lines.flatten()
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
    }
}

private fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

private val ROUTE_PADDING = 48.dp
private const val ROUTE_WIDTH = 12f
private const val MAX_ZOOM = 17f
