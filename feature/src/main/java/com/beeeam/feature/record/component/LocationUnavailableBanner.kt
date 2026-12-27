package com.beeeam.feature.record.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.DarkCard

/** 권한은 있지만 위치를 찾지 못했을 때 지도 위에 띄우는 안내. (기기의 위치 설정이 꺼져 있는 등) */
@Composable
internal fun LocationUnavailableBanner(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DarkCard,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 4.dp)) {
            Text(text = stringResource(R.string.record_location_unavailable), color = Color.White, fontSize = 14.sp)
            TextButton(onClick = onRetry, modifier = Modifier.align(Alignment.End)) {
                Text(text = stringResource(R.string.record_retry), color = AccentOrange, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
