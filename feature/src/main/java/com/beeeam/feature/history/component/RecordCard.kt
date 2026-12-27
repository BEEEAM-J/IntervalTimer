package com.beeeam.feature.history.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.beeeam.feature.R
import com.beeeam.feature.util.AccentOrangeBorder
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary

/**
 * 기록 목록의 카드 틀. 왼쪽에 날짜와 큰 값([content]), 오른쪽에 배지([badges])와 휴지통 버튼을 둔다.
 *
 * 왼쪽으로 밀어도 삭제 버튼이 드러나고, 휴지통 버튼과 같은 [onDelete] 를 부른다.
 */
@Composable
internal fun RecordCard(
    dateText: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    badges: @Composable RowScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    SwipeToDeleteBox(onDelete = onDelete, modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RecordCardShape,
            color = DarkCard,
            border = BorderStroke(1.dp, AccentOrangeBorder),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = dateText, color = DarkTextSecondary, fontSize = 11.sp, maxLines = 1)
                    content()
                }
                badges()
                DeleteIconButton(onClick = onDelete)
            }
        }
    }
}

/** 카드 오른쪽의 작은 값 배지. (28:15, 5'12"/km, 5세트) */
@Composable
internal fun RecordBadge(text: String, containerColor: Color, contentColor: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = contentColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        modifier = modifier
            .background(containerColor, CircleShape)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    )
}

@Composable
private fun DeleteIconButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(DarkCardHigh)
            .clickable(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_delete_outline),
            contentDescription = stringResource(R.string.history_delete),
            tint = DarkTextSecondary,
            modifier = Modifier.size(15.dp),
        )
    }
}
