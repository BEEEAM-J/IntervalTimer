package com.beeeam.domain.model

import java.util.Calendar
import java.util.TimeZone
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * 기록 탭 누적 통계의 기간.
 *
 * 이번 주·이번 달은 달력 기준이다. (최근 7일·30일이 아님) 지난 기간을 넘겨 보는 기능은 없다.
 */
enum class StatsPeriod { ALL, MONTH, WEEK }

/**
 * [now] 가 속한 기간의 시작 시각. [StatsPeriod.ALL] 이면 null.
 *
 * 한 주는 월요일 0시에 시작한다. 날짜 경계는 [timeZone](기기 시간대) 기준이다.
 * Android minSdk 24 에서 `java.time` 을 바로 쓸 수 없어 `Calendar` 로 계산한다.
 */
fun StatsPeriod.startOf(now: Instant, timeZone: TimeZone = TimeZone.getDefault()): Instant? {
    if (this == StatsPeriod.ALL) return null
    val calendar = Calendar.getInstance(timeZone).apply {
        firstDayOfWeek = Calendar.MONDAY
        timeInMillis = now.toEpochMilliseconds()
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        when (this@startOf) {
            StatsPeriod.MONTH -> set(Calendar.DAY_OF_MONTH, 1)
            // 월요일부터 지난 날 수만큼 되돌린다. (월 0, 화 1, ..., 일 6)
            StatsPeriod.WEEK -> add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7))
            StatsPeriod.ALL -> Unit
        }
    }
    return Instant.fromEpochMilliseconds(calendar.timeInMillis)
}

/**
 * 러닝 기록의 누적 통계.
 *
 * @property averagePace 기간 전체의 평균 페이스(총 시간 ÷ 총 거리). 기록마다 페이스를 평균 내지 않는다.
 *   짧은 기록이 많아도 실제로 달린 거리만큼만 반영되게 하기 위해서다. 총 거리가 너무 짧으면 null.
 */
data class RunningTotals(
    val count: Int,
    val distanceMeters: Double,
    val duration: Duration,
) {
    val averagePace: Duration?
        get() = paceOf(distanceMeters, duration)
}

/**
 * 인터벌 기록의 누적 통계.
 *
 * @property completedSets 마친 세트의 합. 중간에 그만둔 기록도 마친 세트까지는 센다.
 * @property averageDuration 운동 한 번의 평균 시간(총 시간 ÷ 횟수). 기록이 없으면 0.
 */
data class IntervalTotals(
    val count: Int,
    val completedSets: Int,
    val duration: Duration,
) {
    val averageDuration: Duration
        get() = if (count == 0) Duration.ZERO else duration / count
}

/** 시작 시각이 [since] 이후인 기록의 누적 통계. [since] 가 null 이면 전체. */
fun List<RunningSummary>.totals(since: Instant?): RunningTotals {
    val records = if (since == null) this else filter { it.startedAt >= since }
    return RunningTotals(
        count = records.size,
        distanceMeters = records.sumOf { it.distanceMeters },
        duration = records.fold(Duration.ZERO) { sum, record -> sum + record.duration },
    )
}

/** 시작 시각이 [since] 이후인 기록의 누적 통계. [since] 가 null 이면 전체. */
@JvmName("intervalTotals")
fun List<IntervalSession>.totals(since: Instant?): IntervalTotals {
    val records = if (since == null) this else filter { it.startedAt >= since }
    return IntervalTotals(
        count = records.size,
        completedSets = records.sumOf { it.completedSets },
        duration = records.fold(Duration.ZERO) { sum, record -> sum + record.duration },
    )
}
