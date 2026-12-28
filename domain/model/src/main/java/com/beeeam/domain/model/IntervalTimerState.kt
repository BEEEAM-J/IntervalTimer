package com.beeeam.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** 운동을 시작하기 전 준비 카운트다운 길이. */
val INTERVAL_PREPARE_DURATION: Duration = 10.seconds

/** 준비 카운트다운이 끝난 뒤 "Go!" 를 보여 주는 시간. 이 시간이 지나야 운동이 시작된다. */
val INTERVAL_GO_DURATION: Duration = 1.seconds

/** 인터벌 타이머의 진행 상태. */
sealed interface IntervalTimerState {

    /** 운동 설정 중. 진행 중인 타이머가 없다. */
    data object Idle : IntervalTimerState

    /**
     * 준비 카운트다운 중.
     *
     * @property elapsed 준비를 시작한 뒤 흐른 시간. [INTERVAL_PREPARE_DURATION] 을 넘으면 "Go!" 를 보여 주는 중이다.
     */
    data class Preparing(val config: IntervalConfig, val elapsed: Duration) : IntervalTimerState {
        val remaining: Duration get() = (INTERVAL_PREPARE_DURATION - elapsed).coerceAtLeast(Duration.ZERO)
    }

    /**
     * 운동 중이거나 모든 세트를 마친 상태.
     *
     * @property elapsed 운동한 시간(일시정지 제외). 모두 마치면 [IntervalConfig.totalDuration] 에서 멈춘다.
     * @property isPaused 일시정지 중인지 여부. 모두 마친 뒤에는 false.
     */
    data class Active(val config: IntervalConfig, val elapsed: Duration, val isPaused: Boolean) : IntervalTimerState {
        val isFinished: Boolean get() = elapsed >= config.totalDuration
        val progress: TimerProgress get() = config.progressAt(elapsed)
    }
}
