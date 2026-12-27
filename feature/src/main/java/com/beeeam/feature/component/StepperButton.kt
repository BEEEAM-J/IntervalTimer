package com.beeeam.feature.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private val REPEAT_START_DELAY = 400.milliseconds
private val REPEAT_INTERVAL = 100.milliseconds

/**
 * 값을 한 단계씩 바꾸는 원형 버튼. 누르고 있으면 손을 뗄 때까지 [onStep] 을 계속 부른다.
 *
 * @param enabled 값이 끝에 닿아 더 바꿀 수 없으면 false.
 */
@Composable
internal fun StepperButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    color: Color,
    containerColor: Color,
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnStep by rememberUpdatedState(onStep)
    // 길게 눌러 이미 값이 바뀌었으면, 손을 뗄 때 오는 클릭으로 한 번 더 바꾸지 않는다.
    var hasRepeated by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (!isPressed) {
            hasRepeated = false
            return@LaunchedEffect
        }
        delay(REPEAT_START_DELAY)
        hasRepeated = true
        while (true) {
            currentOnStep()
            delay(REPEAT_INTERVAL)
        }
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = color),
                enabled = enabled,
                role = Role.Button,
                onClick = { if (!hasRepeated) onStep() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (enabled) color else color.copy(alpha = 0.3f),
            modifier = Modifier.size(20.dp),
        )
    }
}
