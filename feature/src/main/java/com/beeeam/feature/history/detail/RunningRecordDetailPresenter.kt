package com.beeeam.feature.history.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.beeeam.domain.model.RunningSession
import com.beeeam.domain.repository.RunningRepository
import com.beeeam.feature.history.detail.RunningRecordDetailScreen.Event
import com.beeeam.feature.history.detail.RunningRecordDetailScreen.State
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.launch

/**
 * @param screen 보여 줄 기록의 id 를 담은 화면.
 * @param navigator 뒤로 가거나 삭제한 뒤 목록으로 돌아갈 때 쓴다.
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
        var isDeleteDialogVisible by rememberRetained { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        return State(record = record, isDeleteDialogVisible = isDeleteDialogVisible) { event ->
            when (event) {
                Event.Back -> navigator.pop()
                Event.DeleteClicked -> isDeleteDialogVisible = true
                Event.DeleteDismissed -> isDeleteDialogVisible = false
                Event.DeleteConfirmed -> {
                    isDeleteDialogVisible = false
                    // 지운 뒤 목록으로 돌아간다. 목록은 DB 가 바뀌면 스스로 갱신된다.
                    scope.launch {
                        runningRepository.delete(screen.id)
                        navigator.pop()
                    }
                }
            }
        }
    }

    @CircuitInject(RunningRecordDetailScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: RunningRecordDetailScreen, navigator: Navigator): RunningRecordDetailPresenter
    }
}
