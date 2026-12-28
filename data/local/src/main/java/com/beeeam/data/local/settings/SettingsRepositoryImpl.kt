package com.beeeam.data.local.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.beeeam.domain.model.VoiceSettings
import com.beeeam.domain.repository.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * 설정 파일 하나에 DataStore 는 프로세스마다 하나만 있어야 해서, Context 확장 프로퍼티로 한 번만 만든다.
 * 같은 파일을 여는 DataStore 가 둘이면 쓰기가 서로를 덮어 DataStore 가 예외를 던진다.
 */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * DataStore(Preferences)로 앱 설정을 저장하는 [SettingsRepository] 구현체.
 *
 * 저장된 값이 없는 항목은 [VoiceSettings] 의 기본값(켜짐)을 쓴다.
 *
 * [context] 는 그래프에서 주입되는 Application Context 다.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class SettingsRepositoryImpl(
    private val context: Context,
) : SettingsRepository {

    override val voiceSettings: Flow<VoiceSettings> = context.settingsDataStore.data
        .map { it.toVoiceSettings() }
        .distinctUntilChanged()

    override suspend fun updateVoiceSettings(transform: (VoiceSettings) -> VoiceSettings) {
        context.settingsDataStore.edit { preferences ->
            val updated = transform(preferences.toVoiceSettings())
            preferences[VOICE_ENABLED] = updated.enabled
            preferences[VOICE_INTERVAL_TRANSITIONS] = updated.intervalTransitions
            preferences[VOICE_RUNNING_SPLITS] = updated.runningSplits
        }
    }

    private fun Preferences.toVoiceSettings(): VoiceSettings {
        val default = VoiceSettings()
        return VoiceSettings(
            enabled = this[VOICE_ENABLED] ?: default.enabled,
            intervalTransitions = this[VOICE_INTERVAL_TRANSITIONS] ?: default.intervalTransitions,
            runningSplits = this[VOICE_RUNNING_SPLITS] ?: default.runningSplits,
        )
    }

    private companion object {
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val VOICE_INTERVAL_TRANSITIONS = booleanPreferencesKey("voice_interval_transitions")
        val VOICE_RUNNING_SPLITS = booleanPreferencesKey("voice_running_splits")
    }
}
