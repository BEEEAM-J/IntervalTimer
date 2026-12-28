package com.beeeam.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.beeeam.domain.model.VoiceSettings
import com.beeeam.domain.repository.SettingsRepository
import com.beeeam.feature.settings.SettingsScreen.Event
import com.beeeam.feature.settings.SettingsScreen.State
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.launch

/** 저장된 설정을 보여 주고, 스위치를 바꾸면 바로 저장한다. 화면에는 저장된 값이 다시 와서 반영된다. */
@CircuitInject(SettingsScreen::class, AppScope::class)
@Inject
class SettingsPresenter(
    private val settingsRepository: SettingsRepository,
) : Presenter<State> {

    @Composable
    override fun present(): State {
        // 탭을 오갈 때 다시 읽는 동안 스위치가 깜빡이지 않도록 마지막 값을 유지한다.
        val voiceSettings by settingsRepository.voiceSettings.collectAsRetainedState(initial = null)
        val scope = rememberCoroutineScope()

        fun update(transform: (VoiceSettings) -> VoiceSettings) {
            scope.launch { settingsRepository.updateVoiceSettings(transform) }
        }

        return State(voiceSettings = voiceSettings) { event ->
            when (event) {
                is Event.VoiceToggled -> update { it.copy(enabled = event.enabled) }
                is Event.IntervalTransitionsToggled -> update { it.copy(intervalTransitions = event.enabled) }
                is Event.RunningSplitsToggled -> update { it.copy(runningSplits = event.enabled) }
            }
        }
    }
}
