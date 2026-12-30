package com.beeeam.feature.main.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.beeeam.feature.main.MainTab
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkTextSecondary

private val ItemSize = 48.dp
private val ItemSpacing = 8.dp
private val BarPadding = 8.dp

/** 누르고 있는 동안 바를 키우는 비율. 바 위아래 여백(12dp) 안에서 커지도록 작게 잡는다. */
private const val PressedScale = 1.2f

/**
 * 누르고 있는 동안 바 배경만 좌우로 더 늘리는 비율(바 폭 기준). 바 전체를 가로로 더 키우면 아이콘이 찌그러지므로,
 * 아이콘은 [PressedScale] 로 고르게 키우고 배경만 양옆으로 넓힌다.
 */
private const val PressedWiden = 0.08f

/**
 * 아이콘만 표시하는 알약 모양의 하단 탭 바. 선택된 탭은 주황색 원으로 강조한다.
 *
 * 누르면 바가 살짝 커지고, 누른 채로 좌우로 밀면 주황 원이 손가락 아래 탭으로 따라간다.
 * 탭 화면은 손을 뗄 때만 바꾼다. 밀면서 지나가는 탭마다 화면을 바꾸면 지도 같은 무거운 화면이 연달아 그려지기 때문이다.
 *
 * @param transparent 바 뒤 배경을 비울지 여부. 지도 화면에서는 지도 위에 알약만 떠 있게 한다.
 */
@Composable
internal fun MainBottomBar(
    tabs: List<MainTab>,
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    transparent: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    var pressed by remember { mutableStateOf(false) }
    // 누르고 있는 동안 손가락 아래에 있는 탭. 누르지 않을 때는 null 이고 선택된 탭을 보여준다.
    var touchedIndex by remember { mutableStateOf<Int?>(null) }
    val indicatorIndex = touchedIndex ?: tabs.indexOf(selectedTab)

    val scale by animateFloatAsState(
        targetValue = if (pressed) PressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "barScale",
    )
    val widen by animateFloatAsState(
        targetValue = if (pressed) PressedWiden else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "barWiden",
    )
    val indicatorOffset by animateDpAsState(
        targetValue = (ItemSize + ItemSpacing) * indicatorIndex,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "indicatorOffset",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (transparent) Color.Transparent else DarkBackground)
            .navigationBarsPadding()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .drawBehind {
                    val extra = size.width * widen
                    drawRoundRect(
                        color = DarkCard,
                        topLeft = Offset(-extra / 2, 0f),
                        size = Size(size.width + extra, size.height),
                        cornerRadius = CornerRadius(size.height / 2),
                    )
                }
                .pointerInput(tabs) {
                    val paddingPx = BarPadding.toPx()
                    val stepPx = (ItemSize + ItemSpacing).toPx()
                    // 탭 사이 간격의 가운데를 경계로 삼아, 손가락이 어느 탭에 더 가까운지로 고른다.
                    fun indexAt(x: Float): Int =
                        ((x - paddingPx + ItemSpacing.toPx() / 2) / stepPx).toInt().coerceIn(0, tabs.lastIndex)

                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var index = indexAt(down.position.x)
                        pressed = true
                        touchedIndex = index
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                if (!change.pressed) {
                                    currentOnTabSelected(tabs[index])
                                    break
                                }
                                val newIndex = indexAt(change.position.x)
                                if (newIndex != index) {
                                    index = newIndex
                                    touchedIndex = index
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                            }
                        } finally {
                            // 다른 제스처에 빼앗기거나 바가 사라져도 커진 채로 남지 않게 한다.
                            pressed = false
                            touchedIndex = null
                        }
                    }
                }
                .padding(BarPadding),
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                    .size(ItemSize)
                    .background(AccentOrange, CircleShape),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(ItemSpacing)) {
                tabs.forEachIndexed { index, tab ->
                    MainBottomBarItem(
                        tab = tab,
                        highlighted = index == indicatorIndex,
                        selected = tab == selectedTab,
                        onClick = { onTabSelected(tab) },
                    )
                }
            }
        }
    }
}

/**
 * 탭 아이콘. 터치는 바 전체가 받으므로 여기서는 누름을 처리하지 않고,
 * 화면 읽기(TalkBack)로 고를 수 있도록 탭 역할과 선택 동작만 접근성 정보로 남긴다.
 */
@Composable
private fun MainBottomBarItem(tab: MainTab, highlighted: Boolean, selected: Boolean, onClick: () -> Unit) {
    val iconColor by animateColorAsState(
        targetValue = if (highlighted) Color.White else DarkTextSecondary,
        label = "tabIcon",
    )
    val label = stringResource(tab.labelRes)
    Box(
        modifier = Modifier
            .size(ItemSize)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                onClick {
                    onClick()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(tab.iconRes),
            // 라벨을 표시하지 않으므로 탭 이름은 접근성 설명으로만 제공한다.
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(24.dp),
        )
    }
}
