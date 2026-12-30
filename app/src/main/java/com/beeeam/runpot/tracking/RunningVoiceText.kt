package com.beeeam.runpot.tracking

import android.content.Context
import com.beeeam.runpot.R
import kotlin.time.Duration

/** "1.5킬로미터." 처럼 거리를 읽는 문장. */
internal fun Context.spokenDistance(distanceMeters: Double): String =
    getString(R.string.voice_running_distance, kilometersText(distanceMeters))

/** 정수 km 는 "1", 나머지는 "1.5" 처럼 소수 한 자리로 읽는다. */
internal fun kilometersText(distanceMeters: Double): String {
    val tenths = Math.round(distanceMeters / 100)
    return if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}

/** "1시간 5분 3초" 처럼 읽기 좋게, 0 인 단위는 뺀다. 0초면 "0초". */
internal fun Context.spokenDuration(duration: Duration): String = duration.toComponents { hours, minutes, seconds, _ ->
    listOfNotNull(
        hours.takeIf { it > 0 }?.let { getString(R.string.voice_hours, it.toInt()) },
        minutes.takeIf { it > 0 }?.let { getString(R.string.voice_minutes, it) },
        seconds.takeIf { it > 0 || (hours == 0L && minutes == 0) }?.let { getString(R.string.voice_seconds, it) },
    ).joinToString(" ")
}
