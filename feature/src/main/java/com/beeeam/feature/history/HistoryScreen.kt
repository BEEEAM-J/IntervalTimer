package com.beeeam.feature.history

import com.beeeam.domain.model.IntervalSession
import com.beeeam.domain.model.RunningSummary
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** 저장된 운동 기록 목록 화면. 러닝과 인터벌 기록을 위쪽 버튼으로 전환해 본다. */
@Parcelize
data object HistoryScreen : ParcelableScreen {

    /**
     * @property kind 지금 보고 있는 기록 종류.
     * @property runningRecords 마친 러닝 기록의 요약(최신순). 처음 불러오는 중이면 null.
     * @property intervalRecords 마친 인터벌 기록(최신순). 처음 불러오는 중이면 null.
     * @property isRefreshing 당겨서 새로고침해 DB 를 다시 읽는 중인지 여부.
     */
    data class State(
        val kind: HistoryKind,
        val runningRecords: List<RunningSummary>?,
        val intervalRecords: List<IntervalSession>?,
        val isRefreshing: Boolean,
        val eventSink: (Event) -> Unit,
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        /** 위쪽 버튼으로 볼 기록 종류를 바꾼다. */
        data class KindSelected(val kind: HistoryKind) : Event

        /** 목록을 아래로 당겨 DB 에서 다시 읽는다. */
        data object Refresh : Event

        /** 러닝 기록을 눌러 상세 화면을 연다. */
        data class RunningRecordClicked(val id: Long) : Event
    }
}

/** 기록 화면에서 보여 줄 기록 종류. */
enum class HistoryKind { RUNNING, INTERVAL }
