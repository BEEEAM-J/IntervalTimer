package com.beeeam.feature.util

import androidx.compose.ui.graphics.Color

internal val WorkColor = Color(0xFF2E7D32)
// 흰 글씨를 올려도 읽히도록 채도와 밝기를 낮춘 하늘색
internal val RestColor = Color(0xFF5E9CBA)
internal val WorkContainer = Color(0xFFE8F5E9)
internal val NeutralContainer = Color(0xFFEFEDED)
internal val FinishColor = Color(0xFFB8860B)
internal val FinishHighlight = Color(0xFFFFECB3)
internal val FinishButtonBottom = Color(0xFFFFF6DF)
internal val OnFinishButton = Color(0xFF785900)

internal val AccentOrange = Color(0xFFFF5722)
internal val AccentOrangeContainer = Color(0xFFFFECE6)
internal val AccentOrangeDeep = Color(0xFFB02F00)
internal val OnAccentOrangeContainer = Color(0xFF541200)
internal val SetupBackground = Color(0xFFFBF9F9)
internal val SetupTextPrimary = Color(0xFF1B1C1C)
internal val SetupTextSecondary = Color(0xFF5B4039)
internal val SetupTextTertiary = Color(0xFF5C5C5C)

// v2 디자인의 어두운 배경과 그 위의 카드, 카드 위의 버튼·칩
internal val DarkBackground = Color(0xFF09090B)
internal val DarkCard = Color(0xFF16161A)
internal val DarkCardHigh = Color(0xFF222228)
internal val DarkTextSecondary = Color(0xFFA1A1AA)
// 어두운 카드 위에 올리는 주황색 계열의 칩 배경과 카드 테두리
internal val AccentOrangeDim = Color(0xFF2E160F)
internal val AccentOrangeBorder = Color(0xFF301E1A)
internal val RestCyan = Color(0xFF22D3EE)

internal val SETS_VALUES = (1..20).toList()
internal val WORK_MINUTES_VALUES = (0..20).toList()
internal val REST_MINUTES_VALUES = (0..10).toList()
// -/+ 버튼 한 번에 바뀌는 시간. 초 휠의 간격과 같아야 두 방법으로 고른 값이 어긋나지 않는다.
internal const val DURATION_STEP_SECONDS = 5
internal val SECONDS_VALUES = (0..55 step DURATION_STEP_SECONDS).toList()

// -/+ 버튼으로 바꿀 수 있는 범위. 최댓값은 휠로 고를 수 있는 값과 같고, 운동 시간은 시작할 수 없는 0초까지 내려가지 않는다.
internal val SETS_RANGE = SETS_VALUES.first()..SETS_VALUES.last()
internal val WORK_SECONDS_RANGE = DURATION_STEP_SECONDS..WORK_MINUTES_VALUES.last() * 60 + SECONDS_VALUES.last()
internal val REST_SECONDS_RANGE = 0..REST_MINUTES_VALUES.last() * 60 + SECONDS_VALUES.last()