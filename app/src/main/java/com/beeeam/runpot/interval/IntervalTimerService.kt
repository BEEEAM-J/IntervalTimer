package com.beeeam.runpot.interval

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.getSystemService
import com.beeeam.domain.model.IntervalTimerState
import com.beeeam.domain.model.VoiceSettings
import com.beeeam.domain.repository.IntervalTimer
import com.beeeam.domain.repository.SettingsRepository
import com.beeeam.runpot.RunpotApplication
import com.beeeam.runpot.voice.VoiceAnnouncer
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.hours

/**
 * 인터벌 타이머가 도는 동안 앱을 포그라운드로 유지하는 Service.
 *
 * 화면이 꺼지면 기기가 잠들어 타이머가 멈추고, 앱이 백그라운드에 오래 있으면 시스템이 앱을 종료할 수 있다.
 * 이 Service 가 포그라운드로 돌고, 시간이 흐르는 동안 CPU 를 깨워 두어(WakeLock) 구간 전환과 음성 안내가 제때 나오게 한다.
 *
 * 시간을 재고 기록하는 일은 [IntervalTimer] 가 하고, 이 Service 는 포그라운드 유지, 알림, 음성 안내([IntervalAnnouncer])만 맡는다.
 * [IntervalTimer] 가 준비를 시작할 때 이 Service 를 띄우고, 모두 마치거나 그만두면 Service 가 상태를 보고 스스로 종료한다.
 */
class IntervalTimerService : Service() {

    @Inject
    lateinit var timer: IntervalTimer

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var voiceAnnouncer: VoiceAnnouncer

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null
    private lateinit var notification: IntervalNotification
    private lateinit var intervalAnnouncer: IntervalAnnouncer
    private var wakeLock: PowerManager.WakeLock? = null

    /** 안내 전에 저장된 설정을 읽어 둔다. 읽기 전(null)에는 안내하지 않는다. */
    private var voiceSettings: VoiceSettings? = null

    override fun onCreate() {
        (application as RunpotApplication).appGraph.inject(this)
        super.onCreate()
        notification = IntervalNotification(this)
        intervalAnnouncer = IntervalAnnouncer(this, voiceAnnouncer)
        scope.launch { settingsRepository.voiceSettings.collect { voiceSettings = it } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // startForegroundService 로 시작되면 몇 초 안에 포그라운드로 바꾸지 않으면 앱이 종료되므로 가장 먼저 한다.
        ServiceCompat.startForeground(
            this,
            IntervalNotification.NOTIFICATION_ID,
            notification.build(timer.state.value),
            foregroundServiceType(),
        )

        if (observeJob == null) {
            observeJob = scope.launch {
                timer.state.collect { state ->
                    intervalAnnouncer.onState(state, voiceSettings)
                    when {
                        state == IntervalTimerState.Idle -> stopTimerService()
                        // 모두 마치면 더 셀 시간이 없으므로 Service 를 끝낸다. 완료 화면은 타이머 상태로 남아 있다.
                        state is IntervalTimerState.Active && state.isFinished -> stopTimerService()
                        else -> {
                            notification.update(state)
                            updateWakeLock(keepAwake = !(state is IntervalTimerState.Active && state.isPaused))
                        }
                    }
                }
            }
        }

        // 타이머는 프로세스 안에만 있어서, 시스템이 Service 를 다시 시작해도 이어 갈 타이머가 없다.
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        updateWakeLock(keepAwake = false)
        // 완료 안내처럼 읽고 있는 문장은 끝까지 읽은 뒤 엔진을 정리한다.
        voiceAnnouncer.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopTimerService() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /**
     * 시간이 흐르는 동안(준비, 운동, 휴식)만 CPU 를 깨워 둔다. 일시정지 중에는 셀 시간이 없으므로 놓아 배터리를 아낀다.
     *
     * 놓는 것을 잊어도 배터리가 계속 닳지 않도록 넉넉한 시간 제한을 둔다.
     */
    @SuppressLint("WakelockTimeout")
    private fun updateWakeLock(keepAwake: Boolean) {
        val lock = wakeLock ?: getSystemService<PowerManager>()
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            ?.apply { setReferenceCounted(false) }
            ?.also { wakeLock = it }
            ?: return
        if (keepAwake && !lock.isHeld) {
            lock.acquire(WAKE_LOCK_TIMEOUT.inWholeMilliseconds)
        } else if (!keepAwake && lock.isHeld) {
            lock.release()
        }
    }

    private fun foregroundServiceType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0

    private companion object {
        const val WAKE_LOCK_TAG = "Runpot:IntervalTimer"
        val WAKE_LOCK_TIMEOUT = 3.hours
    }
}
