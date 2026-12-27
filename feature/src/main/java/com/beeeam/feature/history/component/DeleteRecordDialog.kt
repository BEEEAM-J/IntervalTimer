package com.beeeam.feature.history.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.beeeam.domain.model.IntervalSession
import com.beeeam.domain.model.RunningSummary
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeDim
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.DeleteRed
import com.beeeam.feature.util.dateTimeText
import com.beeeam.feature.util.distanceText
import com.beeeam.feature.util.durationText
import com.beeeam.feature.util.paceText
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** 러닝 기록 삭제 확인 창. 어떤 기록을 지우는지 알 수 있도록 날짜, 거리, 시간·페이스를 함께 보여 준다. */
@Composable
internal fun DeleteRunningRecordDialog(record: RunningSummary, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    DeleteRecordDialog(
        dateText = dateTimeText(record.startedAt),
        valueText = distanceText(record.distanceMeters),
        badgeText = stringResource(
            R.string.history_delete_running_badge,
            record.duration.toElapsedText(),
            paceText(record.averagePace) + stringResource(R.string.record_pace_unit),
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** 인터벌 기록 삭제 확인 창. 날짜, 운동한 시간, 마친 세트를 함께 보여 준다. */
@Composable
internal fun DeleteIntervalRecordDialog(record: IntervalSession, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    DeleteRecordDialog(
        dateText = dateTimeText(record.startedAt),
        valueText = durationText(record.duration.inWholeSeconds.toInt()),
        badgeText = stringResource(R.string.history_sets_badge, record.completedSets),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun DeleteRecordDialog(
    dateText: String,
    valueText: String,
    badgeText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    // 기본 폭은 좁아서 날짜와 배지가 한 줄에 들어가지 않으므로 화면 폭에 맞춰 넓힌다.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AppTheme {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(28.dp),
                color = DarkCard,
                border = BorderStroke(1.dp, DarkCardHigh),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text(
                        text = stringResource(R.string.history_delete_title),
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.history_delete_record_message),
                        color = DarkTextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    RecordSummary(
                        dateText = dateText,
                        valueText = valueText,
                        badgeText = badgeText,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        DialogButton(
                            text = stringResource(R.string.history_delete_cancel),
                            containerColor = DarkCardHigh,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        DialogButton(
                            text = stringResource(R.string.history_delete_confirm),
                            containerColor = DeleteRed,
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** 지우려는 기록을 목록 카드처럼 줄여 보여 주는 칸. */
@Composable
private fun RecordSummary(dateText: String, valueText: String, badgeText: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(DarkCardHigh, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = dateText, color = DarkTextSecondary, fontSize = 11.sp, maxLines = 1)
            Text(text = valueText, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
        RecordBadge(text = badgeText, containerColor = AccentOrangeDim, contentColor = AccentOrange)
    }
}

@Composable
private fun DialogButton(text: String, containerColor: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.height(52.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Preview
@Composable
private fun DeleteRunningRecordDialogPreview() {
    DeleteRunningRecordDialog(
        record = RunningSummary(
            id = 1,
            startedAt = Instant.parse("2026-12-06T09:30:00Z"),
            endedAt = Instant.parse("2026-12-06T09:58:15Z"),
            duration = 28.minutes + 15.seconds,
            pausedDuration = 0.seconds,
            distanceMeters = 5420.0,
        ),
        onConfirm = {},
        onDismiss = {},
    )
}
