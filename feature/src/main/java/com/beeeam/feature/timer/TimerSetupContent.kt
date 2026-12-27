package com.beeeam.feature.timer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.beeeam.feature.R
import com.beeeam.feature.component.DurationPicker
import com.beeeam.feature.component.PillButton
import com.beeeam.feature.component.SettingItem
import com.beeeam.feature.component.WheelPicker
import com.beeeam.feature.timer.IntervalTimerScreen.Event
import com.beeeam.feature.timer.IntervalTimerScreen.State
import com.beeeam.feature.timer.component.TotalDurationSection
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeBorder
import com.beeeam.feature.util.AccentOrangeDim
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DURATION_STEP_SECONDS
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.REST_MINUTES_VALUES
import com.beeeam.feature.util.REST_SECONDS_RANGE
import com.beeeam.feature.util.RestCyan
import com.beeeam.feature.util.SETS_RANGE
import com.beeeam.feature.util.SETS_VALUES
import com.beeeam.feature.util.WORK_MINUTES_VALUES
import com.beeeam.feature.util.WORK_SECONDS_RANGE
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration.Companion.seconds

/** 세트 수, 운동/휴식 시간을 설정하는 화면. */
@Composable
internal fun TimerSetupContent(state: State, modifier: Modifier = Modifier) {
    // 한 번에 하나의 Picker 만 펼친다. null 이면 모두 접힌 상태.
    var expanded by rememberSaveable { mutableStateOf<SetupField?>(null) }
    val toggle = { field: SetupField -> expanded = if (expanded == field) null else field }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            // 다른 요소가 소비하지 않은 터치(= Picker 영역 바깥)가 발생하면 Picker 를 접는다.
            .pointerInput(Unit) { detectTapGestures(onTap = { expanded = null }) },
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                // 남는 높이는 카드 사이의 여백으로 나누고, Picker 를 펼치거나 화면이 작아 넘치면 스크롤한다.
                .heightIn(min = maxHeight)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            TotalDurationSection(state = state)
            SettingItems(
                state = state,
                expanded = expanded,
                onItemClick = toggle,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            PillButton(
                iconRes = R.drawable.ic_play_arrow,
                text = stringResource(R.string.timer_start),
                onClick = { state.eventSink(Event.Start) },
                enabled = state.canStart,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingItems(
    state: State,
    expanded: SetupField?,
    onItemClick: (SetupField) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onSetsChange = { value: Int -> state.eventSink(Event.SetsChanged(value)) }
    val onWorkChange = { value: Int -> state.eventSink(Event.WorkSecondsChanged(value)) }
    val onRestChange = { value: Int -> state.eventSink(Event.RestSecondsChanged(value)) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingItem(
            title = stringResource(R.string.timer_sets_label),
            value = state.sets.toString(),
            unit = stringResource(R.string.timer_sets_suffix),
            expanded = expanded == SetupField.SETS,
            onClick = { onItemClick(SetupField.SETS) },
            onDecrease = stepAction(state.sets, -1, SETS_RANGE, onSetsChange),
            onIncrease = stepAction(state.sets, 1, SETS_RANGE, onSetsChange),
        ) {
            WheelPicker(
                value = state.sets,
                onValueChange = onSetsChange,
                values = SETS_VALUES,
                unit = stringResource(R.string.timer_sets_suffix),
                accent = Color.White,
                modifier = Modifier.weight(1f),
            )
        }
        SettingItem(
            title = stringResource(R.string.timer_work_label),
            value = state.workSeconds.seconds.toElapsedText(),
            accent = AccentOrange,
            buttonContainer = AccentOrangeDim,
            border = BorderStroke(1.dp, AccentOrangeBorder),
            expanded = expanded == SetupField.WORK,
            onClick = { onItemClick(SetupField.WORK) },
            onDecrease = stepAction(state.workSeconds, -DURATION_STEP_SECONDS, WORK_SECONDS_RANGE, onWorkChange),
            onIncrease = stepAction(state.workSeconds, DURATION_STEP_SECONDS, WORK_SECONDS_RANGE, onWorkChange),
        ) {
            DurationPicker(
                totalSeconds = state.workSeconds,
                onTotalSecondsChange = onWorkChange,
                accent = AccentOrange,
                minuteValues = WORK_MINUTES_VALUES,
            )
        }
        SettingItem(
            title = stringResource(R.string.timer_rest_label),
            value = state.restSeconds.seconds.toElapsedText(),
            accent = RestCyan,
            expanded = expanded == SetupField.REST,
            onClick = { onItemClick(SetupField.REST) },
            onDecrease = stepAction(state.restSeconds, -DURATION_STEP_SECONDS, REST_SECONDS_RANGE, onRestChange),
            onIncrease = stepAction(state.restSeconds, DURATION_STEP_SECONDS, REST_SECONDS_RANGE, onRestChange),
        ) {
            DurationPicker(
                totalSeconds = state.restSeconds,
                onTotalSecondsChange = onRestChange,
                accent = RestCyan,
                minuteValues = REST_MINUTES_VALUES,
            )
        }
    }
}

/** [value] 를 [step] 만큼 바꾸는 동작. 바꾼 값이 [range] 를 벗어나면 버튼을 막을 수 있도록 null. */
private fun stepAction(value: Int, step: Int, range: IntRange, onChange: (Int) -> Unit): (() -> Unit)? {
    val next = value + step
    return if (next in range) ({ onChange(next) }) else null
}

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun TimerSetupContentPreview() {
    AppTheme {
        TimerSetupContent(
            State(
                sets = 5,
                workSeconds = 90,
                restSeconds = 30,
                totalDuration = 570.seconds,
                canStart = true,
                preparation = null,
                session = null,
                eventSink = {},
            ),
        )
    }
}
