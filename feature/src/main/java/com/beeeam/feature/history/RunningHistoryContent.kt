package com.beeeam.feature.history

import androidx.compose.foundation.layout.Arrangement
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
 * @param records 마친 러닝 기록. 처음 불러오는 중이면 null 이고, 이때는 빈 안내가 깜빡이지 않도록 아무것도 그리지 않는다.
 */
@Composable
internal fun RunningHistoryContent(records: List<RunningSummary>?, onRecordClick: (Long) -> Unit) {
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
            items(records, key = { it.id }) { record ->
                RunningRecordItem(record = record, onClick = { onRecordClick(record.id) })
            }
        }
    }
}
