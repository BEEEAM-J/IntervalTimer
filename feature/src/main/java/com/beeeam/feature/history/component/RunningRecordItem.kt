package com.beeeam.feature.history.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.RunningSummary
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeDim
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.dateTimeText
import com.beeeam.feature.util.paceText
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** 러닝 기록 목록의 한 항목. 시작 시각, 거리, 운동 시간, 평균 페이스를 보여 주고, 누르면 상세 화면을 연다. */
@Composable
internal fun RunningRecordItem(
    record: RunningSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RecordCard(
        dateText = dateTimeText(record.startedAt),
        onDelete = onDelete,
        onClick = onClick,
        modifier = modifier,
        badges = {
            RecordBadge(text = record.duration.toElapsedText(), containerColor = DarkCardHigh, contentColor = Color.White)
            RecordBadge(
                text = paceText(record.averagePace) + stringResource(R.string.record_pace_unit),
                containerColor = AccentOrangeDim,
                contentColor = AccentOrange,
            )
        },
    ) {
        Row {
            Text(
                text = stringResource(R.string.history_distance_number, record.distanceMeters / 1000),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = stringResource(R.string.record_distance_unit),
                color = AccentOrange,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .alignByBaseline()
                    .padding(start = 4.dp),
            )
        }
    }
}

@Preview
@Composable
private fun RunningRecordItemPreview() {
    AppTheme {
        RunningRecordItem(
            record = RunningSummary(
                id = 1,
                startedAt = Instant.parse("2026-11-24T09:35:24Z"),
                endedAt = Instant.parse("2026-11-24T10:03:39Z"),
                duration = 28.minutes + 15.seconds,
                pausedDuration = 15.seconds,
                distanceMeters = 5420.0,
            ),
            onClick = {},
            onDelete = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
