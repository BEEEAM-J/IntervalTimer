package com.beeeam.feature.history.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beeeam.feature.R
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkTextSecondary

/**
 * 기록 목록 위의 "기록 목록" 제목과 정렬 버튼.
 *
 * @param options 정렬 기준과 그 이름. 고른 기준은 흰 바탕으로 보여 준다.
 */
@Composable
internal fun <T> RecordListHeader(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.history_list_title),
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f),
        )
        Row(
            modifier = Modifier
                .background(DarkCard, CircleShape)
                .padding(4.dp),
        ) {
            options.forEach { (option, label) ->
                val isSelected = option == selected
                Text(
                    text = label,
                    color = if (isSelected) Color.Black else DarkTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) Color.White else Color.Transparent)
                        .clickable { onSelect(option) }
                        .semantics {
                            role = Role.RadioButton
                            this.selected = isSelected
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
