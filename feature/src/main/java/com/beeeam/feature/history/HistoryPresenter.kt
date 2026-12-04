package com.beeeam.feature.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.beeeam.domain.model.IntervalSession
import com.beeeam.domain.model.RunningSummary
import com.beeeam.domain.repository.IntervalRepository
import com.beeeam.domain.repository.RunningRepository
import com.beeeam.feature.history.HistoryScreen.Event
import com.beeeam.feature.history.HistoryScreen.State
import com.beeeam.feature.history.detail.RunningRecordDetailScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @param navigator 상세 화면을 열 때 쓴다. 탭 화면이라 이동 요청은 메인 화면을 거쳐 루트 백스택에 쌓인다.
 */
@AssistedInject
class HistoryPresenter(
    @Assisted private val navigator: Navigator,
    private val runningRepository: RunningRepository,
    private val intervalRepository: IntervalRepository,
) : Presenter<State> {

    @Composable
    override fun present(): State {
        // 탭을 이동하거나 상세 화면에서 돌아와도 보던 종류를 유지한다.
        var kind by rememberRetained { mutableStateOf(HistoryKind.RUNNING) }
        // 탭을 이동했다 돌아와도 다시 불러오는 동안 빈 화면이 보이지 않도록 마지막 목록을 유지한다.
        var runningRecords by rememberRetained { mutableStateOf<List<RunningSummary>?>(null) }
        var intervalRecords by rememberRetained { mutableStateOf<List<IntervalSession>?>(null) }
        var isRefreshing by rememberRetained { mutableStateOf(false) }
        var pendingDeleteIntervalId by rememberRetained { mutableStateOf<Long?>(null) }
        var isDeleteFailed by rememberRetained { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        // 저장하거나 지우면 새 목록이 다시 오므로 평소에는 이것만으로 최신 상태다. 러닝은 경로 없이 요약만 읽는다.
        val runningSummaries = remember { runningRepository.summaries() }
        LaunchedEffect(runningSummaries) {
            runningSummaries.collect { runningRecords = it }
        }
        val intervalSessions = remember { intervalRepository.sessions() }
        LaunchedEffect(intervalSessions) {
            intervalSessions.collect { intervalRecords = it }
        }

        return State(
            kind = kind,
            runningRecords = runningRecords,
            intervalRecords = intervalRecords,
            isRefreshing = isRefreshing,
            pendingDeleteIntervalId = pendingDeleteIntervalId,
            isDeleteFailed = isDeleteFailed,
        ) { event ->
            when (event) {
                is Event.KindSelected -> kind = event.kind
                // 사용자가 원할 때 지금 보고 있는 종류의 목록을 DB 에서 한 번 더 읽어 확실히 최신으로 맞춘다.
                Event.Refresh -> {
                    if (isRefreshing) return@State
                    isRefreshing = true
                    val refreshing = kind
                    scope.launch {
                        try {
                            when (refreshing) {
                                HistoryKind.RUNNING -> runningRecords = runningSummaries.first()
                                HistoryKind.INTERVAL -> intervalRecords = intervalSessions.first()
                            }
                        } finally {
                            isRefreshing = false
                        }
                    }
                }
                is Event.RunningRecordClicked -> navigator.goTo(RunningRecordDetailScreen(event.id))
                is Event.IntervalDeleteClicked -> pendingDeleteIntervalId = event.id
                Event.IntervalDeleteDismissed -> pendingDeleteIntervalId = null
                Event.IntervalDeleteConfirmed -> {
                    val id = pendingDeleteIntervalId ?: return@State
                    pendingDeleteIntervalId = null
                    // 목록은 DB 가 바뀌면 스스로 갱신된다. 짧은 DB 쓰기라 지우는 중에 탭을 옮겨도 끝까지 실행한다.
                    // 지우지 못하면 앱이 죽지 않게 예외를 잡고 안내한다. 기록은 목록에 남아 다시 지울 수 있다.
                    scope.launch {
                        try {
                            withContext(NonCancellable) { intervalRepository.delete(id) }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            isDeleteFailed = true
                        }
                    }
                }
                Event.DeleteFailureShown -> isDeleteFailed = false
            }
        }
    }

    @CircuitInject(HistoryScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): HistoryPresenter
    }
}
