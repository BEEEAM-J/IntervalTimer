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
import com.beeeam.feature.R
import com.beeeam.feature.component.InfoCard
import com.beeeam.feature.component.InfoValue
import com.beeeam.feature.component.PillButton
import com.beeeam.feature.timer.IntervalTimerScreen.Event
import com.beeeam.feature.timer.IntervalTimerScreen.Preparation
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeBorder
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.inWholeSecondsCeil
import com.beeeam.feature.util.toElapsedText
import kotlin.time.Duration.Companion.seconds

/** 운동 시작 전 준비 카운트다운 화면. 카운트다운이 끝나면 "GO!" 를 보여준다. */
@Composable
internal fun TimerPreparingContent(preparation: Preparation, eventSink: (Event) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CountdownCard(preparation = preparation, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard(label = stringResource(R.string.timer_total_sets), modifier = Modifier.weight(1f)) {
                InfoValue(value = preparation.totalSets.toString(), suffix = stringResource(R.string.timer_sets_suffix))
            }
            InfoCard(label = stringResource(R.string.timer_total_time), modifier = Modifier.weight(1f)) {
                InfoValue(value = preparation.totalDuration.toElapsedText(), color = AccentOrange)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton(
                iconRes = R.drawable.ic_close,
                text = stringResource(R.string.timer_stop),
                onClick = { eventSink(Event.Stop) },
                containerColor = DarkCard,
                contentColor = Color.White,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                iconRes = R.drawable.ic_play_arrow,
                text = stringResource(R.string.timer_skip_preparation),
                onClick = { eventSink(Event.SkipPreparation) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 화면 대부분을 차지하는 카드. 가운데에 남은 초를 크게 보여준다. */
@Composable
private fun CountdownCard(preparation: Preparation, modifier: Modifier = Modifier) {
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
                text = stringResource(R.string.timer_phase_preparing),
                color = AccentOrange,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = if (preparation.isGo) {
                    stringResource(R.string.timer_go)
                } else {
                    preparation.remaining.inWholeSecondsCeil().toString()
                },
                color = Color.White,
                fontSize = 120.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.timer_preparing_caption),
                color = DarkTextSecondary,
                fontSize = 13.sp,
                modifier = Modifier
                    .background(DarkCardHigh, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun TimerPreparingContentPreview() {
    AppTheme {
        TimerPreparingContent(
            preparation = Preparation(
                totalSets = 5,
                totalDuration = 570.seconds,
                remaining = 10.seconds,
                progress = 1f,
                isGo = false,
            ),
            eventSink = {},
        )
    }
}
