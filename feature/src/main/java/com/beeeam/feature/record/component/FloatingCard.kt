package com.beeeam.feature.record.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.beeeam.feature.util.DarkBackground

/** 지도 위에 떠 있는 어두운 카드. 목표 카드와 기록 카드가 함께 쓴다. (v2 디자인, #61) */
@Composable
internal fun FloatingCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(FloatingCardCorner),
        color = DarkBackground,
        // 밝은 지도 위에서도 카드가 떠 보이도록 그림자를 둔다.
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.padding(16.dp)) { content() }
    }
}

internal val FloatingCardCorner = 28.dp
