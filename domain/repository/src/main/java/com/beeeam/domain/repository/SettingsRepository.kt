package com.beeeam.domain.repository

import com.beeeam.domain.model.RunningGoalSetting
import com.beeeam.domain.model.VoiceSettings
import kotlinx.coroutines.flow.Flow

/** 앱 설정을 기기에 저장하고 불러온다. 앱을 다시 켜도 마지막으로 고른 값이 유지된다. */
interface SettingsRepository {

    /** 지금 저장된 음성 안내 설정. 바꾸면 새 값이 다시 온다. */
    val voiceSettings: Flow<VoiceSettings>

    /**
     * 저장된 설정을 [transform] 으로 바꿔 저장한다.
     *
     * 저장된 값을 읽어 바꾸는 과정이 한 번에 처리되므로, 스위치를 빠르게 여러 번 눌러도 앞선 변경이 덮이지 않는다.
     */
    suspend fun updateVoiceSettings(transform: (VoiceSettings) -> VoiceSettings)

    /** 러닝 시작 전에 마지막으로 고른 목표. 바꾸면 새 값이 다시 온다. */
    val runningGoal: Flow<RunningGoalSetting>

    /** 저장된 러닝 목표를 [transform] 으로 바꿔 저장한다. [updateVoiceSettings] 처럼 읽고 바꾸는 과정이 한 번에 처리된다. */
    suspend fun updateRunningGoal(transform: (RunningGoalSetting) -> RunningGoalSetting)
}
