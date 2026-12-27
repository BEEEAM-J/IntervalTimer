package com.beeeam.feature.util

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.unit.em
import com.beeeam.feature.R

/**
 * 앱 글꼴. 다른 글꼴로 바꿀 때는 이 파일의 글꼴 목록만 고치면 된다.
 *
 * 숫자의 폭이 모두 같아서, 시간이 흘러도 글자가 좌우로 흔들리지 않는다.
 */
private val AppFontFamily = FontFamily(
    Font(R.font.paperlogy_semibold, FontWeight.SemiBold),
    Font(R.font.paperlogy_extrabold, FontWeight.ExtraBold),
)

/**
 * 기울임 글꼴 파일이 따로 없으므로 글자를 직접 기울여 그린다.
 *
 * `FontStyle.Italic` 으로 두면 시스템이 정한 각도(-0.25)로 디자인보다 많이 누워서 각도를 따로 정한다.
 */
private val AppTextStyle = TextStyle(
    fontFamily = AppFontFamily,
    fontWeight = FontWeight.SemiBold,
    // 기울이면 굵은 숫자끼리 맞닿아 보이므로 조금 띄운다.
    letterSpacing = 0.02.em,
    textGeometricTransform = TextGeometricTransform(skewX = -0.18f),
)

private val AppColorScheme = darkColorScheme(
    primary = AccentOrange,
    onPrimary = Color.Black,
    background = DarkBackground,
    onBackground = Color.White,
    surface = DarkCard,
    onSurface = Color.White,
    onSurfaceVariant = DarkTextSecondary,
)

private val AppTypography = Typography().run {
    copy(
        titleLarge = titleLarge.withAppFont(),
        bodyLarge = bodyLarge.withAppFont(),
        bodyMedium = bodyMedium.withAppFont(),
        labelLarge = labelLarge.withAppFont(),
    )
}

/** 글꼴은 앱의 것으로 바꾸고 크기와 줄 높이는 그대로 둔다. */
private fun TextStyle.withAppFont(): TextStyle = merge(AppTextStyle)

/**
 * 어두운 v2 디자인의 색과 글꼴.
 *
 * 아직 밝은 디자인인 화면이 있어서, 루트가 아니라 v2 로 바꾼 화면만 감싼다.
 */
@Composable
internal fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AppColorScheme, typography = AppTypography) {
        ProvideTextStyle(value = AppTextStyle, content = content)
    }
}
