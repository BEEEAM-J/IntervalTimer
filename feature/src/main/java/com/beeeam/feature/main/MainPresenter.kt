package com.beeeam.feature.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.onNavEvent
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject

/**
 * @param navigator 앱 루트의 navigator. 탭 화면이 요청한 이동(상세 화면 열기 등)을 대신 처리한다.
 */
@AssistedInject
class MainPresenter(
    @Assisted private val navigator: Navigator,
) : Presenter<MainScreen.State> {
    @Composable
    override fun present(): MainScreen.State {
        // 앱을 새로 켜면 러닝 탭부터 보여 준다. 화면 회전이나 프로세스 복원 때는 rememberSaveable 이 마지막 탭을 되살린다.
        var selectedTab by rememberSaveable { mutableStateOf(MainTab.RECORD) }
        return MainScreen.State(
            tabs = MainTab.entries,
            selectedTab = selectedTab,
        ) { event ->
            when (event) {
                is MainScreen.Event.TabSelected -> selectedTab = event.tab
                is MainScreen.Event.ChildNav -> navigator.onNavEvent(event.navEvent)
            }
        }
    }

    @CircuitInject(MainScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): MainPresenter
    }
}
