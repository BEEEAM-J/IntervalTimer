package com.beeeam.feature.history.detail

import com.beeeam.domain.model.RunningSession
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/**
 * 저장된 러닝 기록 하나의 상세 화면. 경로를 지도에 그리고 통계를 보여 준다.
 *
 * 삭제는 v2 디자인대로 목록에서만 한다.
 *
 * @property id 보여 줄 기록의 id.
 */
@Parcelize
data class RunningRecordDetailScreen(val id: Long) : ParcelableScreen {

    /**
     * @property record 경로를 포함한 기록. 불러오는 중이면 null.
     */
    data class State(
        val record: RunningSession?,
        val eventSink: (Event) -> Unit,
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        data object Back : Event
    }
}
