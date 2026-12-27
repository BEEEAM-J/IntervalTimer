package com.beeeam.feature.util

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** 화면이 보이는 동안 상태바 아이콘을 어두운 배경에 맞게 밝은 색으로 바꾼다. 화면이 사라지면 원래대로 되돌린다. */
@Composable
internal fun LightStatusBarIconsEffect() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    DisposableEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        val previous = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = previous }
    }
}

/** 화면이 보이는 동안 내비게이션 바 아이콘을 어두운 배경에 맞게 밝은 색으로 바꾼다. 화면이 사라지면 원래대로 되돌린다. */
@Composable
internal fun LightNavigationBarIconsEffect() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    DisposableEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        val previous = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightNavigationBars = false
        onDispose { controller.isAppearanceLightNavigationBars = previous }
    }
}
