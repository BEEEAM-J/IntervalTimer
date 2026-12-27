package com.beeeam.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.R
import com.beeeam.feature.history.HistoryScreen.Event
import com.beeeam.feature.history.HistoryScreen.State
import com.beeeam.feature.history.component.DeleteFailureSnackbarEffect
import com.beeeam.feature.history.component.DeleteIntervalRecordDialog
import com.beeeam.feature.history.component.DeleteRunningRecordDialog
import com.beeeam.feature.history.component.IntervalStatsCard
import com.beeeam.feature.history.component.RecordListHeader
import com.beeeam.feature.history.component.RunningStatsCard
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.LightStatusBarIconsEffect
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@CircuitInject(HistoryScreen::class, AppScope::class)
@Composable
fun HistoryUi(state: State, modifier: Modifier = Modifier) {
    LightStatusBarIconsEffect()
    AppTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        DeleteFailureSnackbarEffect(
            isDeleteFailed = state.isDeleteFailed,
            snackbarHostState = snackbarHostState,
            onShown = { state.eventSink(Event.DeleteFailureShown) },
        )
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(DarkBackground),
        ) {
            // 삭제 확인 창이 떠 있는 동안 뒤 목록을 흐리게 한다. (Android 12 미만에서는 흐림 없이 어둡게만 보인다)
            Box(modifier = Modifier.blur(if (state.pendingDelete != null) DialogBackdropBlur else 0.dp)) {
                Content(state)
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter)) { data ->
                Snackbar(snackbarData = data, containerColor = DarkCardHigh, contentColor = Color.White)
            }
        }

        state.pendingDelete?.let { target -> DeleteDialog(target = target, state = state) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Content(state: State) {
    Column(modifier = Modifier.fillMaxSize()) {
        KindSelector(
            selected = state.kind,
            onSelect = { state.eventSink(Event.KindSelected(it)) },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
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
                    onDelete = { state.eventSink(Event.DeleteClicked(DeleteTarget(HistoryKind.RUNNING, it))) },
                    header = {
                        state.runningTotals?.let { totals ->
                            RunningStatsCard(
                                totals = totals,
                                period = state.runningStatsPeriod,
                                onPeriodSelect = { state.eventSink(Event.StatsPeriodSelected(HistoryKind.RUNNING, it)) },
                                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                            )
                        }
                        RecordListHeader(
                            options = RunningSort.entries.map { it to stringResource(it.labelRes) },
                            selected = state.runningSort,
                            onSelect = { state.eventSink(Event.RunningSortSelected(it)) },
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        )
                    },
                )
                HistoryKind.INTERVAL -> IntervalHistoryContent(
                    records = state.intervalRecords,
                    onDelete = { state.eventSink(Event.DeleteClicked(DeleteTarget(HistoryKind.INTERVAL, it))) },
                    header = {
                        state.intervalTotals?.let { totals ->
                            IntervalStatsCard(
                                totals = totals,
                                period = state.intervalStatsPeriod,
                                onPeriodSelect = { state.eventSink(Event.StatsPeriodSelected(HistoryKind.INTERVAL, it)) },
                                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                            )
                        }
                        RecordListHeader(
                            options = IntervalSort.entries.map { it to stringResource(it.labelRes) },
                            selected = state.intervalSort,
                            onSelect = { state.eventSink(Event.IntervalSortSelected(it)) },
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        )
                    },
                )
            }
        }
    }
}

/** 러닝·인터벌 중 볼 기록을 고르는 알약 칩. 고른 칩은 흰 바탕에 주황 점을 붙인다. */
@Composable
private fun KindSelector(selected: HistoryKind, onSelect: (HistoryKind) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HistoryKind.entries.forEach { kind ->
            KindChip(
                label = stringResource(kind.labelRes),
                selected = kind == selected,
                onClick = { onSelect(kind) },
            )
        }
    }
}

@Composable
private fun KindChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else DarkCard)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(AccentOrange, CircleShape),
            )
        }
        Text(
            text = label,
            color = if (selected) Color.Black else DarkTextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

private val HistoryKind.labelRes: Int
    get() = when (this) {
        HistoryKind.RUNNING -> R.string.history_kind_running
        HistoryKind.INTERVAL -> R.string.history_kind_interval
    }

private val RunningSort.labelRes: Int
    get() = when (this) {
        RunningSort.LATEST -> R.string.history_sort_latest
        RunningSort.DISTANCE -> R.string.history_sort_distance
        RunningSort.TIME -> R.string.history_sort_time
    }

private val IntervalSort.labelRes: Int
    get() = when (this) {
        IntervalSort.LATEST -> R.string.history_sort_latest
        IntervalSort.SETS -> R.string.history_sort_sets
        IntervalSort.TIME -> R.string.history_sort_time
    }

/** 삭제 확인 창 뒤 목록의 흐림 정도. */
private val DialogBackdropBlur = 12.dp

/**
 * 기록 삭제 확인 창. 지우려는 기록을 목록에서 찾아 함께 보여 준다.
 * 다른 화면에서 이미 지워져 목록에 없으면 창을 띄우지 않는다.
 */
@Composable
private fun DeleteDialog(target: DeleteTarget, state: State) {
    val onConfirm = { state.eventSink(Event.DeleteConfirmed) }
    val onDismiss = { state.eventSink(Event.DeleteDismissed) }
    when (target.kind) {
        HistoryKind.RUNNING -> state.runningRecords?.find { it.id == target.id }?.let {
            DeleteRunningRecordDialog(record = it, onConfirm = onConfirm, onDismiss = onDismiss)
        }
        HistoryKind.INTERVAL -> state.intervalRecords?.find { it.id == target.id }?.let {
            DeleteIntervalRecordDialog(record = it, onConfirm = onConfirm, onDismiss = onDismiss)
        }
    }
}

/** 목록 맨 위 제목·정렬 줄의 키. 기록 id 와 겹치지 않도록 문자열을 쓴다. */
internal const val HEADER_KEY = "header"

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
            Text(text = title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(text = description, color = DarkTextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
    }
}
