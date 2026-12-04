package com.beeeam.feature.history.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.RunningSession
import com.beeeam.feature.R
import com.beeeam.feature.history.detail.RunningRecordDetailScreen.Event
import com.beeeam.feature.history.detail.RunningRecordDetailScreen.State
import com.beeeam.feature.history.component.DeleteFailureSnackbarEffect
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.SetupBackground
import com.beeeam.feature.util.SetupTextPrimary
import com.beeeam.feature.util.SetupTextSecondary
import com.beeeam.feature.util.dateTimeText
import com.beeeam.feature.util.distanceText
import com.beeeam.feature.util.paceText
import com.beeeam.feature.util.toElapsedText
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

/** 탭 위를 덮는 전체 화면이라, 상태바와 내비게이션 바 영역은 직접 비운다. */
@CircuitInject(RunningRecordDetailScreen::class, AppScope::class)
@Composable
fun RunningRecordDetailUi(state: State, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    DeleteFailureSnackbarEffect(
        isDeleteFailed = state.isDeleteFailed,
        snackbarHostState = snackbarHostState,
        onShown = { state.eventSink(Event.DeleteFailureShown) },
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SetupBackground)
            .systemBarsPadding(),
    ) {
        Content(state)
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (state.isDeleteDialogVisible) {
        AlertDialog(
            onDismissRequest = { state.eventSink(Event.DeleteDismissed) },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_message)) },
            confirmButton = {
                TextButton(onClick = { state.eventSink(Event.DeleteConfirmed) }) {
                    Text(stringResource(R.string.history_delete_confirm), color = AccentOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { state.eventSink(Event.DeleteDismissed) }) {
                    Text(stringResource(R.string.history_delete_cancel), color = SetupTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun Content(state: State) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            title = state.record?.let { dateTimeText(it.startedAt) }.orEmpty(),
            onBack = { state.eventSink(Event.Back) },
            onDelete = { state.eventSink(Event.DeleteClicked) },
        )
        val record = state.record ?: return@Column
        RouteMap(
            segments = record.segments,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        Stats(record = record, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit, onDelete: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.history_back),
                tint = SetupTextPrimary,
            )
        }
        Text(
            text = title,
            color = SetupTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDelete) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.history_delete),
                tint = SetupTextSecondary,
            )
        }
    }
}

@Composable
private fun Stats(record: RunningSession, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = distanceText(record.distanceMeters),
                color = AccentOrange,
                fontSize = 30.sp,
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
                    value = paceText(record.stats().averagePace),
                    modifier = Modifier.weight(1f),
                )
                Stat(
                    label = stringResource(R.string.history_stat_paused),
                    value = record.pausedDuration.toElapsedText(),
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
