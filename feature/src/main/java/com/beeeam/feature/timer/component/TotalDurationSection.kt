package com.beeeam.feature.timer.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.R
import com.beeeam.feature.timer.IntervalTimerScreen
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.toElapsedText

/** 설정한 값으로 계산한 총 운동 시간과 세트·휴식 횟수를 보여주는 카드. */
@Composable
internal fun TotalDurationSection(state: IntervalTimerScreen.State, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkCard,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.timer_total_duration_label),
                color = DarkTextSecondary,
                fontSize = 14.sp,
            )
            Text(
                // 세트와 시간을 크게 잡으면 1시간을 넘으므로 시간 단위까지 보여 준다.
                text = state.totalDuration.toElapsedText(),
                color = Color.White,
                fontSize = 64.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            Text(
                // 휴식은 세트 사이에만 있어서 세트 수보다 한 번 적다.
                text = stringResource(R.string.timer_total_duration_summary, state.sets, state.sets - 1),
                color = DarkTextSecondary,
                fontSize = 13.sp,
                modifier = Modifier
                    .background(DarkCardHigh, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}
