package com.beeeam.feature.settings

import com.beeeam.domain.model.VoiceSettings
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** 음성 안내 스위치와 앱 정보를 보여 주는 설정 화면. */
@Parcelize
data object SettingsScreen : ParcelableScreen {

    /**
     * @property voiceSettings 저장된 음성 안내 설정. 처음 불러오는 중이면 null.
     */
    data class State(
        val voiceSettings: VoiceSettings?,
        val eventSink: (Event) -> Unit,
    ) : CircuitUiState

    sealed interface Event : CircuitUiEvent {
        data class VoiceToggled(val enabled: Boolean) : Event
        data class IntervalTransitionsToggled(val enabled: Boolean) : Event
        data class RunningSplitsToggled(val enabled: Boolean) : Event
    }
}
