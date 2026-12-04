package com.beeeam.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.R
import com.beeeam.feature.history.HistoryScreen.Event
import com.beeeam.feature.history.HistoryScreen.State
import com.beeeam.feature.history.component.DeleteFailureSnackbarEffect
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeContainer
import com.beeeam.feature.util.SetupBackground
import com.beeeam.feature.util.SetupTextPrimary
import com.beeeam.feature.util.SetupTextSecondary
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(HistoryScreen::class, AppScope::class)
@Composable
fun HistoryUi(state: State, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    DeleteFailureSnackbarEffect(
        isDeleteFailed = state.isDeleteFailed,
        snackbarHostState = snackbarHostState,
        onShown = { state.eventSink(Event.DeleteFailureShown) },
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SetupBackground),
    ) {
        Content(state)
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (state.pendingDeleteIntervalId != null) {
        AlertDialog(
            onDismissRequest = { state.eventSink(Event.IntervalDeleteDismissed) },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_interval_delete_message)) },
            confirmButton = {
                TextButton(onClick = { state.eventSink(Event.IntervalDeleteConfirmed) }) {
                    Text(stringResource(R.string.history_delete_confirm), color = AccentOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { state.eventSink(Event.IntervalDeleteDismissed) }) {
                    Text(stringResource(R.string.history_delete_cancel), color = SetupTextSecondary)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Content(state: State) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.tab_history),
            color = SetupTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
        )
        KindSelector(
            selected = state.kind,
            onSelect = { state.eventSink(Event.KindSelected(it)) },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        // 아래로 당기면 DB 를 다시 읽는다. 목록이 비어 있어도 당길 수 있도록 빈 안내도 스크롤되는 영역에 둔다.
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { state.eventSink(Event.Refresh) },
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .padding(top = 8.dp),
        ) {
            when (state.kind) {
                HistoryKind.RUNNING -> RunningHistoryContent(
                    records = state.runningRecords,
                    onRecordClick = { state.eventSink(Event.RunningRecordClicked(it)) },
                )
                HistoryKind.INTERVAL -> IntervalHistoryContent(
                    records = state.intervalRecords,
                    onDeleteClick = { state.eventSink(Event.IntervalDeleteClicked(it)) },
                )
            }
        }
    }
}

/** 러닝·인터벌 중 볼 기록을 고르는 버튼. */
@Composable
private fun KindSelector(selected: HistoryKind, onSelect: (HistoryKind) -> Unit, modifier: Modifier = Modifier) {
    val colors = SegmentedButtonDefaults.colors(
        activeContainerColor = AccentOrangeContainer,
        activeContentColor = AccentOrange,
        activeBorderColor = AccentOrange,
        inactiveContainerColor = Color.White,
        inactiveContentColor = SetupTextSecondary,
        inactiveBorderColor = SetupTextSecondary.copy(alpha = 0.3f),
    )
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        HistoryKind.entries.forEachIndexed { index, kind ->
            SegmentedButton(
                selected = kind == selected,
                onClick = { onSelect(kind) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = HistoryKind.entries.size),
                colors = colors,
                label = { Text(stringResource(kind.labelRes), fontWeight = FontWeight.SemiBold) },
            )
        }
    }
}

private val HistoryKind.labelRes: Int
    get() = when (this) {
        HistoryKind.RUNNING -> R.string.history_kind_running
        HistoryKind.INTERVAL -> R.string.history_kind_interval
    }

/** 기록이 없을 때의 안내. 당겨서 새로고침할 수 있도록 스크롤되는 영역에 둔다. */
@Composable
internal fun HistoryEmptyContent(title: String, description: String, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = title, color = SetupTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(text = description, color = SetupTextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
    }
}
