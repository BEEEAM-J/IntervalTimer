package com.beeeam.feature.history.detail

import com.beeeam.domain.model.RunningSession
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/**
 * 저장된 러닝 기록 하나의 상세 화면. 경로를 지도에 그리고 통계를 보여 주며, 기록을 삭제할 수 있다.
 *
 * @property id 보여 줄 기록의 id.
 */
@Parcelize
data class RunningRecordDetailScreen(val id: Long) : ParcelableScreen {

    /**
     * @property record 경로를 포함한 기록. 불러오는 중이면 null.
     * @property isDeleteDialogVisible 삭제 확인 창을 보여 주는지 여부.
     * @property isDeleteFailed 삭제에 실패해 안내를 보여 줘야 하는지 여부. 보여 준 뒤 [Event.DeleteFailureShown] 으로 끈다.
     */
    data class State(
        val record: RunningSession?,
        val isDeleteDialogVisible: Boolean,
        val isDeleteFailed: Boolean,
        val eventSink: (Event) -> Unit,
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        data object Back : Event
        data object DeleteClicked : Event
        data object DeleteConfirmed : Event
        data object DeleteDismissed : Event
        data object DeleteFailureShown : Event
    }
}
