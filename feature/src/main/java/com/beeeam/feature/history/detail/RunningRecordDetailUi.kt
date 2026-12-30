package com.beeeam.feature.history.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.domain.model.RunningSession
import com.beeeam.feature.R
import com.beeeam.feature.history.detail.RunningRecordDetailScreen.Event
import com.beeeam.feature.history.detail.RunningRecordDetailScreen.State
import com.beeeam.feature.record.component.FloatingCard
import com.beeeam.feature.record.component.MyLocationButton
import com.beeeam.feature.record.component.StatCards
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkNavigationBarIconsEffect
import com.beeeam.feature.util.DarkStatusBarIconsEffect
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.dateTimeText
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlin.math.roundToInt

/**
 * 러닝 기록 상세. 경로 지도가 화면 전체를 채우고, 아래쪽에 떠 있는 카드에 거리·페이스·시간을 보여 준다. (v2 디자인, #61)
 *
 * 탭 위를 덮는 전체 화면이라 시스템 바 아이콘 색을 직접 맞춘다. 상태바와 내비게이션 바 뒤가 모두 밝은 지도라 어둡게 둔다.
 */
@CircuitInject(RunningRecordDetailScreen::class, AppScope::class)
@Composable
fun RunningRecordDetailUi(state: State, modifier: Modifier = Modifier) {
    DarkStatusBarIconsEffect()
    DarkNavigationBarIconsEffect()
    AppTheme {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(DarkBackground),
        ) {
            val record = state.record
            var recenterRequest by remember { mutableIntStateOf(0) }
            // 카드와 그 아래 여백이 차지하는 높이. 경로가 카드 밑으로 숨지 않게 지도에서 뺀다.
            var bottomCoveredPx by remember { mutableIntStateOf(0) }
            val density = LocalDensity.current
            if (record != null) {
                RouteMap(
                    segments = record.segments,
                    // 경로가 상태바와 뒤로 가기 버튼 밑, 카드 밑으로 숨지 않게 그 자리를 빼고 맞춘다.
                    contentPadding = PaddingValues(
                        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + MapTopOverlayHeight,
                        bottom = with(density) { bottomCoveredPx.toDp() },
                    ),
                    recenterRequest = recenterRequest,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            BackButton(
                onClick = { state.eventSink(Event.Back) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(16.dp),
            )
            if (record != null) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp),
                ) {
                    MyLocationButton(
                        onClick = { recenterRequest++ },
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                    StatsCard(
                        record = record,
                        modifier = Modifier.onGloballyPositioned { coordinates ->
                            val rootHeight = coordinates.findRootCoordinates().size.height
                            bottomCoveredPx = (rootHeight - coordinates.positionInRoot().y).roundToInt()
                        },
                    )
                }
            }
        }
    }
}

/** 지도 위쪽의 뒤로 가기 버튼이 차지하는 높이(버튼 48dp + 여백 16dp). */
private val MapTopOverlayHeight = 64.dp

@Composable
private fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = DarkCard,
        contentColor = Color.White,
        shadowElevation = 4.dp,
        modifier = modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.history_back),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** 지도 위에 떠 있는 카드. 러닝을 마친 화면과 같은 카드에, 상태 배지 대신 기록 날짜를 붙인다. */
@Composable
private fun StatsCard(record: RunningSession, modifier: Modifier = Modifier) {
    FloatingCard(modifier = modifier) {
        StatCards(
            distanceLabel = stringResource(R.string.record_stat_distance),
            distanceMeters = record.distanceMeters,
            isActive = true,
            paceLabel = stringResource(R.string.record_stat_pace),
            pace = record.stats().averagePace,
            timeLabel = stringResource(R.string.record_stat_time),
            time = record.duration,
            badgeOnTop = true,
            badge = { DateChip(text = dateTimeText(record.startedAt)) },
        )
    }
}

@Composable
private fun DateChip(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .background(DarkCardHigh, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_calendar),
            contentDescription = null,
            tint = DarkTextSecondary,
            modifier = Modifier.size(12.dp),
        )
        Text(text = text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
