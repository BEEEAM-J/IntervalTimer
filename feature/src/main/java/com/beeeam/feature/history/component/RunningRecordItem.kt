package com.beeeam.feature.history.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.RunningSummary
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.SetupTextPrimary
import com.beeeam.feature.util.SetupTextSecondary
import com.beeeam.feature.util.dateTimeText
import com.beeeam.feature.util.distanceText
import com.beeeam.feature.util.paceText
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** 러닝 기록 목록의 한 항목. 시작 시각, 거리, 운동 시간, 평균 페이스를 보여 주고, 누르면 상세 화면을 연다. */
@Composable
internal fun RunningRecordItem(record: RunningSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = dateTimeText(record.startedAt), color = SetupTextSecondary, fontSize = 14.sp)
            Text(
                text = distanceText(record.distanceMeters),
                color = AccentOrange,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Stat(
                    label = stringResource(R.string.record_stat_elapsed),
                    value = record.duration.toElapsedText(),
                    modifier = Modifier.weight(1f),
                )
                Stat(
                    label = stringResource(R.string.record_stat_average_pace),
                    value = paceText(record.averagePace),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, color = SetupTextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = SetupTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

@Preview
@Composable
private fun RunningRecordItemPreview() {
    RunningRecordItem(
        record = RunningSummary(
            id = 1,
            startedAt = Instant.parse("2026-11-24T09:35:24Z"),
            endedAt = Instant.parse("2026-11-24T09:41:27Z"),
            duration = 5.minutes + 47.seconds,
            pausedDuration = 15.seconds,
            distanceMeters = 362.9,
        ),
        onClick = {},
        modifier = Modifier.padding(16.dp),
    )
}
