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
        announcer.announce(splitText(splits * RUNNING_SPLIT_METERS, session.duration, session.stats().averagePace))
    }

    private fun splitText(distanceMeters: Double, elapsed: Duration, averagePace: Duration?): String {
        val distance = context.getString(R.string.voice_running_distance, kilometersText(distanceMeters))
        val time = context.getString(R.string.voice_running_elapsed, spokenDuration(elapsed))
        val pace = averagePace?.let { context.getString(R.string.voice_running_average_pace, spokenDuration(it)) }
        return listOfNotNull(distance, time, pace).joinToString(" ")
    }

    /** 안내 지점은 0.5km 단위라, 정수 km 는 "1", 나머지는 "1.5" 처럼 소수 한 자리로 읽는다. */
    private fun kilometersText(distanceMeters: Double): String {
        val tenths = Math.round(distanceMeters / 100)
        return if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
    }

    /** "1시간 5분 3초" 처럼 읽기 좋게, 0 인 단위는 뺀다. 0초면 "0초". */
    private fun spokenDuration(duration: Duration): String = duration.toComponents { hours, minutes, seconds, _ ->
        listOfNotNull(
            hours.takeIf { it > 0 }?.let { context.getString(R.string.voice_hours, it.toInt()) },
            minutes.takeIf { it > 0 }?.let { context.getString(R.string.voice_minutes, it) },
            seconds.takeIf { it > 0 || (hours == 0L && minutes == 0) }?.let { context.getString(R.string.voice_seconds, it) },
        ).joinToString(" ")
    }
}
