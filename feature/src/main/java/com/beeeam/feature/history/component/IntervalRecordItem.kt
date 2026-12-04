package com.beeeam.feature.history.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.IntervalConfig
import com.beeeam.domain.model.IntervalSession
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.NeutralContainer
import com.beeeam.feature.util.SetupTextPrimary
import com.beeeam.feature.util.SetupTextSecondary
import com.beeeam.feature.util.WorkColor
import com.beeeam.feature.util.WorkContainer
import com.beeeam.feature.util.dateTimeText
import com.beeeam.feature.util.durationText
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** 인터벌 기록 목록의 한 항목. 시작 시각, 완료·중단 여부, 마친 세트, 설정, 운동 시간을 보여 주고, 삭제 아이콘이 있다. */
@Composable
internal fun IntervalRecordItem(record: IntervalSession, onDeleteClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = dateTimeText(record.startedAt),
                    color = SetupTextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )
                ResultBadge(completed = record.isCompleted)
            }
            Text(
                text = stringResource(R.string.history_interval_sets, record.completedSets, record.config.sets),
                color = AccentOrange,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = configText(record.config),
                    color = SetupTextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = stringResource(R.string.record_stat_elapsed), color = SetupTextSecondary, fontSize = 12.sp)
                    Text(
                        text = record.duration.toElapsedText(),
                        color = SetupTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                IconButton(onClick = onDeleteClick, modifier = Modifier.padding(start = 4.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.history_delete),
                        tint = SetupTextSecondary,
                    )
                }
            }
        }
    }
}

/** 모든 세트를 마쳤으면 "완료", 중간에 그만뒀으면 "중단". */
@Composable
private fun ResultBadge(completed: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (completed) WorkContainer else NeutralContainer,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(if (completed) R.string.history_interval_completed else R.string.history_interval_stopped),
            color = if (completed) WorkColor else SetupTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** "운동 30초 · 휴식 10초". 휴식이 0 이면 "휴식 없음". */
@Composable
private fun configText(config: IntervalConfig): String {
    val work = durationText(config.workDuration.inWholeSeconds.toInt())
    return if (config.restDuration == Duration.ZERO) {
        stringResource(R.string.history_interval_config_no_rest, work)
    } else {
        stringResource(R.string.history_interval_config, work, durationText(config.restDuration.inWholeSeconds.toInt()))
    }
}

@Preview
@Composable
private fun IntervalRecordItemCompletedPreview() {
    IntervalRecordItem(
        record = IntervalSession(
            id = 1,
            startedAt = Instant.parse("2026-11-25T12:28:00Z"),
            endedAt = Instant.parse("2026-11-25T12:28:25Z"),
            config = IntervalConfig(sets = 3, workDuration = 5.seconds, restDuration = 5.seconds),
            completedSets = 3,
            duration = 25.seconds,
        ),
        onDeleteClick = {},
        modifier = Modifier.padding(16.dp),
    )
}

@Preview
@Composable
private fun IntervalRecordItemStoppedPreview() {
    IntervalRecordItem(
        record = IntervalSession(
            id = 2,
            startedAt = Instant.parse("2026-11-25T12:30:00Z"),
            endedAt = Instant.parse("2026-11-25T12:30:12Z"),
            config = IntervalConfig(sets = 5, workDuration = 30.seconds, restDuration = Duration.ZERO),
            completedSets = 0,
            duration = 12.seconds,
        ),
        onDeleteClick = {},
        modifier = Modifier.padding(16.dp),
    )
}
