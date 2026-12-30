package com.beeeam.feature.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 탭 화면이 메인 화면의 바텀바 표시 여부를 바꿀 때 사용한다. 인자는 표시 여부. */
internal val LocalBottomBarVisibility = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

/**
 * 바텀바 뒤까지 그리는 탭 화면([MainTab.drawsBehindBottomBar])이 아래쪽에서 비워야 할 높이.
 * 바텀바가 보이면 바텀바 높이, 숨기면 내비게이션 바 높이다. 바텀바가 숨거나 나타나는 동안 함께 바뀐다.
 */
internal val LocalBottomBarInset = compositionLocalOf<Dp> { 0.dp }

/** [hidden] 이 true 인 동안 바텀바를 숨긴다. 화면이 사라지면 다시 보이게 한다. */
@Composable
internal fun HideBottomBarEffect(hidden: Boolean) {
    val setVisible = LocalBottomBarVisibility.current
    DisposableEffect(hidden, setVisible) {
        setVisible(!hidden)
        onDispose { setVisible(true) }
    }
}
