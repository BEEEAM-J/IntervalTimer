package com.beeeam.feature.record.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.RunningStats
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeContainer
import com.beeeam.feature.util.SetupTextPrimary
import com.beeeam.feature.util.SetupTextSecondary
import com.beeeam.feature.util.paceText
import com.beeeam.feature.util.toElapsedText
import com.beeeam.feature.util.unitValueText
import kotlin.time.Duration

/** 러닝 중과 일시정지 중의 통계. 페이스는 최근 30초 기준이다. */
@Composable
internal fun LiveStats(stats: RunningStats, modifier: Modifier = Modifier) {
    StatCards(
        distanceLabel = stringResource(R.string.record_stat_current_distance),
        distanceMeters = stats.distanceMeters,
        paceLabel = stringResource(R.string.record_stat_current_pace),
        pace = stats.currentPace,
        timeLabel = stringResource(R.string.record_stat_current_time),
        time = stats.elapsed,
        modifier = modifier,
    )
}

/** 러닝을 마친 뒤의 통계. 페이스는 전체 평균이다. */
@Composable
internal fun FinishedStats(stats: RunningStats, modifier: Modifier = Modifier) {
    StatCards(
        distanceLabel = stringResource(R.string.record_stat_distance),
        distanceMeters = stats.distanceMeters,
        paceLabel = stringResource(R.string.record_stat_pace),
        pace = stats.averagePace,
        timeLabel = stringResource(R.string.record_stat_time),
        time = stats.elapsed,
        modifier = modifier,
    )
}

@Composable
private fun StatCards(
    distanceLabel: String,
    distanceMeters: Double,
    paceLabel: String,
    pace: Duration?,
    timeLabel: String,
    time: Duration,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DistanceCard(label = distanceLabel, meters = distanceMeters)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = paceLabel,
                value = unitValueText(
                    parts = listOf(paceText(pace) to " " + stringResource(R.string.record_pace_unit)),
                    numberStyle = SpanStyle(),
                    unitStyle = SpanStyle(color = SetupTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Normal),
                ),
                modifier = Modifier.weight(1f),
            )
            StatCard(label = timeLabel, value = AnnotatedString(time.toElapsedText()), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DistanceCard(label: String, meters: Double) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(AccentOrangeContainer, CardShape)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(text = label, color = SetupTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(
            text = unitValueText(
                parts = listOf(
                    stringResource(R.string.record_distance_number, meters / 1000) to
                        " " + stringResource(R.string.record_distance_unit),
                ),
                numberStyle = SpanStyle(fontSize = 44.sp),
                unitStyle = SpanStyle(fontSize = 16.sp),
            ),
            color = AccentOrange,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            style = NumberStyle,
        )
    }
}

@Composable
private fun StatCard(label: String, value: AnnotatedString, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .background(StatCardColor, CardShape)
            .padding(horizontal = 8.dp, vertical = 14.dp),
    ) {
        Text(text = label, color = SetupTextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = SetupTextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            style = NumberStyle,
        )
    }
}

private val CardShape = RoundedCornerShape(14.dp)

// 종료 버튼(NeutralContainer)보다 옅어야 누를 수 없는 카드로 보인다.
private val StatCardColor = Color(0xFFF5F3F3)

// 숫자 폭을 고정해 값이 바뀔 때 글자가 흔들리지 않게 한다.
private val NumberStyle = TextStyle(fontFeatureSettings = "tnum")
