package com.beeeam.feature.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.beeeam.feature.R
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.time.Duration
import kotlin.time.Instant

internal fun twoDigits(value: Int): String = "%02d".format(value)

/** 초 단위로 올림한 값. (29.4초 → 30) */
internal fun Duration.inWholeSecondsCeil(): Long = (inWholeMilliseconds + 999) / 1000

/** 남은 시간을 올림한 초 단위로 mm:ss 형식 변환. (29.4초 → 00:30) */
internal fun Duration.toClockText(): String {
    val totalSeconds = inWholeSecondsCeil()
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

/**
 * 지난 시간(운동 시간)을 `12:34` 또는 `1:02:03` 형식으로.
 *
 * [toClockText] 는 남은 시간을 보여 주려고 올림하지만, 지난 시간은 내림해야 해서 따로 둔다.
 */
internal fun Duration.toElapsedText(): String = toComponents { hours, minutes, seconds, _ ->
    if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(minutes, seconds)
}

/** 거리(미터)를 `3.25 km` 형식으로. */
@Composable
internal fun distanceText(meters: Double): String = stringResource(R.string.record_distance_value, meters / 1000)

private const val DATE_TIME_PATTERN = "yyyy.MM.dd · a hh:mm"

/**
 * 시각을 v2 디자인의 날짜·시각 형식으로. (`2026.12.06 · 오후 06:30`)
 *
 * 기록 목록에서 날짜 자리가 줄마다 같은 폭이 되도록 월·일·시를 두 자리로 맞춘다.
 * minSdk 24 는 `java.time` 을 바로 쓸 수 없어서 `SimpleDateFormat` 으로 만든다.
 */
@Composable
internal fun dateTimeText(instant: Instant): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { SimpleDateFormat(DATE_TIME_PATTERN, locale) }
    return remember(instant, format) { format.format(Date(instant.toEpochMilliseconds())) }
}

/** 페이스(1km 당 시간)를 `5'30"` 형식으로. 거리가 짧아 계산하지 않았으면 `-'--"`. */
@Composable
internal fun paceText(pace: Duration?): String {
    if (pace == null) return stringResource(R.string.record_pace_empty)
    val totalSeconds = pace.inWholeSeconds
    return stringResource(R.string.record_pace_value, (totalSeconds / 60).toInt(), (totalSeconds % 60).toInt())
}

/** 초 단위 값을 (숫자, 단위) 목록으로 나눈다. 0 인 단위는 생략하고, 모두 0 이면 0초. */
@Composable
internal fun durationParts(totalSeconds: Int): List<Pair<Int, String>> {
    val secondsUnit = stringResource(R.string.timer_seconds_suffix)
    val parts = listOf(
        totalSeconds / 3600 to stringResource(R.string.timer_hours_suffix),
        totalSeconds % 3600 / 60 to stringResource(R.string.timer_minutes_suffix),
        totalSeconds % 60 to secondsUnit,
    ).filter { (value, _) -> value > 0 }
    return parts.ifEmpty { listOf(0 to secondsUnit) }
}

/** 초 단위 값을 "N시간 N분 N초" 형식으로 변환. 0 인 단위는 생략한다. (90초 → 1분 30초, 30초 → 30초) */
@Composable
internal fun durationText(totalSeconds: Int): String =
    durationParts(totalSeconds).joinToString(" ") { (value, unit) -> "$value$unit" }

/** (숫자, 단위) 목록을 숫자와 단위에 각각 다른 스타일을 적용한 텍스트로 만든다. (1분 30초) */
internal fun unitValueText(
    parts: List<Pair<String, String>>,
    numberStyle: SpanStyle,
    unitStyle: SpanStyle,
): AnnotatedString = buildAnnotatedString {
    parts.forEachIndexed { index, (number, unit) ->
        if (index > 0) append(' ')
        withStyle(numberStyle) { append(number) }
        withStyle(unitStyle) { append(unit) }
    }
}
