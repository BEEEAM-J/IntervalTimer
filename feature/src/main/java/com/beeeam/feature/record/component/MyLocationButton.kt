package com.beeeam.feature.record.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.beeeam.feature.R
import com.beeeam.feature.util.DarkCard

/** 지도를 현재 위치로 옮기고 다시 따라가게 하는 둥근 버튼. 밝은 지도 위에서 눈에 띄도록 어둡게 그린다. */
@Composable
internal fun MyLocationButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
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
                painter = painterResource(R.drawable.ic_my_location),
                contentDescription = stringResource(R.string.record_my_location),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
