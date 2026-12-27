package com.beeeam.feature.history.component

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
import com.beeeam.domain.model.IntervalConfig
import com.beeeam.domain.model.IntervalSession
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeDim
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.dateTimeText
import com.beeeam.feature.util.durationText
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * 인터벌 기록 목록의 한 항목. 시작 시각, 운동한 시간, 마친 세트를 보여 준다.
 *
 * 완료·중단 여부와 운동·휴식 설정은 v2 디자인에 없어서 보여 주지 않는다.
 * 인터벌 기록은 카드가 전부라 상세 화면이 없다.
 */
@Composable
internal fun IntervalRecordItem(record: IntervalSession, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    RecordCard(
        dateText = dateTimeText(record.startedAt),
        onDelete = onDelete,
        modifier = modifier,
        badges = {
            RecordBadge(
                text = stringResource(R.string.history_sets_badge, record.completedSets),
                containerColor = AccentOrangeDim,
                contentColor = AccentOrange,
            )
        },
    ) {
        Text(
            text = durationText(record.duration.inWholeSeconds.toInt()),
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Preview
@Composable
private fun IntervalRecordItemPreview() {
    AppTheme {
        IntervalRecordItem(
            record = IntervalSession(
                id = 1,
                startedAt = Instant.parse("2026-11-25T12:28:00Z"),
                endedAt = Instant.parse("2026-11-25T12:37:30Z"),
                config = IntervalConfig(sets = 5, workDuration = 90.seconds, restDuration = 30.seconds),
                completedSets = 5,
                duration = 9.minutes + 30.seconds,
            ),
            onDelete = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
