package com.beeeam.feature.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary

/** 아이콘과 글자가 있는 알약 모양 버튼. 기본은 화면의 주된 동작에 쓰는 주황색이다. */
@Composable
internal fun PillButton(
    @DrawableRes iconRes: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = AccentOrange,
    contentColor: Color = Color.Black,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = DarkCardHigh,
            disabledContentColor = DarkTextSecondary,
        ),
        modifier = modifier.height(64.dp),
    ) {
        // 바로 옆 글자가 버튼의 뜻을 전하므로 아이콘은 읽어 주지 않는다.
        Icon(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(8.dp))
        // 지도 위 카드처럼 버튼 두 개가 좁게 나란히 놓이면 "일시 정지" 가 잘리지 않도록 글자를 줄인다.
        Text(
            text = text,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 20.sp),
        )
    }
}
