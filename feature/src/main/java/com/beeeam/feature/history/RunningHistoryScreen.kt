package com.beeeam.feature.history

import com.beeeam.domain.model.RunningSummary
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** 저장된 러닝 기록 목록 화면. */
@Parcelize
data object RunningHistoryScreen : ParcelableScreen {

    /**
     * @property records 마친 러닝 기록의 요약(최신순). 처음 불러오는 중이면 null.
     * @property isRefreshing 당겨서 새로고침해 DB 를 다시 읽는 중인지 여부.
     */
    data class State(
        val records: List<RunningSummary>?,
        val isRefreshing: Boolean,
        val eventSink: (Event) -> Unit,
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        /** 목록을 아래로 당겨 DB 에서 다시 읽는다. */
        data object Refresh : Event

        /** 기록을 눌러 상세 화면을 연다. */
        data class RecordClicked(val id: Long) : Event
    }
}
