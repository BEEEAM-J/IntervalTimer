package com.beeeam.feature.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkTextSecondary

/** 작은 이름 아래에 값을 크게 보여주는 어두운 카드. 값은 [content] 로 직접 그린다. */
@Composable
internal fun InfoCard(label: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    InfoCard(
        modifier = modifier,
        title = { Text(text = label, color = DarkTextSecondary, fontSize = 13.sp) },
        content = content,
    )
}

/** 이름 자리를 [title] 로 직접 그리는 [InfoCard]. 이름 앞에 색 점을 붙일 때 쓴다. */
@Composable
internal fun InfoCard(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(shape = RoundedCornerShape(24.dp), color = DarkCard, modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            title()
            content()
        }
    }
}

/** [InfoCard] 의 값. 숫자는 크게, 뒤에 붙는 [suffix] 는 작고 흐리게 그린다. (2 / 5, 5 세트)
 *
 * 좁은 화면이나 큰 글꼴에서도 단위까지 보이도록, 자리가 모자라면 값 글자를 [fontSize] 에서 줄인다.
 */
@Composable
internal fun InfoValue(
    value: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    suffix: String? = null,
    fontSize: TextUnit = 36.sp,
) {
    Row(modifier = modifier) {
        Text(
            text = value,
            color = color,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = MinValueFontSize, maxFontSize = fontSize),
            modifier = Modifier
                .alignByBaseline()
                .weight(1f, fill = false),
        )
        if (suffix != null) {
            Text(
                text = suffix,
                color = DarkTextSecondary,
                fontSize = 14.sp,
                maxLines = 1,
                modifier = Modifier
                    .alignByBaseline()
                    .padding(start = 6.dp),
            )
        }
    }
}

/** 값 글자를 줄일 때의 하한. 이보다 작으면 카드의 큰 숫자 느낌이 사라진다. */
private val MinValueFontSize = 18.sp
