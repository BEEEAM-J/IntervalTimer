package com.beeeam.runpot.interval

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.beeeam.domain.model.INTERVAL_GO_DURATION
import com.beeeam.domain.model.INTERVAL_PREPARE_DURATION
import com.beeeam.domain.model.IntervalConfig
import com.beeeam.domain.model.IntervalSession
import com.beeeam.domain.model.IntervalTimerState
import com.beeeam.domain.repository.IntervalRepository
import com.beeeam.domain.repository.IntervalTimer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * 화면 밖에서 도는 [IntervalTimer] 구현체.
 *
 * 앱 전체에서 하나만 있어서([SingleIn]) 화면과 [IntervalTimerService] 가 같은 상태를 본다.
 * 준비를 시작하면 [IntervalTimerService] 를 띄워, 다른 탭에 있거나 화면이 꺼져도 시간이 흐르고 음성 안내가 나오게 한다.
 * 기록도 화면과 상관없이 [IntervalRepository] 에 자동으로 저장한다. 저장 시점은 `docs/interval-record-logic.md` 를 따른다.
 *
 * @param context 그래프에서 주입되는 Application Context. Service 시작에 쓴다.
 * @param timeSource 운동 시간을 재는 시계. 기기 시간이 바뀌어도 영향을 받지 않는 단조 시계를 쓴다.
 * @param clock 시작·종료 시각(기록에 남길 실제 시각)을 얻는 시계.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class IntervalTimerImpl(
    private val context: Context,
    private val intervalRepository: IntervalRepository,
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val clock: Clock = Clock.System,
) : IntervalTimer {

    // 시간 갱신과 시작·일시정지 같은 조작이 동시에 일어나도 상태가 꼬이지 않도록 모든 상태 변경을 한 스레드에서 순서대로 처리한다.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))

    private val _state = MutableStateFlow<IntervalTimerState>(IntervalTimerState.Idle)
    override val state: StateFlow<IntervalTimerState> = _state.asStateFlow()

    /** 준비 카운트다운이나 운동 중에만 도는 시간 갱신 작업. */
    private var tickJob: Job? = null

    private var preparedAt: TimeMark? = null

    /** 일시정지 전까지 쌓인 운동 시간. */
    private var accumulated = Duration.ZERO

    /** 마지막으로 시작(재개)한 시점. null 이면 일시정지 중이거나 끝났다. */
    private var resumedAt: TimeMark? = null

    /** 진행 중인 기록. 시작 시각이 null 이면 기록할 운동이 없다(준비 중 등). */
    private var startedAt: Instant? = null
    private var recordEnded = false
    private var recordId = 0L
    private var savedCompletedSets = 0

    // 저장을 호출한 순서대로 처리해, 기록을 만들기 전에 갱신이 실행되지 않게 한다.
    private val saveMutex = Mutex()

    override fun start(config: IntervalConfig) {
        scope.launch {
            if (_state.value != IntervalTimerState.Idle) return@launch
            preparedAt = timeSource.markNow()
            _state.value = IntervalTimerState.Preparing(config, Duration.ZERO)
            startTicking()
            // 준비 중에도 화면이 꺼질 수 있으므로 준비부터 Service 를 띄운다. Service 는 타이머가 끝나면 스스로 종료한다.
            ContextCompat.startForegroundService(context, Intent(context, IntervalTimerService::class.java))
        }
    }

    override fun skipPreparation() {
        scope.launch {
            val current = _state.value as? IntervalTimerState.Preparing ?: return@launch
            startWorkout(current.config)
        }
    }

    override fun pause() {
        scope.launch {
            val current = _state.value as? IntervalTimerState.Active ?: return@launch
            val mark = resumedAt ?: return@launch
            stopTicking()
            accumulated += mark.elapsedNow()
            resumedAt = null
            _state.value = current.copy(elapsed = accumulated.coerceAtMost(current.config.totalDuration), isPaused = true)
            saveRecord(ended = false)
        }
    }

    override fun resume() {
        scope.launch {
            val current = _state.value as? IntervalTimerState.Active ?: return@launch
            if (!current.isPaused || current.isFinished) return@launch
            resumedAt = timeSource.markNow()
            _state.value = current.copy(isPaused = false)
            startTicking()
            // 일시정지 중 화면이 꺼져 있어도 Service 는 살아 있지만, 혹시 사라졌다면 다시 띄운다. 떠 있으면 시작 요청만 받는다.
            ContextCompat.startForegroundService(context, Intent(context, IntervalTimerService::class.java))
        }
    }

    override fun stop() {
        scope.launch {
            stopTicking()
            val current = _state.value
            if (current is IntervalTimerState.Active) {
                // 중간에 그만둬도 마친 세트까지 종료로 저장한다. 모두 마친 기록은 이미 저장했으므로 바뀌지 않는다.
                resumedAt?.let { accumulated += it.elapsedNow() }
                _state.value = current.copy(elapsed = accumulated.coerceAtMost(current.config.totalDuration))
                saveRecord(ended = true)
            }
            preparedAt = null
            accumulated = Duration.ZERO
            resumedAt = null
            startedAt = null
            _state.value = IntervalTimerState.Idle
        }
    }

    private fun startWorkout(config: IntervalConfig) {
        preparedAt = null
        accumulated = Duration.ZERO
        resumedAt = timeSource.markNow()
        startedAt = clock.now()
        recordEnded = false
        recordId = 0L
        savedCompletedSets = 0
        _state.value = IntervalTimerState.Active(config, Duration.ZERO, isPaused = false)
        startTicking()
        saveRecord(ended = false, isNew = true)
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                tick()
                delay(TICK)
            }
        }
    }

    private fun stopTicking() {
        tickJob?.cancel()
        tickJob = null
    }

    /** 시계를 기준으로 상태를 갱신한다. 경과 시간을 TimeMark 로 계산하므로 갱신이 늦어져도 실제 시간을 따라잡는다. */
    private fun tick() {
        when (val current = _state.value) {
            is IntervalTimerState.Preparing -> {
                val elapsed = preparedAt?.elapsedNow() ?: return
                if (elapsed >= INTERVAL_PREPARE_DURATION + INTERVAL_GO_DURATION) {
                    startWorkout(current.config)
                } else {
                    _state.value = current.copy(elapsed = elapsed)
                }
            }
            is IntervalTimerState.Active -> {
                val mark = resumedAt ?: return
                val total = current.config.totalDuration
                val elapsed = accumulated + mark.elapsedNow()
                if (elapsed >= total) {
                    accumulated = total
                    resumedAt = null
                    _state.value = current.copy(elapsed = total, isPaused = false)
                    stopTicking()
                    saveRecord(ended = true)
                } else {
                    _state.value = current.copy(elapsed = elapsed)
                    // 세트를 마칠 때마다 진행 상황을 저장해, 앱이 강제 종료돼도 마친 세트까지는 남게 한다.
                    if (current.config.completedSetsAt(elapsed) > savedCompletedSets) saveRecord(ended = false)
                }
            }
            IntervalTimerState.Idle -> stopTicking()
        }
    }

    /**
     * 지금 상태로 기록을 저장한다. 운동을 시작할 때 새로 만들고, 이후에는 같은 기록을 갱신한다.
     *
     * 저장에 실패해도 타이머는 계속해야 하므로 예외를 남기기만 한다.
     */
    private fun saveRecord(ended: Boolean, isNew: Boolean = false) {
        val current = _state.value as? IntervalTimerState.Active ?: return
        val started = startedAt ?: return
        if (recordEnded) return
        if (ended) recordEnded = true
        val completedSets = current.config.completedSetsAt(current.elapsed)
        savedCompletedSets = completedSets
        val session = IntervalSession(
            id = 0,
            startedAt = started,
            endedAt = if (ended) clock.now() else null,
            config = current.config,
            completedSets = completedSets,
            duration = current.elapsed.coerceAtMost(current.config.totalDuration),
        )
        scope.launch {
            saveMutex.withLock {
                try {
                    if (isNew) {
                        recordId = intervalRepository.create(session)
                    } else if (recordId != 0L) {
                        intervalRepository.update(session.copy(id = recordId))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to save the interval record", e)
                }
            }
        }
    }

    private companion object {
        const val TAG = "IntervalTimer"

        /** 화면의 남은 시간과 진행 막대가 부드럽게 줄어들 만큼 자주 갱신한다. */
        val TICK = 100.milliseconds
    }
}
