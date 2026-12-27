package com.beeeam.feature.timer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.Phase
import com.beeeam.domain.model.TimerProgress
import com.beeeam.feature.R
import com.beeeam.feature.component.InfoCard
import com.beeeam.feature.component.InfoValue
import com.beeeam.feature.component.PillButton
import com.beeeam.feature.timer.IntervalTimerScreen.Event
import com.beeeam.feature.timer.IntervalTimerScreen.Session
import com.beeeam.feature.timer.component.PhaseLabel
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeBorder
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.RestCyan
import com.beeeam.feature.util.toClockText
import kotlin.time.Duration.Companion.seconds

/**
 * 운동 중 / 휴식 중 화면. 모든 세트를 마치면 [TimerFinishedContent] 를 보여준다.
 *
 * 운동과 휴식은 색과 문구만 다르므로 하나의 카드로 그려, 페이즈가 바뀔 때 색이 자연스럽게 바뀌도록 한다.
 */
@Composable
internal fun TimerRunningContent(session: Session, eventSink: (Event) -> Unit, modifier: Modifier = Modifier) {
    if (session.progress.phase == Phase.FINISHED) {
        TimerFinishedContent(session = session, eventSink = eventSink, modifier = modifier)
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PhaseCard(session = session, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard(label = stringResource(R.string.timer_current_set), modifier = Modifier.weight(1f)) {
                InfoValue(
                    value = session.progress.currentSet.toString(),
                    suffix = stringResource(R.string.timer_set_total, session.totalSets),
                )
            }
            InfoCard(label = stringResource(R.string.timer_remaining_total), modifier = Modifier.weight(1f)) {
                InfoValue(value = session.progress.remainingTotal.toClockText())
            }
        }
        NextStepCard(session = session)
        RunningControls(isPaused = session.isPaused, eventSink = eventSink)
    }
}

@Composable
private fun PhaseCard(session: Session, modifier: Modifier = Modifier) {
    val isWork = session.progress.phase == Phase.WORK
    val accent by animateColorAsState(targetValue = if (isWork) AccentOrange else RestCyan, label = "phaseAccent")
    // 휴식 카드는 테두리 없이 그린다. 운동에서 휴식으로 넘어갈 때 테두리도 함께 서서히 사라진다.
    val border by animateColorAsState(
        targetValue = if (isWork) AccentOrangeBorder else AccentOrangeBorder.copy(alpha = 0f),
        label = "phaseBorder",
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkCard,
        border = BorderStroke(1.dp, border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            PhaseLabel(
                text = stringResource(if (isWork) R.string.timer_phase_work else R.string.timer_phase_rest_short),
                color = accent,
            )
            Text(
                text = session.progress.remainingInPhase.toClockText(),
                color = Color.White,
                fontSize = 96.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            PhaseProgressBar(progress = session.phaseProgress, color = accent)
        }
    }
}

/** 현재 페이즈의 남은 비율만큼 채워진 막대. 페이즈가 진행될수록 줄어든다. */
@Composable
private fun PhaseProgressBar(progress: Float, color: Color) {
    // 타이머가 일정 간격으로 갱신되므로 막대가 끊기지 않게 사이를 이어 준다.
    val animated by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f), label = "phaseProgress")
    Box(
        modifier = Modifier
            .width(240.dp)
            .height(8.dp)
            .background(DarkCardHigh, CircleShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .background(color, CircleShape),
        )
    }
}

/** 현재 페이즈가 끝난 뒤 이어질 단계와 그 길이. 마지막 세트 운동 중이면 운동 완료를 알린다. */
@Composable
private fun NextStepCard(session: Session) {
    val (name, color) = when (session.nextPhase) {
        Phase.WORK -> stringResource(R.string.timer_phase_work) to AccentOrange
        Phase.REST -> stringResource(R.string.timer_phase_rest_short) to RestCyan
        Phase.FINISHED -> stringResource(R.string.timer_phase_finish) to Color.White
    }
    Surface(shape = RoundedCornerShape(24.dp), color = DarkCard, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhaseLabel(
                text = stringResource(R.string.timer_next_step, name),
                color = color,
                textColor = DarkTextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            // 운동 완료 뒤에는 이어질 시간이 없으므로 숫자를 숨긴다. 자리는 남겨 카드 높이가 바뀌지 않게 한다.
            InfoValue(
                value = session.nextPhaseDuration.toClockText(),
                color = color,
                modifier = Modifier.alpha(if (session.nextPhase == Phase.FINISHED) 0f else 1f),
            )
        }
    }
}

@Composable
private fun RunningControls(isPaused: Boolean, eventSink: (Event) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(
            iconRes = R.drawable.ic_stop,
            text = stringResource(R.string.timer_stop),
            onClick = { eventSink(Event.Stop) },
            containerColor = DarkCard,
            contentColor = Color.White,
            modifier = Modifier.weight(1f),
        )
        PillButton(
            iconRes = if (isPaused) R.drawable.ic_play_arrow else R.drawable.ic_pause,
            text = stringResource(if (isPaused) R.string.timer_resume else R.string.timer_pause),
            onClick = { eventSink(if (isPaused) Event.Resume else Event.Pause) },
            containerColor = Color.White,
            contentColor = Color.Black,
            modifier = Modifier.weight(1f),
        )
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun TimerRunningContentPreview() {
    AppTheme {
        TimerRunningContent(
            session = Session(
                progress = TimerProgress(
                    phase = Phase.WORK,
                    currentSet = 2,
                    remainingSets = 4,
                    remainingInPhase = 18.seconds,
                    remainingTotal = 148.seconds,
                ),
                totalSets = 5,
                isPaused = false,
                phaseProgress = 0.6f,
                nextPhase = Phase.REST,
                nextPhaseDuration = 60.seconds,
                totalDuration = 690.seconds,
                totalWorkDuration = 450.seconds,
                totalRestDuration = 240.seconds,
            ),
            eventSink = {},
        )
    }
}
