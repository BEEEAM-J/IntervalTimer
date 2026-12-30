package com.beeeam.feature.record.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.RunningGoalSetting
import com.beeeam.domain.model.RunningGoalType
import com.beeeam.feature.R
import com.beeeam.feature.component.StepperButton
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeDim
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkTextSecondary
import kotlin.time.Duration

/**
 * 러닝 시작 전에 목표를 고르는 카드. (#61)
 *
 * 위쪽 탭으로 목표 없음·거리·시간 중 하나를 고르고, 거리나 시간이면 −/+ 와 빠른 선택으로 값을 정한다.
 * 목표 없음이면 자유 러닝 안내를 보여 준다.
 */
@Composable
internal fun GoalCard(
    goal: RunningGoalSetting,
    onSelectType: (RunningGoalType) -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onSelectDistance: (Int) -> Unit,
    onSelectDuration: (Duration) -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GoalTabs(selected = goal.type, onSelect = onSelectType)
            AnimatedContent(
                targetState = goal.type,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                contentAlignment = Alignment.Center,
                label = "goalContent",
            ) { type ->
                when (type) {
                    RunningGoalType.NONE -> FreeRun()
                    RunningGoalType.DISTANCE -> GoalValue(
                        value = stringResource(R.string.record_goal_distance_number, goal.distanceMeters / 1000.0),
                        unit = stringResource(R.string.record_distance_unit),
                        goal = goal,
                        onIncrease = onIncrease,
                        onDecrease = onDecrease,
                        presets = RunningGoalSetting.DISTANCE_PRESETS_METERS.map { meters ->
                            Preset(
                                label = stringResource(R.string.record_goal_distance_preset, meters / 1000),
                                selected = goal.distanceMeters == meters,
                                onClick = { onSelectDistance(meters) },
                            )
                        },
                    )
                    RunningGoalType.TIME -> GoalValue(
                        value = goal.duration.inWholeMinutes.toString(),
                        unit = stringResource(R.string.record_goal_minutes_unit),
                        goal = goal,
                        onIncrease = onIncrease,
                        onDecrease = onDecrease,
                        presets = RunningGoalSetting.DURATION_PRESETS.map { duration ->
                            Preset(
                                label = stringResource(R.string.record_goal_duration_preset, duration.inWholeMinutes.toInt()),
                                selected = goal.duration == duration,
                                onClick = { onSelectDuration(duration) },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalTabs(selected: RunningGoalType, onSelect: (RunningGoalType) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkCard, CircleShape)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        GoalTabLabels.forEach { (type, labelRes) ->
            val isSelected = type == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(type) })
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    color = if (isSelected) Color.Black else DarkTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
        }
    }
}

private val GoalTabLabels = listOf(
    RunningGoalType.NONE to R.string.record_goal_none,
    RunningGoalType.DISTANCE to R.string.record_goal_distance,
    RunningGoalType.TIME to R.string.record_goal_time,
)

@Composable
private fun FreeRun() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(AccentOrangeDim, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_tab_record),
                contentDescription = null,
                tint = AccentOrange,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = stringResource(R.string.record_goal_free_title),
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = stringResource(R.string.record_goal_free_description),
            color = DarkTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

private class Preset(val label: String, val selected: Boolean, val onClick: () -> Unit)

@Composable
private fun GoalValue(
    value: String,
    unit: String,
    goal: RunningGoalSetting,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    presets: List<Preset>,
) {
    val title = stringResource(if (goal.type == RunningGoalType.TIME) R.string.record_goal_time else R.string.record_goal_distance)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepperButton(
                iconRes = R.drawable.ic_remove,
                contentDescription = stringResource(R.string.record_goal_decrease, title),
                color = AccentOrange,
                containerColor = AccentOrangeDim,
                enabled = goal.canDecrease,
                onStep = onDecrease,
            )
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = unit,
                    color = AccentOrange,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier
                        .alignByBaseline()
                        .padding(start = 8.dp),
                )
            }
            StepperButton(
                iconRes = R.drawable.ic_add,
                contentDescription = stringResource(R.string.record_goal_increase, title),
                color = AccentOrange,
                containerColor = AccentOrangeDim,
                enabled = goal.canIncrease,
                onStep = onIncrease,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { preset ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (preset.selected) AccentOrangeDim else DarkCard)
                        .clickable(role = Role.Button, onClick = preset.onClick)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = preset.label,
                        color = if (preset.selected) AccentOrange else DarkTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun GoalCardPreview() {
    AppTheme {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            RunningGoalType.entries.forEach { type ->
                GoalCard(
                    goal = RunningGoalSetting(type = type),
                    onSelectType = {},
                    onIncrease = {},
                    onDecrease = {},
                    onSelectDistance = {},
                    onSelectDuration = {},
                )
            }
        }
    }
}
