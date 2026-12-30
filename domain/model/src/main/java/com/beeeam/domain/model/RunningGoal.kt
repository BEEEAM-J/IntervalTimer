package com.beeeam.domain.model

import kotlin.time.Duration

/**
 * 러닝을 시작할 때 정하는 목표. 목표에 닿으면 기록을 마친다. (#61)
 *
 * 시간 목표는 운동 시간([RunningSession.duration])으로 본다. 일시정지한 시간은 넣지 않는다.
 */
sealed interface RunningGoal {

    /** 목표 없이 달린다(자유 러닝). 기록은 사용자가 직접 마친다. */
    data object None : RunningGoal

    /** [meters] 를 달리면 마친다. */
    data class Distance(val meters: Int) : RunningGoal

    /** 운동 시간이 [duration] 이 되면 마친다. */
    data class Time(val duration: Duration) : RunningGoal

    /**
     * 목표에 얼마나 다가갔는지. 0.0 에서 시작해 1.0 이상이면 달성이다. 목표가 없으면 null.
     */
    fun progress(session: RunningSession): Double? = when (this) {
        None -> null
        is Distance -> session.distanceMeters / meters
        is Time -> session.duration / duration
    }

    /** [session] 이 목표에 닿았는지. 목표가 없으면 언제나 false. */
    fun isReached(session: RunningSession): Boolean = (progress(session) ?: 0.0) >= REACHED
}

/** 음성으로 알려 주는 목표 진행 지점. */
enum class GoalMilestone {
    /** 목표의 절반을 지났다. */
    HALF,

    /** 목표를 달성해 기록을 마쳤다. */
    REACHED,
}

/**
 * 기록 상태를 차례로 받아, 목표의 절반을 지날 때와 목표를 달성해 기록을 마칠 때를 한 번씩만 알려 준다.
 *
 * 처음 받은 상태를 기준으로 삼아, 강제 종료 뒤 되살린 기록이 이미 절반을 지났다면 다시 알리지 않는다.
 * 절반은 기록 중([TrackingState.Running])에 지날 때만, 달성은 기록을 마친 상태([TrackingState.Finished])에서만 알린다.
 * 한 번에 절반과 목표를 함께 지나면(위치가 띄엄띄엄 들어온 경우 등) 달성만 알린다.
 * 기록 하나마다 새로 만들어 쓴다.
 */
class GoalMilestoneDetector {
    private var halfPassed: Boolean? = null
    private var reachedAnnounced = false

    /** [state] 에서 새로 지난 지점. 없으면 null. */
    fun next(state: TrackingState): GoalMilestone? {
        val (session, goal) = when (state) {
            TrackingState.Idle -> return null
            is TrackingState.Running -> state.session to state.goal
            is TrackingState.Paused -> state.session to state.goal
            is TrackingState.Finished -> state.session to state.goal
        }
        val progress = goal.progress(session) ?: return null
        val wasHalfPassed = halfPassed
        halfPassed = progress >= HALF
        if (wasHalfPassed == null) {
            // 처음 받은 상태가 이미 달성한 기록이면 달성도 이미 알린 것으로 본다.
            reachedAnnounced = state !is TrackingState.Finished && progress >= REACHED
            if (state !is TrackingState.Finished) return null
        }
        return when {
            state is TrackingState.Finished && progress >= REACHED && !reachedAnnounced -> {
                reachedAnnounced = true
                GoalMilestone.REACHED
            }
            state is TrackingState.Running && wasHalfPassed == false && progress >= HALF && progress < REACHED -> GoalMilestone.HALF
            else -> null
        }
    }
}

private const val HALF = 0.5
private const val REACHED = 1.0
