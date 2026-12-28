package com.beeeam.feature.timer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.beeeam.domain.model.INTERVAL_PREPARE_DURATION
import com.beeeam.domain.model.IntervalConfig
import com.beeeam.domain.model.IntervalTimerState
import com.beeeam.domain.model.Phase
import com.beeeam.domain.model.TimerProgress
import com.beeeam.domain.repository.IntervalTimer
import com.beeeam.feature.timer.IntervalTimerScreen.Event
import com.beeeam.feature.timer.IntervalTimerScreen.Preparation
import com.beeeam.feature.timer.IntervalTimerScreen.Session
import com.beeeam.feature.timer.IntervalTimerScreen.State
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * 인터벌 타이머 화면의 상태를 만든다.
 *
 * 타이머는 화면 밖([IntervalTimer])에서 돌아서, 다른 탭에 있거나 화면이 꺼져도 시간이 흐르고 기록이 저장된다.
 * Presenter 는 설정값(세트·운동·휴식)만 들고, 타이머 상태를 화면에 맞게 바꿔 보여 주며 조작을 전달한다.
 */
@CircuitInject(IntervalTimerScreen::class, AppScope::class)
@Inject
class IntervalTimerPresenter(
    private val intervalTimer: IntervalTimer,
) : Presenter<State> {

    @Composable
    override fun present(): State {
        var sets by rememberRetained { mutableStateOf(DEFAULT_SETS) }
        var workSeconds by rememberRetained { mutableStateOf(DEFAULT_WORK_SECONDS) }
        var restSeconds by rememberRetained { mutableStateOf(DEFAULT_REST_SECONDS) }
        val timerState by intervalTimer.state.collectAsState()

        val inputConfig = toConfig(sets, workSeconds, restSeconds)
        val preparation = (timerState as? IntervalTimerState.Preparing)?.let { preparing ->
            val remaining = preparing.remaining
            Preparation(
                totalSets = preparing.config.sets,
                totalDuration = preparing.config.totalDuration,
                remaining = remaining,
                progress = (remaining / INTERVAL_PREPARE_DURATION).toFloat(),
                isGo = remaining == Duration.ZERO,
            )
        }
        val session = (timerState as? IntervalTimerState.Active)?.let { active ->
            val running = active.config
            val progress = active.progress
            val phaseDuration = running.durationOf(progress.phase)
            val nextPhase = running.nextPhaseAfter(progress)
            Session(
                progress = progress,
                totalSets = running.sets,
                isPaused = active.isPaused,
                phaseProgress = if (phaseDuration.isPositive()) (progress.remainingInPhase / phaseDuration).toFloat() else 0f,
                nextPhase = nextPhase,
                nextPhaseDuration = running.durationOf(nextPhase),
                totalDuration = running.totalDuration,
                totalWorkDuration = running.workDuration * running.sets,
                totalRestDuration = running.restDuration * (running.sets - 1),
            )
        }

        return State(
            sets = sets,
            workSeconds = workSeconds,
            restSeconds = restSeconds,
            totalDuration = inputConfig?.totalDuration ?: Duration.ZERO,
            canStart = inputConfig != null,
            preparation = preparation,
            session = session,
        ) { event ->
            when (event) {
                is Event.SetsChanged -> sets = event.value
                is Event.WorkSecondsChanged -> workSeconds = event.value
                is Event.RestSecondsChanged -> restSeconds = event.value
                Event.Start -> inputConfig?.let(intervalTimer::start)
                Event.SkipPreparation -> intervalTimer.skipPreparation()
                Event.Pause -> intervalTimer.pause()
                Event.Resume -> intervalTimer.resume()
                Event.Stop -> intervalTimer.stop()
            }
        }
    }

    private companion object {
        const val DEFAULT_SETS = 1
        const val DEFAULT_WORK_SECONDS = 30
        const val DEFAULT_REST_SECONDS = 30

        /** [phase] 한 구간의 길이. */
        fun IntervalConfig.durationOf(phase: Phase): Duration = when (phase) {
            Phase.WORK -> workDuration
            Phase.REST -> restDuration
            Phase.FINISHED -> Duration.ZERO
        }

        /** [progress] 의 페이즈가 끝난 뒤 이어질 페이즈. 휴식 시간이 0 이면 다음 세트 운동으로 바로 넘어간다. */
        fun IntervalConfig.nextPhaseAfter(progress: TimerProgress): Phase = when (progress.phase) {
            Phase.WORK -> when {
                progress.currentSet >= sets -> Phase.FINISHED
                restDuration.isPositive() -> Phase.REST
                else -> Phase.WORK
            }
            Phase.REST -> Phase.WORK
            Phase.FINISHED -> Phase.FINISHED
        }

        /** 설정값이 유효하지 않으면 null. (예: 운동 시간 0초) */
        fun toConfig(sets: Int, workSeconds: Int, restSeconds: Int): IntervalConfig? {
            if (sets < 1 || workSeconds < 1 || restSeconds < 0) return null
            return IntervalConfig(sets = sets, workDuration = workSeconds.seconds, restDuration = restSeconds.seconds)
        }
    }
}
