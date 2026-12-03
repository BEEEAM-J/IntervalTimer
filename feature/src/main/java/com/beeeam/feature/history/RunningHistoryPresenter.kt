package com.beeeam.feature.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.beeeam.domain.model.RunningSummary
import com.beeeam.domain.repository.RunningRepository
import com.beeeam.feature.history.RunningHistoryScreen.Event
import com.beeeam.feature.history.RunningHistoryScreen.State
import com.beeeam.feature.history.detail.RunningRecordDetailScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * @param navigator 상세 화면을 열 때 쓴다. 탭 화면이라 이동 요청은 메인 화면을 거쳐 루트 백스택에 쌓인다.
 */
@AssistedInject
class RunningHistoryPresenter(
    @Assisted private val navigator: Navigator,
    private val runningRepository: RunningRepository,
) : Presenter<State> {

    @Composable
    override fun present(): State {
        // 탭을 이동했다 돌아와도 다시 불러오는 동안 빈 화면이 보이지 않도록 마지막 목록을 유지한다.
        var records by rememberRetained { mutableStateOf<List<RunningSummary>?>(null) }
        var isRefreshing by rememberRetained { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        // 목록은 경로 없이 요약만 읽는다. 저장하거나 지우면 새 목록이 다시 오므로 평소에는 이것만으로 최신 상태다.
        val summaries = remember { runningRepository.summaries() }
        LaunchedEffect(summaries) {
            summaries.collect { records = it }
        }

        return State(records = records, isRefreshing = isRefreshing) { event ->
            when (event) {
                // 사용자가 원할 때 DB 를 한 번 더 읽어 목록을 확실히 최신으로 맞춘다.
                Event.Refresh -> {
                    if (isRefreshing) return@State
                    isRefreshing = true
                    scope.launch {
                        try {
                            records = summaries.first()
                        } finally {
                            isRefreshing = false
                        }
                    }
                }
                is Event.RecordClicked -> navigator.goTo(RunningRecordDetailScreen(event.id))
            }
        }
    }

    @CircuitInject(RunningHistoryScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): RunningHistoryPresenter
    }
}
