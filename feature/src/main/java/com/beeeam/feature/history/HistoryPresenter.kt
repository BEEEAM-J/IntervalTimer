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
import com.beeeam.domain.model.StatsPeriod
import com.beeeam.domain.model.startOf
import com.beeeam.domain.model.totals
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
import kotlin.time.Clock

/**
 * @param navigator 상세 화면을 열 때 쓴다. 탭 화면이라 이동 요청은 메인 화면을 거쳐 루트 백스택에 쌓인다.
 */
@AssistedInject
class HistoryPresenter(
    @Assisted private val navigator: Navigator,
    private val runningRepository: RunningRepository,
    private val intervalRepository: IntervalRepository,
) : Presenter<State> {

    private val clock: Clock = Clock.System

    @Composable
    override fun present(): State {
        // 탭을 이동하거나 상세 화면에서 돌아와도 보던 종류를 유지한다.
        var kind by rememberRetained { mutableStateOf(HistoryKind.RUNNING) }
        // 고른 정렬도 종류별로 앱이 살아 있는 동안 유지한다.
        var runningSort by rememberRetained { mutableStateOf(RunningSort.LATEST) }
        var intervalSort by rememberRetained { mutableStateOf(IntervalSort.LATEST) }
        var runningStatsPeriod by rememberRetained { mutableStateOf(StatsPeriod.ALL) }
        var intervalStatsPeriod by rememberRetained { mutableStateOf(StatsPeriod.ALL) }
        // 탭을 이동했다 돌아와도 다시 불러오는 동안 빈 화면이 보이지 않도록 마지막 목록을 유지한다.
        var runningRecords by rememberRetained { mutableStateOf<List<RunningSummary>?>(null) }
        var intervalRecords by rememberRetained { mutableStateOf<List<IntervalSession>?>(null) }
        var isRefreshing by rememberRetained { mutableStateOf(false) }
        var pendingDelete by rememberRetained { mutableStateOf<DeleteTarget?>(null) }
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

        // DB 는 최신순으로 주므로 화면에서만 다시 정렬한다. 같은 값이면 최신 기록이 먼저 온다(정렬이 안정적이라 원래 순서 유지).
        val sortedRunningRecords = remember(runningRecords, runningSort) { runningRecords?.sortedBy(runningSort) }
        val sortedIntervalRecords = remember(intervalRecords, intervalSort) { intervalRecords?.sortedBy(intervalSort) }

        // 기록이 바뀌거나 기간을 고를 때마다 다시 센다. 기준 시각은 그때의 현재 시각이다.
        val runningTotals = remember(runningRecords, runningStatsPeriod) {
            runningRecords?.totals(runningStatsPeriod.startOf(clock.now()))
        }
        val intervalTotals = remember(intervalRecords, intervalStatsPeriod) {
            intervalRecords?.totals(intervalStatsPeriod.startOf(clock.now()))
        }

        return State(
            kind = kind,
            runningSort = runningSort,
            intervalSort = intervalSort,
            runningStatsPeriod = runningStatsPeriod,
            intervalStatsPeriod = intervalStatsPeriod,
            runningTotals = runningTotals,
            intervalTotals = intervalTotals,
            runningRecords = sortedRunningRecords,
            intervalRecords = sortedIntervalRecords,
            isRefreshing = isRefreshing,
            pendingDelete = pendingDelete,
            isDeleteFailed = isDeleteFailed,
        ) { event ->
            when (event) {
                is Event.KindSelected -> kind = event.kind
                is Event.RunningSortSelected -> runningSort = event.sort
                is Event.IntervalSortSelected -> intervalSort = event.sort
                is Event.StatsPeriodSelected -> when (event.kind) {
                    HistoryKind.RUNNING -> runningStatsPeriod = event.period
                    HistoryKind.INTERVAL -> intervalStatsPeriod = event.period
                }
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
                is Event.DeleteClicked -> pendingDelete = event.target
                Event.DeleteDismissed -> pendingDelete = null
                Event.DeleteConfirmed -> {
                    val target = pendingDelete ?: return@State
                    pendingDelete = null
                    // 목록은 DB 가 바뀌면 스스로 갱신된다. 짧은 DB 쓰기라 지우는 중에 탭을 옮겨도 끝까지 실행한다.
                    // 지우지 못하면 앱이 죽지 않게 예외를 잡고 안내한다. 기록은 목록에 남아 다시 지울 수 있다.
                    scope.launch {
                        try {
                            withContext(NonCancellable) {
                                when (target.kind) {
                                    HistoryKind.RUNNING -> runningRepository.delete(target.id)
                                    HistoryKind.INTERVAL -> intervalRepository.delete(target.id)
                                }
                            }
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

    private fun List<RunningSummary>.sortedBy(sort: RunningSort): List<RunningSummary> = when (sort) {
        RunningSort.LATEST -> this
        RunningSort.DISTANCE -> sortedByDescending { it.distanceMeters }
        RunningSort.TIME -> sortedByDescending { it.duration }
    }

    private fun List<IntervalSession>.sortedBy(sort: IntervalSort): List<IntervalSession> = when (sort) {
        IntervalSort.LATEST -> this
        IntervalSort.SETS -> sortedByDescending { it.completedSets }
        IntervalSort.TIME -> sortedByDescending { it.duration }
    }

    @CircuitInject(HistoryScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): HistoryPresenter
    }
}
