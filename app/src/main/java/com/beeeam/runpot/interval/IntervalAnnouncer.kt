package com.beeeam.runpot.interval

import android.content.Context
import com.beeeam.domain.model.IntervalTimerState
import com.beeeam.domain.model.Phase
import com.beeeam.domain.model.VoiceSettings
import com.beeeam.runpot.R
import com.beeeam.runpot.voice.VoiceAnnouncer
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * 인터벌 운동 중 구간이 바뀔 때와 구간이 끝나기 직전에 음성으로 안내한다.
 *
 * - 운동 시작: "2세트 운동 시작. 3세트 남음" (마지막 세트는 "마지막 세트 운동 시작")
 * - 휴식 시작: "2세트 완료. 휴식"
 * - 준비·운동·휴식이 끝나기 3초 전부터 "셋, 둘, 하나"
 * - 모두 마치면: "운동 완료. 5세트를 모두 마쳤어요"
 *
 * 타이머 상태가 바뀔 때마다 [onState] 로 받아, 구간이나 카운트다운 숫자가 바뀌었을 때만 읽는다.
 * 일시정지 중이거나 안내를 꺼 둔 동안에도 지금 구간은 기억해 두어, 재개하거나 다시 켰을 때 지난 안내를 읽지 않는다.
 */
internal class IntervalAnnouncer(
    private val context: Context,
    private val announcer: VoiceAnnouncer,
) {
    /** 마지막으로 본 구간. 바뀌면 새 구간을 안내한다. */
    private var lastStage: Stage? = null

    /** 지금 구간에서 마지막으로 읽은 카운트다운 숫자. */
    private var lastCountdown: Int? = null

    fun onState(state: IntervalTimerState, settings: VoiceSettings?) {
        val speak = settings?.announcesIntervalTransitions == true
        when (state) {
            IntervalTimerState.Idle -> {
                lastStage = null
                lastCountdown = null
            }
            is IntervalTimerState.Preparing -> {
                enter(Stage.Preparing, speak = false)
                countdown(state.remaining, phaseDuration = state.remaining + state.elapsed, speak = speak)
            }
            is IntervalTimerState.Active -> {
                val progress = state.progress
                val stage = Stage.Active(progress.phase, progress.currentSet)
                if (state.isPaused) {
                    lastStage = stage
                    return
                }
                enter(stage, speak = speak) { transitionText(progress.phase, progress.currentSet, state.config.sets) }
                if (progress.phase != Phase.FINISHED) {
                    val phaseDuration = if (progress.phase == Phase.WORK) state.config.workDuration else state.config.restDuration
                    countdown(progress.remainingInPhase, phaseDuration, speak)
                }
            }
        }
    }

    private inline fun enter(stage: Stage, speak: Boolean, text: () -> String? = { null }) {
        if (stage == lastStage) return
        lastStage = stage
        lastCountdown = null
        if (speak) text()?.let(announcer::announce)
    }

    /**
     * 구간이 끝나기 3초 전부터 1초마다 숫자를 읽는다.
     *
     * 구간이 짧으면 시작 안내와 카운트다운이 겹쳐 알아듣기 어려우므로 [MIN_COUNTDOWN_PHASE] 보다 짧은 구간에서는 세지 않는다.
     */
    private fun countdown(remaining: Duration, phaseDuration: Duration, speak: Boolean) {
        if (phaseDuration < MIN_COUNTDOWN_PHASE || !remaining.isPositive()) return
        val second = ceil(remaining / 1.seconds).toInt()
        if (second > COUNTDOWN_FROM || second == lastCountdown) return
        lastCountdown = second
        if (speak) announcer.announce(context.resources.getStringArray(R.array.voice_countdown)[second - 1])
    }

    private fun transitionText(phase: Phase, set: Int, totalSets: Int): String = when (phase) {
        Phase.WORK -> if (set == totalSets) {
            context.getString(R.string.voice_interval_last_set)
        } else {
            context.getString(R.string.voice_interval_work, set, totalSets - set)
        }
        Phase.REST -> context.getString(R.string.voice_interval_rest, set)
        Phase.FINISHED -> context.getString(R.string.voice_interval_finished, totalSets)
    }

    private sealed interface Stage {
        data object Preparing : Stage
        data class Active(val phase: Phase, val set: Int) : Stage
    }

    private companion object {
        const val COUNTDOWN_FROM = 3
        val MIN_COUNTDOWN_PHASE = 5.seconds
    }
}
