package com.beeeam.runpot.tracking

import android.content.Context
import com.beeeam.domain.model.RUNNING_SPLIT_METERS
import com.beeeam.domain.model.TrackingState
import com.beeeam.domain.model.VoiceSettings
import com.beeeam.domain.model.completedSplits
import com.beeeam.runpot.R
import com.beeeam.runpot.voice.VoiceAnnouncer
import kotlin.time.Duration

/**
 * 러닝 기록 중 0.5km 를 지날 때마다 누적 거리·운동 시간·평균 페이스를 음성으로 안내한다.
 *
 * 기록 상태가 바뀔 때마다 [onState] 로 받아, 지난 안내 지점 수가 늘었을 때만 안내한다.
 * 처음 받은 상태의 거리를 기준으로 삼으므로, 되살린 기록을 재개해도 이미 지난 지점을 다시 안내하지 않는다.
 * 안내를 꺼 둔 동안 지난 지점도 기준에 반영해, 다시 켰을 때 밀린 안내를 한꺼번에 하지 않는다.
 * 목표를 달성한 지점에서는 [RunningGoalAnnouncer] 가 거리·시간·페이스를 함께 읽으므로 안내하지 않는다.
 */
internal class RunningSplitAnnouncer(
    private val context: Context,
    private val announcer: VoiceAnnouncer,
) {
    private var announcedSplits: Int? = null

    fun onState(state: TrackingState, settings: VoiceSettings?) {
        val session = (state as? TrackingState.Running)?.session ?: (state as? TrackingState.Paused)?.session ?: return
        val splits = completedSplits(session.distanceMeters)
        val previous = announcedSplits
        announcedSplits = splits
        if (previous == null || splits <= previous) return
        if (state !is TrackingState.Running || settings?.announcesRunningSplits != true) return
        // 이 지점에서 목표를 달성했으면 곧 기록을 마치며 달성 안내가 같은 내용을 읽으므로 건너뛴다. (#61)
        if (state.goal.isReached(session)) return
        announcer.announce(splitText(splits * RUNNING_SPLIT_METERS, session.duration, session.stats().averagePace))
    }

    private fun splitText(distanceMeters: Double, elapsed: Duration, averagePace: Duration?): String {
        val distance = context.spokenDistance(distanceMeters)
        val time = context.getString(R.string.voice_running_elapsed, context.spokenDuration(elapsed))
        val pace = averagePace?.let { context.getString(R.string.voice_running_average_pace, context.spokenDuration(it)) }
        return listOfNotNull(distance, time, pace).joinToString(" ")
    }
}
