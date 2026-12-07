package com.beeeam.feature.history.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.beeeam.domain.model.LocationPoint
import com.beeeam.feature.component.RouteOverlay
import com.beeeam.feature.component.RoutePadding
import com.beeeam.feature.component.moveToRoute
import com.beeeam.feature.util.AccentOrangeDeep
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * 기록의 경로를 그린 지도. 카메라는 경로 전체가 보이게 맞춘다.
 */
@Composable
internal fun RouteMap(segments: List<List<LocationPoint>>, modifier: Modifier = Modifier) {
    val cameraPositionState = rememberCameraPositionState()
    val paddingPx = with(LocalDensity.current) { RoutePadding.roundToPx() }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
        // 지도 크기가 정해진 뒤에야 경로에 맞춰 카메라를 옮길 수 있다.
        onMapLoaded = { cameraPositionState.moveToRoute(segments, paddingPx) },
    ) {
        RouteOverlay(segments = segments, endColor = AccentOrangeDeep)
    }
}
