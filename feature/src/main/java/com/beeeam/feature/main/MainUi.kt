package com.beeeam.feature.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.beeeam.feature.main.component.MainBottomBar
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.LightNavigationBarIconsEffect
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.CircuitContent
import com.slack.circuit.retained.rememberRetainedStateHolder
import dev.zacsweers.metro.AppScope

@CircuitInject(MainScreen::class, AppScope::class)
@Composable
fun MainUi(state: MainScreen.State, modifier: Modifier = Modifier) {
    // 탭을 이동해도 각 화면의 retained 상태(진행 중인 타이머 등)를 유지한다.
    val retainedStateHolder = rememberRetainedStateHolder()
    // 운동 중처럼 탭 이동을 막아야 하는 화면에서 바텀바를 숨긴다. (HideBottomBarEffect)
    var bottomBarVisible by remember { mutableStateOf(true) }
    val setBottomBarVisible = remember { { visible: Boolean -> bottomBarVisible = visible } }
    // 어느 탭에서나 내비게이션 바 자리에 어두운 바텀바 배경이 깔린다.
    LightNavigationBarIconsEffect()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        // 상태바 뒤에 보이는 배경. 모든 탭이 어두운 v2 디자인이다.
        containerColor = DarkBackground,
        bottomBar = {
            AnimatedVisibility(visible = bottomBarVisible) {
                MainBottomBar(
                    tabs = state.tabs,
                    selectedTab = state.selectedTab,
                    transparent = state.selectedTab.drawsBehindBottomBar,
                    onTabSelected = { state.eventSink(MainScreen.Event.TabSelected(it)) },
                )
            }
        },
    ) { innerPadding ->
        val behindBottomBar = state.selectedTab.drawsBehindBottomBar
        CompositionLocalProvider(
            LocalBottomBarVisibility provides setBottomBarVisible,
            LocalBottomBarInset provides innerPadding.calculateBottomPadding(),
        ) {
            retainedStateHolder.RetainedStateProvider(key = state.selectedTab.name) {
                // 탭 화면의 이동 요청은 메인 화면으로 올려 루트 백스택에 쌓는다. 그래서 상세 화면은 탭과 바텀바 위를 덮는다.
                CircuitContent(
                    screen = state.selectedTab.screen,
                    modifier = Modifier
                        .fillMaxSize()
                        // 바텀바 뒤까지 그리는 탭은 위쪽(상태바)만 비우고, 아래는 화면이 LocalBottomBarInset 으로 직접 비운다.
                        .padding(if (behindBottomBar) PaddingValues(top = innerPadding.calculateTopPadding()) else innerPadding),
                    onNavEvent = { state.eventSink(MainScreen.Event.ChildNav(it)) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MainBottomBarPreview() {
    MaterialTheme {
        MainBottomBar(tabs = MainTab.entries, selectedTab = MainTab.TIMER, onTabSelected = {})
    }
}