package com.beeeam.feature.history

import com.beeeam.domain.model.IntervalSession
import com.beeeam.domain.model.IntervalTotals
import com.beeeam.domain.model.RunningSummary
import com.beeeam.domain.model.RunningTotals
import com.beeeam.domain.model.StatsPeriod
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** 저장된 운동 기록 목록 화면. 러닝과 인터벌 기록을 위쪽 버튼으로 전환해 본다. */
@Parcelize
data object HistoryScreen : ParcelableScreen {

    /**
     * @property kind 지금 보고 있는 기록 종류.
     * @property runningSort 러닝 기록의 정렬 기준.
     * @property intervalSort 인터벌 기록의 정렬 기준.
     * @property runningStatsPeriod 러닝 누적 기록의 기간.
     * @property intervalStatsPeriod 인터벌 누적 기록의 기간.
     * @property runningTotals [runningStatsPeriod] 동안의 러닝 누적 기록. 처음 불러오는 중이면 null.
     * @property intervalTotals [intervalStatsPeriod] 동안의 인터벌 누적 기록. 처음 불러오는 중이면 null.
     * @property runningRecords 마친 러닝 기록의 요약([runningSort] 순서). 처음 불러오는 중이면 null.
     * @property intervalRecords 마친 인터벌 기록([intervalSort] 순서). 처음 불러오는 중이면 null.
     * @property isRefreshing 당겨서 새로고침해 DB 를 다시 읽는 중인지 여부.
     * @property pendingDelete 삭제 확인 창을 띄운 기록. 창이 없으면 null.
     * @property isDeleteFailed 기록 삭제에 실패해 안내를 보여 줘야 하는지 여부. 보여 준 뒤 [Event.DeleteFailureShown] 으로 끈다.
     */
    data class State(
        val kind: HistoryKind,
        val runningSort: RunningSort,
        val intervalSort: IntervalSort,
        val runningStatsPeriod: StatsPeriod,
        val intervalStatsPeriod: StatsPeriod,
        val runningTotals: RunningTotals?,
        val intervalTotals: IntervalTotals?,
        val runningRecords: List<RunningSummary>?,
        val intervalRecords: List<IntervalSession>?,
        val isRefreshing: Boolean,
        val pendingDelete: DeleteTarget?,
        val isDeleteFailed: Boolean,
        val eventSink: (Event) -> Unit,
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        /** 위쪽 버튼으로 볼 기록 종류를 바꾼다. */
        data class KindSelected(val kind: HistoryKind) : Event

        /** 러닝 기록의 정렬 기준을 바꾼다. */
        data class RunningSortSelected(val sort: RunningSort) : Event

        /** 인터벌 기록의 정렬 기준을 바꾼다. */
        data class IntervalSortSelected(val sort: IntervalSort) : Event

        /** 누적 기록 카드의 기간을 바꾼다. 러닝과 인터벌은 따로 기억한다. */
        data class StatsPeriodSelected(val kind: HistoryKind, val period: StatsPeriod) : Event

        /** 목록을 아래로 당겨 DB 에서 다시 읽는다. */
        data object Refresh : Event

        /** 러닝 기록을 눌러 상세 화면을 연다. */
        data class RunningRecordClicked(val id: Long) : Event

        /** 기록의 휴지통 버튼이나 밀어서 나온 삭제 버튼을 눌러 확인 창을 띄운다. */
        data class DeleteClicked(val target: DeleteTarget) : Event

        /** 확인 창에서 삭제를 눌러 기록을 지운다. */
        data object DeleteConfirmed : Event

        /** 확인 창을 닫는다. */
        data object DeleteDismissed : Event

        /** 삭제 실패 안내를 다 보여 줬다. */
        data object DeleteFailureShown : Event
    }
}

/** 기록 화면에서 보여 줄 기록 종류. */
enum class HistoryKind { RUNNING, INTERVAL }

/** 러닝 기록 정렬 기준. 거리와 시간은 긴 것부터 보여 준다. */
enum class RunningSort { LATEST, DISTANCE, TIME }

/** 인터벌 기록 정렬 기준. 세트와 시간은 많은 것부터 보여 준다. */
enum class IntervalSort { LATEST, SETS, TIME }

/** 지우려는 기록. 러닝과 인터벌은 DB 가 달라서 종류도 함께 들고 있다. */
data class DeleteTarget(val kind: HistoryKind, val id: Long)
