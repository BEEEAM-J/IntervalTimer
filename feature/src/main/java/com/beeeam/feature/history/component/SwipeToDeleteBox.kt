package com.beeeam.feature.history.component

import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.R
import com.beeeam.feature.util.DeleteRed
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 왼쪽으로 밀었을 때 드러나는 빨간 삭제 버튼의 폭. */
private val DeleteActionWidth = 80.dp

/**
 * 손을 뗀 뒤 기준점으로 붙는 움직임과, 끝까지 밀고 나서 카드가 돌아오는 움직임.
 * 기본 스프링은 느려서 끝까지 민 뒤 빨간 삭제 표시가 오래 남아 보이므로 짧게 잡는다.
 */
private val SnapSpec = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
private val ReturnSpec = tween<Float>(durationMillis = 150)

/** 기록 카드의 모서리. 카드와 그 뒤의 삭제 버튼이 한 덩어리로 보이도록 같은 모양으로 자른다. */
internal val RecordCardShape = RoundedCornerShape(20.dp)

/**
 * Closed: 닫힘, Open: 삭제 버튼이 드러난 상태, Delete: 카드를 끝까지 밀어 바로 삭제를 부른 상태.
 * Delete 에 멈추면 카드를 다시 닫고 삭제 버튼을 누른 것과 같이 [SwipeToDeleteBox] 의 onDelete 를 부른다.
 */
private enum class SwipeState { Closed, Open, Delete }

/**
 * 왼쪽으로 밀면 오른쪽에 빨간 삭제 버튼이 드러나는 기록 카드 틀.
 *
 * 삭제 버튼을 누르거나 카드를 왼쪽 끝까지 쭉 밀면 [onDelete] 를 부른다. 바로 지우지 않고 확인 창을 띄우는 쪽에 맡기며,
 * 부를 때 카드를 다시 닫아서 확인 창에서 취소해도 카드가 열린 채로 남지 않게 한다.
 */
@Composable
internal fun SwipeToDeleteBox(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val actionWidthPx = with(density) { DeleteActionWidth.toPx() }
    val state = remember {
        AnchoredDraggableState(
            initialValue = SwipeState.Closed,
            anchors = DraggableAnchors {
                SwipeState.Closed at 0f
                SwipeState.Open at -actionWidthPx
            },
        )
    }
    val scope = rememberCoroutineScope()
    val currentOnDelete by rememberUpdatedState(onDelete)
    var widthPx by remember { mutableFloatStateOf(0f) }

    // 카드 폭을 알아야 끝까지 민 위치를 정할 수 있어서, 폭이 정해지면 Delete 기준점을 더한다.
    LaunchedEffect(widthPx) {
        if (widthPx <= actionWidthPx) return@LaunchedEffect
        state.updateAnchors(
            DraggableAnchors {
                SwipeState.Closed at 0f
                SwipeState.Open at -actionWidthPx
                SwipeState.Delete at -widthPx
            },
        )
    }
    LaunchedEffect(state.settledValue) {
        if (state.settledValue != SwipeState.Delete) return@LaunchedEffect
        currentOnDelete()
        state.animateTo(SwipeState.Closed, ReturnSpec)
    }

    Box(
        modifier = modifier
            .clip(RecordCardShape)
            .onSizeChanged { widthPx = it.width.toFloat() },
    ) {
        // 닫혀 있을 때 둥근 모서리 가장자리로 빨간색이 비치지 않도록, 카드가 밀렸을 때만 그린다.
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier
                .matchParentSize()
                .drawBehind { if (state.offset < 0f) drawRect(DeleteRed) },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    // 끝까지 밀수록 버튼 자리를 드러난 폭만큼 넓혀서, 아이콘과 글자가 빨간 영역 가운데를 따라간다.
                    .layout { measurable, constraints ->
                        val revealed = -(state.offset.takeUnless { it.isNaN() } ?: 0f)
                        val width = maxOf(actionWidthPx, revealed).roundToInt().coerceAtMost(constraints.maxWidth)
                        val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                        layout(width, constraints.maxHeight) { placeable.place(0, 0) }
                    }
                    .clickable {
                        scope.launch { state.animateTo(SwipeState.Closed) }
                        onDelete()
                    },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete_outline),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.history_delete_confirm),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(state.offset.takeUnless { it.isNaN() }?.roundToInt() ?: 0, 0) }
                .anchoredDraggable(
                    state = state,
                    orientation = Orientation.Horizontal,
                    flingBehavior = AnchoredDraggableDefaults.flingBehavior(state = state, animationSpec = SnapSpec),
                ),
        ) {
            content()
        }
    }
}
