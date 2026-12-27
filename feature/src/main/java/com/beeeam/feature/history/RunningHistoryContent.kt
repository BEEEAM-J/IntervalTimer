package com.beeeam.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.beeeam.domain.model.RunningSummary
import com.beeeam.feature.R
import com.beeeam.feature.history.component.RunningRecordItem

/**
 * 러닝 기록 목록.
 *
 * @param header 목록 맨 위에 함께 스크롤되는 제목과 정렬 버튼. 기록이 없으면 그리지 않는다.
 * @param onDelete 기록의 휴지통 버튼이나 밀어서 나온 삭제 버튼을 눌렀을 때. 기록 id 를 넘긴다.
 * @param records 마친 러닝 기록. 처음 불러오는 중이면 null 이고, 이때는 빈 안내가 깜빡이지 않도록 아무것도 그리지 않는다.
 */
@Composable
internal fun RunningHistoryContent(
    records: List<RunningSummary>?,
    onRecordClick: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    header: @Composable () -> Unit,
) {
    when {
        records == null -> Unit
        records.isEmpty() -> HistoryEmptyContent(
            title = stringResource(R.string.history_empty_title),
            description = stringResource(R.string.history_empty_description),
        )
        else -> LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // 누적 기록 카드와 "기록 목록" 줄을 한 항목으로 위아래로 쌓는다.
            item(key = HEADER_KEY) { Column { header() } }
            items(records, key = { it.id }) { record ->
                RunningRecordItem(
                    modifier = Modifier.animateItem(),
                    record = record,
                    onClick = { onRecordClick(record.id) },
                    onDelete = { onDelete(record.id) },
                )
            }
        }
    }
}
