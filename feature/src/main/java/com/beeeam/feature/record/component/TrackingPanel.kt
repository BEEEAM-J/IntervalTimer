package com.beeeam.feature.record.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.beeeam.domain.model.RunningSession
import com.beeeam.domain.model.TrackingState
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.NeutralContainer
import com.beeeam.feature.util.SetupTextPrimary
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** 패널 위쪽 모서리의 둥근 정도. 지도가 이만큼 패널 뒤로 들어간다. */
internal val TrackingPanelCorner = 20.dp

/**
 * 러닝 기록을 조작하고 진행 상황을 보여 주는 지도 아래쪽 패널.
 *
 * 시작 전에는 시작 버튼만, 그 뒤로는 거리·페이스·시간과 상태에 맞는 버튼을 보여 준다.
 *
 * @param onConfirm 완료 화면을 확인하고 시작 전으로 돌아간다.
 */
@Composable
internal fun TrackingPanel(
    tracking: TrackingState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(topStart = TrackingPanelCorner, topEnd = TrackingPanelCorner),
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (tracking) {
                TrackingState.Idle -> Unit
                is TrackingState.Running -> LiveStats(tracking.session.stats())
                is TrackingState.Paused -> LiveStats(tracking.session.stats())
                is TrackingState.Finished -> FinishedStats(tracking.session.stats())
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val buttonModifier = Modifier.weight(1f)
                when (tracking) {
                    TrackingState.Idle ->
                        PrimaryButton(R.drawable.ic_play_arrow, stringResource(R.string.record_tracking_start), onStart, buttonModifier)
                    is TrackingState.Running -> {
                        PrimaryButton(R.drawable.ic_pause, stringResource(R.string.record_tracking_pause), onPause, buttonModifier)
                        StopButton(onStop, buttonModifier)
                    }
                    is TrackingState.Paused -> {
                        PrimaryButton(R.drawable.ic_play_arrow, stringResource(R.string.record_tracking_resume), onResume, buttonModifier)
                        StopButton(onStop, buttonModifier)
                    }
                    is TrackingState.Finished ->
                        PrimaryButton(R.drawable.ic_check, stringResource(R.string.record_tracking_confirm), onConfirm, buttonModifier)
                }
            }
        }
    }
}

@Composable
private fun PrimaryButton(@DrawableRes icon: Int, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PanelButton(icon, text, onClick, containerColor = AccentOrange, contentColor = Color.White, modifier = modifier)
}

@Composable
private fun StopButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PanelButton(
        icon = R.drawable.ic_stop,
        text = stringResource(R.string.record_tracking_stop),
        onClick = onClick,
        containerColor = NeutralContainer,
        contentColor = SetupTextPrimary,
        modifier = modifier,
    )
}

@Composable
private fun PanelButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        modifier = modifier.height(52.dp),
    ) {
        // 바로 옆 글자가 버튼의 뜻을 전하므로 아이콘은 읽어 주지 않는다.
        Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, fontWeight = FontWeight.Bold, maxLines = 1)
    }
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
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(
            TrackingState.Idle,
            TrackingState.Running(session),
            TrackingState.Paused(session),
            TrackingState.Finished(session),
        ).forEach {
            TrackingPanel(tracking = it, onStart = {}, onPause = {}, onResume = {}, onStop = {}, onConfirm = {})
        }
    }
}
