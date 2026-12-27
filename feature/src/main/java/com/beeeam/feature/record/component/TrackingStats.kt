package com.beeeam.feature.record.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.RunningStats
import com.beeeam.feature.R
import com.beeeam.feature.component.InfoCard
import com.beeeam.feature.component.InfoValue
import com.beeeam.feature.timer.component.PhaseLabel
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeBorder
import com.beeeam.feature.util.AccentOrangeDim
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.paceText
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration

/** 러닝 중과 일시정지 중의 통계. 페이스는 최근 30초 기준이다. */
@Composable
internal fun LiveStats(stats: RunningStats, isPaused: Boolean, modifier: Modifier = Modifier) {
    StatCards(
        distanceLabel = stringResource(R.string.record_stat_current_distance),
        distanceMeters = stats.distanceMeters,
        isActive = !isPaused,
        paceLabel = stringResource(R.string.record_stat_current_pace),
        pace = stats.currentPace,
        timeLabel = stringResource(R.string.record_stat_current_time),
        time = stats.elapsed,
        modifier = modifier,
        badge = { StatusBadge(status = if (isPaused) TrackingStatus.PAUSED else TrackingStatus.RUNNING) },
    )
}

/** 러닝을 마친 뒤의 통계. 페이스는 전체 평균이다. */
@Composable
internal fun FinishedStats(stats: RunningStats, modifier: Modifier = Modifier) {
    StatCards(
        distanceLabel = stringResource(R.string.record_stat_distance),
        distanceMeters = stats.distanceMeters,
        isActive = true,
        paceLabel = stringResource(R.string.record_stat_pace),
        pace = stats.averagePace,
        timeLabel = stringResource(R.string.record_stat_time),
        time = stats.elapsed,
        modifier = modifier,
        badge = { StatusBadge(status = TrackingStatus.COMPLETE) },
    )
}

/** 거리 카드의 배지로 보여 주는 기록 상태. 일시 정지만 주황 대신 무채색으로 그려 기록이 멈춰 있음을 알린다. */
private enum class TrackingStatus(val labelRes: Int, val isActive: Boolean) {
    RUNNING(R.string.record_status_running, true),
    PAUSED(R.string.record_status_paused, false),
    COMPLETE(R.string.record_status_complete, true),
}

/**
 * 거리 카드와 그 아래 페이스·시간 카드. 러닝 화면과 기록 상세 화면이 함께 쓴다.
 *
 * @param isActive 거리 카드를 주황으로 강조할지 여부. 일시 정지 중에는 무채색으로 그린다.
 * @param badge 거리 카드 오른쪽 위에 붙는 배지. (러닝 상태, 기록 날짜)
 * @param badgeOnTop 배지를 이름 줄에 맞춰 위에 둘지 여부. 날짜처럼 긴 배지는 위에 둬야 거리 숫자가 카드 폭을 다 쓴다.
 */
@Composable
internal fun StatCards(
    distanceLabel: String,
    distanceMeters: Double,
    isActive: Boolean,
    paceLabel: String,
    pace: Duration?,
    timeLabel: String,
    time: Duration,
    modifier: Modifier = Modifier,
    badgeOnTop: Boolean = false,
    badge: @Composable () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DistanceCard(
            label = distanceLabel,
            meters = distanceMeters,
            isActive = isActive,
            badgeOnTop = badgeOnTop,
            badge = badge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard(label = paceLabel, modifier = Modifier.weight(1f)) {
                InfoValue(
                    value = paceText(pace),
                    suffix = stringResource(R.string.record_pace_unit),
                    fontSize = SubStatFontSize,
                )
            }
            InfoCard(label = timeLabel, modifier = Modifier.weight(1f)) {
                InfoValue(value = time.toElapsedText(), fontSize = SubStatFontSize)
            }
        }
    }
}

/** 반으로 나뉜 카드에서 10'00" 같은 긴 페이스나 1시간 넘는 시간도 단위까지 잘리지 않게 거리보다 작은 크기를 쓴다. */
private val SubStatFontSize = 30.sp

@Composable
private fun DistanceCard(
    label: String,
    meters: Double,
    isActive: Boolean,
    badgeOnTop: Boolean,
    badge: @Composable () -> Unit,
) {
    val accent by animateColorAsState(
        targetValue = if (isActive) AccentOrange else DarkTextSecondary,
        label = "distanceAccent",
    )
    // 일시 정지 중에는 테두리를 서서히 지워 카드가 꺼진 것처럼 보이게 한다.
    val border by animateColorAsState(
        targetValue = if (isActive) AccentOrangeBorder else AccentOrangeBorder.copy(alpha = 0f),
        label = "distanceBorder",
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkCard,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        val distance: @Composable () -> Unit = {
            PhaseLabel(text = label, color = accent, fontSize = 13.sp)
            InfoValue(
                value = stringResource(R.string.record_distance_number, meters / 1000),
                suffix = stringResource(R.string.record_distance_unit),
                fontSize = 48.sp,
            )
        }
        if (badgeOnTop) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { distance() }
                Box(modifier = Modifier.align(Alignment.TopEnd)) { badge() }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { distance() }
                badge()
            }
        }
    }
}

@Composable
private fun StatusBadge(status: TrackingStatus) {
    Text(
        text = stringResource(status.labelRes),
        color = if (status.isActive) AccentOrange else DarkTextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier
            .background(if (status.isActive) AccentOrangeDim else DarkCardHigh, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
