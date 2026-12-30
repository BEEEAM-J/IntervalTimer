package com.beeeam.feature.record.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.beeeam.domain.model.RunningSession
import com.beeeam.domain.model.TrackingState
import com.beeeam.feature.R
import com.beeeam.feature.component.PillButton
import com.beeeam.feature.util.AppTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** 기록 상세 화면 패널 위쪽 모서리의 둥근 정도. 지도가 이만큼 패널 뒤로 들어간다. */
internal val TrackingPanelCorner = 24.dp

/**
 * 러닝 기록 중·일시정지·완료 상태에서 지도 위에 떠 있는 카드. (v2 디자인, #61)
 *
 * 거리·상태 배지·페이스·시간과 상태에 맞는 버튼을 보여 준다. 시작 전(대기)에는 [GoalCard] 와 시작 버튼을 대신 보여 주므로 그리지 않는다.
 *
 * @param onConfirm 완료 화면을 확인하고 시작 전으로 돌아간다.
 */
@Composable
internal fun TrackingPanel(
    tracking: TrackingState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tracking == TrackingState.Idle) return
    FloatingCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (tracking) {
                TrackingState.Idle -> Unit
                is TrackingState.Running -> LiveStats(tracking.session.stats(), isPaused = false)
                is TrackingState.Paused -> LiveStats(tracking.session.stats(), isPaused = true)
                is TrackingState.Finished -> FinishedStats(tracking.session.stats())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val buttonModifier = Modifier.weight(1f)
                when (tracking) {
                    TrackingState.Idle -> Unit
                    is TrackingState.Running -> {
                        SecondaryButton(R.drawable.ic_pause, stringResource(R.string.record_tracking_pause), onPause, buttonModifier)
                        PrimaryButton(R.drawable.ic_stop, stringResource(R.string.record_tracking_stop), onStop, buttonModifier)
                    }
                    is TrackingState.Paused -> {
                        SecondaryButton(R.drawable.ic_play_arrow, stringResource(R.string.record_tracking_resume), onResume, buttonModifier)
                        PrimaryButton(R.drawable.ic_stop, stringResource(R.string.record_tracking_stop), onStop, buttonModifier)
                    }
                    is TrackingState.Finished ->
                        PrimaryButton(R.drawable.ic_check_bold, stringResource(R.string.record_tracking_confirm), onConfirm, buttonModifier)
                }
            }
        }
    }
}

/** 시작 전 화면의 시작 버튼. 바텀바 바로 위, 지도 위에 떠 있다. */
@Composable
internal fun StartButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PrimaryButton(
        R.drawable.ic_play_arrow,
        stringResource(R.string.record_tracking_start),
        onClick,
        modifier
            .fillMaxWidth()
            .shadow(12.dp, CircleShape),
    )
}

@Composable
private fun PrimaryButton(@DrawableRes icon: Int, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PillButton(iconRes = icon, text = text, onClick = onClick, modifier = modifier)
}

/** 일시 정지·재개처럼 기록을 이어 가는 동작. 기록을 끝내는 주황 버튼과 구분되도록 흰색으로 그린다. */
@Composable
private fun SecondaryButton(@DrawableRes icon: Int, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PillButton(
        iconRes = icon,
        text = text,
        onClick = onClick,
        containerColor = Color.White,
        contentColor = Color.Black,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun TrackingPanelPreview() {
    val session = RunningSession(
        id = 0,
        startedAt = Instant.fromEpochMilliseconds(0),
        endedAt = null,
        segments = emptyList(),
        duration = 18.minutes,
        pausedDuration = Duration.ZERO,
    )
    AppTheme {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(
                TrackingState.Running(session),
                TrackingState.Paused(session),
                TrackingState.Finished(session),
            ).forEach {
                TrackingPanel(tracking = it, onPause = {}, onResume = {}, onStop = {}, onConfirm = {})
            }
        }
    }
}
