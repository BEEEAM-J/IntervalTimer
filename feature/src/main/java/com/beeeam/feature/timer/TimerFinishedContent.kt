package com.beeeam.feature.timer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.beeeam.feature.util.AccentOrangeDim
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.RestCyan
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** 모든 세트를 마친 화면. 이번 운동의 총 시간과 세트, 운동 / 휴식 구간 합계를 보여준다. */
@Composable
internal fun TimerFinishedContent(session: Session, eventSink: (Event) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TotalCard(totalDuration = session.totalDuration, modifier = Modifier.weight(1f))
        CompletedSetsCard(sets = session.totalSets)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PhaseTotalCard(
                label = stringResource(R.string.timer_work_label),
                color = AccentOrange,
                total = session.totalWorkDuration,
                modifier = Modifier.weight(1f),
            )
            PhaseTotalCard(
                label = stringResource(R.string.timer_rest_label),
                color = RestCyan,
                total = session.totalRestDuration,
                modifier = Modifier.weight(1f),
            )
        }
        PillButton(
            iconRes = R.drawable.ic_check_bold,
            text = stringResource(R.string.timer_confirm),
            onClick = { eventSink(Event.Stop) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 화면 대부분을 차지하는 카드. 완료 배지와 총 운동 시간을 크게 보여준다. */
@Composable
private fun TotalCard(totalDuration: Duration, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkCard,
        border = BorderStroke(1.dp, AccentOrangeBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            Text(
                // 이 화면은 모든 세트를 마쳤을 때만 보이므로 항상 100% 다. 중간에 그만두면 설정 화면으로 돌아간다.
                text = stringResource(R.string.timer_finished_badge),
                color = AccentOrange,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .background(AccentOrangeDim, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Text(
                text = totalDuration.toElapsedText(),
                color = Color.White,
                fontSize = 96.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.timer_total_duration_label),
                color = DarkTextSecondary,
                fontSize = 16.sp,
            )
        }
    }
}

/** 마친 세트 수. 이름은 왼쪽, 값은 오른쪽에 둔다. */
@Composable
private fun CompletedSetsCard(sets: Int) {
    Surface(shape = RoundedCornerShape(24.dp), color = DarkCard, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.timer_completed_sets),
                color = DarkTextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            InfoValue(value = sets.toString(), suffix = stringResource(R.string.timer_sets_suffix))
        }
    }
}

/** 운동 또는 휴식 구간의 합계 시간. */
@Composable
private fun PhaseTotalCard(label: String, color: Color, total: Duration, modifier: Modifier = Modifier) {
    InfoCard(modifier = modifier, title = { PhaseLabel(text = label, color = color, fontSize = 13.sp) }) {
        InfoValue(value = total.toElapsedText())
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun TimerFinishedContentPreview() {
    AppTheme {
        TimerFinishedContent(
            session = Session(
                progress = TimerProgress(
                    phase = Phase.FINISHED,
                    currentSet = 5,
                    remainingSets = 0,
                    remainingInPhase = Duration.ZERO,
                    remainingTotal = Duration.ZERO,
                ),
                totalSets = 5,
                isPaused = true,
                phaseProgress = 0f,
                nextPhase = Phase.FINISHED,
                nextPhaseDuration = Duration.ZERO,
                totalDuration = 570.seconds,
                totalWorkDuration = 450.seconds,
                totalRestDuration = 120.seconds,
            ),
            eventSink = {},
        )
    }
}
