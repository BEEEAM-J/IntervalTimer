package com.beeeam.feature.history.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.beeeam.domain.model.RunningSession
import com.beeeam.domain.repository.RunningRepository
import com.beeeam.feature.history.detail.RunningRecordDetailScreen.Event
import com.beeeam.feature.history.detail.RunningRecordDetailScreen.State
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject

/**
 * @param screen 보여 줄 기록의 id 를 담은 화면.
 * @param navigator 목록으로 돌아갈 때 쓴다.
 */
@AssistedInject
class RunningRecordDetailPresenter(
    @Assisted private val screen: RunningRecordDetailScreen,
    @Assisted private val navigator: Navigator,
    private val runningRepository: RunningRepository,
) : Presenter<State> {

    @Composable
    override fun present(): State {
        // 상세에서는 기록 하나의 경로까지 읽는다.
        val record by produceRetainedState<RunningSession?>(initialValue = null) {
            val session = runningRepository.session(screen.id)
            // 다른 곳에서 지워져 기록이 없으면 보여 줄 것이 없으므로 목록으로 돌아간다.
            if (session == null) navigator.pop() else value = session
        }

        return State(record = record) { event ->
            when (event) {
                Event.Back -> navigator.pop()
            }
        }
    }

    @CircuitInject(RunningRecordDetailScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: RunningRecordDetailScreen, navigator: Navigator): RunningRecordDetailPresenter
    }
}
