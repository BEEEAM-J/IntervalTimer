package com.beeeam.feature.history.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.IntervalTotals
import com.beeeam.domain.model.RunningTotals
import com.beeeam.domain.model.StatsPeriod
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeDeep
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.paceText
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** 러닝 누적 기록 카드. 고른 기간의 횟수, 총 시간, 평균 페이스, 총 거리를 보여 준다. */
@Composable
internal fun RunningStatsCard(
    totals: RunningTotals,
    period: StatsPeriod,
    onPeriodSelect: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    CumulativeStatsCard(
        title = stringResource(R.string.history_stats_running_title),
        count = totals.count,
        period = period,
        onPeriodSelect = onPeriodSelect,
        first = StatChip(R.drawable.ic_schedule, totals.duration.toElapsedText(), stringResource(R.string.history_stats_total_time)),
        second = StatChip(R.drawable.ic_speed, paceText(totals.averagePace), stringResource(R.string.history_stats_average_pace)),
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.history_distance_number, totals.distanceMeters / 1000),
            color = Color.White,
            fontSize = 48.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = stringResource(R.string.record_distance_unit),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .alignByBaseline()
                .padding(start = 8.dp),
        )
    }
}

/** 인터벌 누적 기록 카드. 고른 기간의 횟수, 누적 세트, 평균 시간, 총 운동 시간을 보여 준다. */
@Composable
internal fun IntervalStatsCard(
    totals: IntervalTotals,
    period: StatsPeriod,
    onPeriodSelect: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    CumulativeStatsCard(
        title = stringResource(R.string.history_stats_interval_title),
        count = totals.count,
        period = period,
        onPeriodSelect = onPeriodSelect,
        first = StatChip(
            R.drawable.ic_repeat,
            stringResource(R.string.history_sets_badge, totals.completedSets),
            stringResource(R.string.history_stats_total_sets),
        ),
        second = StatChip(
            R.drawable.ic_timer,
            statsDurationText(totals.averageDuration),
            stringResource(R.string.history_stats_average_time),
        ),
        modifier = modifier,
    ) {
        Text(
            text = statsDurationText(totals.duration),
            color = Color.White,
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}

/**
 * 누적 기록에 쓰는 시간 표기. 큰 숫자로 보여 주므로 초까지 두 자리로 맞춘다. (44분 00초, 1시간 05분 30초)
 */
@Composable
private fun statsDurationText(duration: Duration): String = duration.toComponents { hours, minutes, seconds, _ ->
    if (hours > 0) {
        stringResource(R.string.history_stats_hours_minutes_seconds, hours.toInt(), minutes, seconds)
    } else {
        stringResource(R.string.history_stats_minutes_seconds, minutes, seconds)
    }
}

private class StatChip(val iconRes: Int, val value: String, val label: String)

/** 주황 카드 틀. 제목과 횟수, 기간 전환, 작은 통계 두 칸, 큰 값([value]) 순서로 놓는다. */
@Composable
private fun CumulativeStatsCard(
    title: String,
    count: Int,
    period: StatsPeriod,
    onPeriodSelect: (StatsPeriod) -> Unit,
    first: StatChip,
    second: StatChip,
    modifier: Modifier = Modifier,
    value: @Composable RowScope.() -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Brush.linearGradient(listOf(AccentOrange, AccentOrangeDeep)))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.history_stats_count, count),
                color = AccentOrange,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .background(Color.White, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
        PeriodSelector(selected = period, onSelect = onPeriodSelect)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatChipItem(first, Modifier.weight(1f))
            StatChipItem(second, Modifier.weight(1f))
        }
        Row(content = value)
    }
}

/** 전체 / 월간 / 주간 전환. 고른 칸은 흰 바탕에 주황 글자로 보여 준다. */
@Composable
private fun PeriodSelector(selected: StatsPeriod, onSelect: (StatsPeriod) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.2f), CircleShape)
            .padding(4.dp),
    ) {
        StatsPeriod.entries.forEach { period ->
            val isSelected = period == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .clickable { onSelect(period) }
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                    }
                    .padding(vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(period.labelRes),
                    color = if (isSelected) AccentOrange else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

private val StatsPeriod.labelRes: Int
    get() = when (this) {
        StatsPeriod.ALL -> R.string.history_stats_period_all
        StatsPeriod.MONTH -> R.string.history_stats_period_month
        StatsPeriod.WEEK -> R.string.history_stats_period_week
    }

@Composable
private fun StatChipItem(chip: StatChip, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .background(Color.White.copy(alpha = 0.15f), CircleShape)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)), CircleShape)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .background(Color.White, CircleShape),
        ) {
            Icon(
                painter = painterResource(chip.iconRes),
                contentDescription = null,
                tint = AccentOrange,
                modifier = Modifier.size(16.dp),
            )
        }
        Column {
            Text(text = chip.value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(text = chip.label, color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, maxLines = 1)
        }
    }
}

private val CardShape = RoundedCornerShape(28.dp)

@Preview
@Composable
private fun RunningStatsCardPreview() {
    AppTheme {
        RunningStatsCard(
            totals = RunningTotals(count = 4, distanceMeters = 20570.0, duration = 107.minutes + 45.seconds),
            period = StatsPeriod.ALL,
            onPeriodSelect = {},
        )
    }
}
