package com.beeeam.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** 러닝 시작 전 목표 카드의 탭. */
enum class RunningGoalType { NONE, DISTANCE, TIME }

/**
 * 러닝 시작 전에 고른 목표. 기기에 저장해 다음 러닝 때 다시 보여 준다. (#61)
 *
 * 탭을 바꿔도 다른 탭에서 골라 둔 값이 남도록, 거리와 시간 값을 함께 들고 있다.
 * 실제로 쓰는 목표는 [goal] 이다.
 *
 * @property type 고른 탭.
 * @property distanceMeters 거리 목표(미터). [DISTANCE_STEP_METERS] 단위로 [MIN_DISTANCE_METERS]..[MAX_DISTANCE_METERS] 안에 있다.
 * @property duration 시간 목표. [DURATION_STEP] 단위로 [MIN_DURATION]..[MAX_DURATION] 안에 있다.
 */
data class RunningGoalSetting(
    val type: RunningGoalType = RunningGoalType.NONE,
    val distanceMeters: Int = DEFAULT_DISTANCE_METERS,
    val duration: Duration = DEFAULT_DURATION,
) {
    val goal: RunningGoal
        get() = when (type) {
            RunningGoalType.NONE -> RunningGoal.None
            RunningGoalType.DISTANCE -> RunningGoal.Distance(distanceMeters)
            RunningGoalType.TIME -> RunningGoal.Time(duration)
        }

    /** 고른 탭의 값을 더 올릴 수 있는지. 목표 없음이면 false. */
    val canIncrease: Boolean
        get() = when (type) {
            RunningGoalType.NONE -> false
            RunningGoalType.DISTANCE -> distanceMeters < MAX_DISTANCE_METERS
            RunningGoalType.TIME -> duration < MAX_DURATION
        }

    /** 고른 탭의 값을 더 내릴 수 있는지. 목표 없음이면 false. */
    val canDecrease: Boolean
        get() = when (type) {
            RunningGoalType.NONE -> false
            RunningGoalType.DISTANCE -> distanceMeters > MIN_DISTANCE_METERS
            RunningGoalType.TIME -> duration > MIN_DURATION
        }

    /** 고른 탭의 값을 한 단계 올린다. 목표 없음이면 그대로. */
    fun increased(): RunningGoalSetting = when (type) {
        RunningGoalType.NONE -> this
        RunningGoalType.DISTANCE -> withDistance(distanceMeters + DISTANCE_STEP_METERS)
        RunningGoalType.TIME -> withDuration(duration + DURATION_STEP)
    }

    /** 고른 탭의 값을 한 단계 내린다. 목표 없음이면 그대로. */
    fun decreased(): RunningGoalSetting = when (type) {
        RunningGoalType.NONE -> this
        RunningGoalType.DISTANCE -> withDistance(distanceMeters - DISTANCE_STEP_METERS)
        RunningGoalType.TIME -> withDuration(duration - DURATION_STEP)
    }

    /** 거리 목표를 [meters] 로 바꾼다. 범위를 벗어나면 가장 가까운 끝 값으로 맞춘다. */
    fun withDistance(meters: Int): RunningGoalSetting =
        copy(distanceMeters = meters.coerceIn(MIN_DISTANCE_METERS, MAX_DISTANCE_METERS))

    /** 시간 목표를 [value] 로 바꾼다. 범위를 벗어나면 가장 가까운 끝 값으로 맞춘다. */
    fun withDuration(value: Duration): RunningGoalSetting =
        copy(duration = value.coerceIn(MIN_DURATION, MAX_DURATION))

    companion object {
        const val DEFAULT_DISTANCE_METERS = 5_000
        const val DISTANCE_STEP_METERS = 500
        const val MIN_DISTANCE_METERS = 500
        const val MAX_DISTANCE_METERS = 100_000

        val DEFAULT_DURATION = 30.minutes
        val DURATION_STEP = 5.minutes
        val MIN_DURATION = 5.minutes
        val MAX_DURATION = 300.minutes

        /** 거리 목표 빠른 선택. */
        val DISTANCE_PRESETS_METERS = listOf(3_000, 5_000, 10_000)

        /** 시간 목표 빠른 선택. */
        val DURATION_PRESETS = listOf(30.minutes, 45.minutes, 60.minutes)
    }
}
