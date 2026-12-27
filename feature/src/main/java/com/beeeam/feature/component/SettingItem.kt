package com.beeeam.feature.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.R
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary

/**
 * 이름과 현재 값, -/+ 버튼을 보여주는 설정 카드. 값을 누르면 아래에 [picker] 를 펼친다.
 *
 * @param value 현재 값. (5, 01:30)
 * @param unit 값 옆에 작게 붙는 단위. 없으면 null.
 * @param accent 이름 앞의 점과 이름, 버튼의 강조 색상. null 이면 점 없이 무채색으로 그린다.
 * @param buttonContainer -/+ 버튼의 배경 색상.
 * @param border 카드 테두리. 없으면 null.
 * @param onDecrease 값을 한 단계 줄인다. 더 줄일 수 없으면 null.
 * @param onIncrease 값을 한 단계 늘린다. 더 늘릴 수 없으면 null.
 * @param picker 펼쳤을 때 보여줄 Picker. 가운데 하이라이트 밴드 위에 가로로 배치된다.
 */
@Composable
internal fun SettingItem(
    title: String,
    value: String,
    expanded: Boolean,
    onClick: () -> Unit,
    onDecrease: (() -> Unit)?,
    onIncrease: (() -> Unit)?,
    modifier: Modifier = Modifier,
    unit: String? = null,
    accent: Color? = null,
    buttonContainer: Color = DarkCardHigh,
    border: BorderStroke? = null,
    picker: @Composable RowScope.() -> Unit,
) {
    val buttonColor = accent ?: Color.White
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkCard,
        border = border,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClickLabel = stringResource(R.string.timer_open_picker), onClick = onClick)
                        .padding(start = 20.dp, top = 16.dp, bottom = 12.dp),
                ) {
                    Title(title = title, accent = accent)
                    Row {
                        Text(
                            text = value,
                            color = Color.White,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline(),
                        )
                        if (unit != null) {
                            Text(
                                text = unit,
                                color = DarkTextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .alignByBaseline()
                                    .padding(start = 8.dp),
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 20.dp),
                ) {
                    StepperButton(
                        iconRes = R.drawable.ic_remove,
                        contentDescription = stringResource(R.string.timer_decrease, title),
                        color = buttonColor,
                        containerColor = buttonContainer,
                        enabled = onDecrease != null,
                        onStep = { onDecrease?.invoke() },
                    )
                    StepperButton(
                        iconRes = R.drawable.ic_add,
                        contentDescription = stringResource(R.string.timer_increase, title),
                        color = buttonColor,
                        containerColor = buttonContainer,
                        enabled = onIncrease != null,
                        onStep = { onIncrease?.invoke() },
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Picker 영역 안의 터치는 여기서 소비해 바깥 터치로 처리되지 않게 한다.
                        .pointerInput(Unit) { detectTapGestures() }
                        .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // 여러 휠에 걸쳐 선택된 줄을 표시하는 하이라이트 밴드
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PickerItemHeight)
                            .background(buttonContainer, RoundedCornerShape(16.dp)),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        picker()
                    }
                }
            }
        }
    }
}

@Composable
private fun Title(title: String, accent: Color?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (accent != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(accent, CircleShape),
            )
        }
        Text(text = title, color = accent ?: DarkTextSecondary, fontSize = 14.sp)
    }
}
