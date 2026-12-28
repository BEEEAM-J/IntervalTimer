package com.beeeam.feature.timer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.beeeam.feature.main.HideBottomBarEffect
import com.beeeam.feature.timer.IntervalTimerScreen.Event
import com.beeeam.feature.timer.IntervalTimerScreen.State
import com.beeeam.feature.util.AppTheme
import com.beeeam.feature.util.LightStatusBarIconsEffect
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

/** 타이머 상태에 따라 설정 / 준비 중 / 진행 중 화면을 보여준다. */
@CircuitInject(IntervalTimerScreen::class, AppScope::class)
@Composable
fun IntervalTimerUi(state: State, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val currentState by rememberUpdatedState(state)

    // 타이머는 화면이 꺼져도 알림을 띄운 채 돈다. 알림 권한을 거부해도 타이머는 돌고 알림만 보이지 않는다.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { currentState.eventSink(Event.Start) }

    // 시작할 때 알림 권한을 먼저 묻는다. 권한 팝업이 닫힌 뒤에 타이머를 시작해 준비 카운트다운을 가리지 않게 한다.
    val eventSink: (Event) -> Unit = { event ->
        if (event == Event.Start && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !context.hasNotificationPermission()) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            state.eventSink(event)
        }
    }
    val uiState = state.copy(eventSink = eventSink)

    val preparation = uiState.preparation
    val session = uiState.session
    // 준비 중 / 운동 중에는 탭 이동을 막기 위해 바텀바를 숨긴다.
    HideBottomBarEffect(hidden = preparation != null || session != null)
    LightStatusBarIconsEffect()
    AppTheme {
        when {
            preparation != null -> TimerPreparingContent(preparation = preparation, eventSink = uiState.eventSink, modifier = modifier)
            session != null -> TimerRunningContent(session = session, eventSink = uiState.eventSink, modifier = modifier)
            else -> TimerSetupContent(state = uiState, modifier = modifier)
        }
    }
}

/** 알림 권한은 Android 13 부터 런타임 권한이다. 그 이전에는 항상 허용되어 있다. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Context.hasNotificationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
