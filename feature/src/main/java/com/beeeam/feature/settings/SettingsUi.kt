package com.beeeam.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.beeeam.domain.model.VoiceSettings
import com.beeeam.feature.R
import com.beeeam.feature.settings.SettingsScreen.Event
import com.beeeam.feature.settings.SettingsScreen.State
import com.beeeam.feature.util.AccentOrange
import com.beeeam.feature.util.AccentOrangeDim
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.DarkBackground
import com.beeeam.feature.util.DarkCard
import com.beeeam.feature.util.DarkCardHigh
import com.beeeam.feature.util.DarkTextSecondary
import com.beeeam.feature.util.LightStatusBarIconsEffect
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
fun SettingsUi(state: State, modifier: Modifier = Modifier) {
    LightStatusBarIconsEffect()
    AppTheme {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(DarkBackground)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            // 불러오기 전에는 스위치를 그리지 않는다. 기본값으로 그렸다가 저장된 값으로 바뀌면 스위치가 움직여 보인다.
            state.voiceSettings?.let { settings ->
                SectionLabel(stringResource(R.string.settings_section_workout_alerts))
                VoiceSettingsCard(settings = settings, eventSink = state.eventSink)
                Spacer(modifier = Modifier.height(24.dp))
            }
            SectionLabel(stringResource(R.string.settings_section_app_info))
            AppInfoCard()
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = DarkTextSecondary,
        fontSize = 12.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DarkCard,
        border = BorderStroke(1.dp, DarkCardHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(content = content)
    }
}

@Composable
private fun CardDivider() {
    HorizontalDivider(color = DarkCardHigh, thickness = 1.dp)
}

/**
 * 전체 음성 알림 스위치와 종류별 스위치.
 *
 * 전체를 끄면 종류별 스위치는 값은 그대로 두고 흐리게 막는다. 다시 켜면 골라 둔 값으로 안내한다.
 */
@Composable
private fun VoiceSettingsCard(settings: VoiceSettings, eventSink: (Event) -> Unit) {
    SettingsCard {
        SettingRow(
            title = stringResource(R.string.settings_voice_title),
            description = stringResource(R.string.settings_voice_description),
            leading = { SpeakerBadge() },
        ) {
            SettingSwitch(checked = settings.enabled, onCheckedChange = { eventSink(Event.VoiceToggled(it)) })
        }
        CardDivider()
        SettingRow(
            title = stringResource(R.string.settings_interval_transitions_title),
            description = stringResource(R.string.settings_interval_transitions_description),
            enabled = settings.enabled,
        ) {
            SettingSwitch(
                checked = settings.intervalTransitions,
                enabled = settings.enabled,
                onCheckedChange = { eventSink(Event.IntervalTransitionsToggled(it)) },
            )
        }
        CardDivider()
        SettingRow(
            title = stringResource(R.string.settings_running_splits_title),
            description = stringResource(R.string.settings_running_splits_description),
            enabled = settings.enabled,
        ) {
            SettingSwitch(
                checked = settings.runningSplits,
                enabled = settings.enabled,
                onCheckedChange = { eventSink(Event.RunningSplitsToggled(it)) },
            )
        }
    }
}

/** 앱 아이콘·이름·버전과 안내 링크. 링크는 아직 연결할 곳이 없어 눌러도 동작하지 않는다. */
@Composable
private fun AppInfoCard() {
    val context = LocalContext.current
    val appInfo = remember(context) {
        val packageManager = context.packageManager
        AppInfo(
            icon = packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap(),
            versionName = packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
        )
    }
    SettingsCard {
        SettingRow(
            title = stringResource(R.string.settings_app_name),
            description = stringResource(R.string.settings_app_description),
            leading = {
                Image(
                    bitmap = appInfo.icon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            },
        ) {
            Text(
                text = stringResource(R.string.settings_app_version, appInfo.versionName),
                color = DarkTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .background(DarkCardHigh, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        CardDivider()
        LinkRow(title = stringResource(R.string.settings_privacy_policy))
        CardDivider()
        LinkRow(title = stringResource(R.string.settings_feedback))
    }
}

private class AppInfo(val icon: ImageBitmap, val versionName: String)

/**
 * 설정 카드의 한 줄. 왼쪽에 [leading], 제목과 설명, 오른쪽에 [trailing] 을 둔다.
 *
 * @param enabled false 면 글자를 흐리게 그려 지금은 바꿀 수 없는 항목임을 보여 준다.
 */
@Composable
private fun SettingRow(
    title: String,
    description: String?,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        leading?.invoke()
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .weight(1f)
                .alpha(if (enabled) 1f else DisabledAlpha),
        ) {
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            description?.let { Text(text = it, color = DarkTextSecondary, fontSize = 12.sp) }
        }
        trailing()
    }
}

@Composable
private fun LinkRow(title: String) {
    SettingRow(title = title, description = null) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = DarkTextSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SpeakerBadge() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .background(AccentOrangeDim, CircleShape),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_volume_up),
            contentDescription = null,
            tint = AccentOrange,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 디자인의 주황 스위치. 막혀 있을 때도 켜짐·꺼짐이 구분되도록 같은 색을 흐리게 쓴다. */
@Composable
private fun SettingSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = AccentOrange,
            checkedBorderColor = AccentOrange,
            uncheckedThumbColor = DarkTextSecondary,
            uncheckedTrackColor = DarkCardHigh,
            uncheckedBorderColor = DarkCardHigh,
            disabledCheckedThumbColor = Color.White.copy(alpha = DisabledAlpha),
            disabledCheckedTrackColor = AccentOrange.copy(alpha = DisabledAlpha),
            disabledCheckedBorderColor = Color.Transparent,
            disabledUncheckedThumbColor = DarkTextSecondary.copy(alpha = DisabledAlpha),
            disabledUncheckedTrackColor = DarkCardHigh.copy(alpha = DisabledAlpha),
            disabledUncheckedBorderColor = Color.Transparent,
        ),
    )
}

private const val DisabledAlpha = 0.38f
