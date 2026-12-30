package com.beeeam.runpot.tracking

import android.content.Context
import com.beeeam.domain.model.GoalMilestone
import com.beeeam.domain.model.GoalMilestoneDetector
import com.beeeam.domain.model.RunningGoal
import com.beeeam.domain.model.TrackingState
import com.beeeam.domain.model.VoiceSettings
import com.beeeam.runpot.R
import com.beeeam.runpot.voice.VoiceAnnouncer

/**
 * 러닝 목표의 절반을 지날 때와 목표를 달성해 기록을 마칠 때 음성으로 안내한다. (#61)
 *
 * 언제 안내할지는 [GoalMilestoneDetector] 가 정한다. 안내 여부는 0.5km 안내와 같은 러닝 구간 안내 설정을 따른다.
 * 안내를 꺼 둔 동안 지난 지점도 지난 것으로 보아, 다시 켰을 때 밀린 안내를 하지 않는다.
 * 기록 하나마다 새로 만들어 쓴다. (기록이 끝나면 Service 와 함께 사라진다)
 */
internal class RunningGoalAnnouncer(
    private val context: Context,
    private val announcer: VoiceAnnouncer,
) {
    private val detector = GoalMilestoneDetector()

    fun onState(state: TrackingState, settings: VoiceSettings?) {
        val milestone = detector.next(state) ?: return
        if (settings?.announcesRunningSplits != true) return
        when (milestone) {
            GoalMilestone.HALF -> announcer.announce(context.getString(R.string.voice_goal_half))
            GoalMilestone.REACHED -> (state as? TrackingState.Finished)?.let { announcer.announce(reachedText(it)) }
        }
    }

    /** "목표 거리 5킬로미터를 달성했어요. 운동 시간 25분 3초. 평균 페이스 킬로미터당 5분 1초." */
    private fun reachedText(state: TrackingState.Finished): String {
        val session = state.session
        val goal = when (val goal = state.goal) {
            is RunningGoal.Distance -> context.getString(R.string.voice_goal_distance_reached, kilometersText(goal.meters.toDouble()))
            is RunningGoal.Time -> context.getString(R.string.voice_goal_time_reached, context.spokenDuration(goal.duration))
            RunningGoal.None -> return ""
        }
        // 거리 목표면 거리는 이미 말했으므로, 시간 목표일 때만 달린 거리를 알려 준다.
        val distance = (state.goal as? RunningGoal.Time)?.let { context.spokenDistance(session.distanceMeters) }
        val time = context.getString(R.string.voice_running_elapsed, context.spokenDuration(session.duration))
        val pace = session.stats().averagePace?.let { context.getString(R.string.voice_running_average_pace, context.spokenDuration(it)) }
        return listOfNotNull(goal, distance, time, pace).joinToString(" ")
    }
}
