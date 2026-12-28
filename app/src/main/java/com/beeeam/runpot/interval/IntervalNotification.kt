package com.beeeam.runpot.interval

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.beeeam.domain.model.IntervalTimerState
import com.beeeam.domain.model.Phase
import com.beeeam.runpot.R
import kotlin.time.Duration

/**
 * 인터벌 타이머가 도는 동안 띄우는 알림. "2/5세트 · 운동" 과 구간의 남은 시간을 보여 준다.
 *
 * 남은 시간은 알림의 크로노미터가 거꾸로 세므로, 알림은 구간이나 일시정지 여부가 바뀔 때만 다시 그린다.
 */
internal class IntervalNotification(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)
    private var lastContent: Content? = null

    init {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(context.getString(R.string.interval_channel_name))
                .setDescription(context.getString(R.string.interval_channel_description))
                .build(),
        )
    }

    /** 포그라운드 Service 를 시작할 때 쓸 알림. */
    fun build(state: IntervalTimerState): Notification {
        val content = Content.of(state)
        lastContent = content
        return buildNotification(content)
    }

    @SuppressLint("MissingPermission") // canPostNotifications() 로 확인한다.
    fun update(state: IntervalTimerState) {
        val content = Content.of(state)
        if (content == lastContent) return
        lastContent = content
        if (canPostNotifications()) manager.notify(NOTIFICATION_ID, buildNotification(content))
    }

    private fun buildNotification(content: Content): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_interval)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())
            .setContentTitle(context.getString(content.titleRes))
        content.phaseRes?.let { builder.setContentText(context.getString(R.string.interval_progress, content.set, content.totalSets, context.getString(it))) }
        return if (content.isCounting) {
            // 크로노미터가 구간이 끝나는 시각까지 거꾸로 세게 하면 알림을 다시 그리지 않아도 남은 시간이 줄어든다.
            builder
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(System.currentTimeMillis() + content.remainingInPhase.inWholeMilliseconds)
                .setShowWhen(true)
                .build()
        } else {
            builder.setShowWhen(false).build()
        }
    }

    private fun openAppIntent(): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * 알림에 보여 줄 내용. 같으면 다시 그리지 않도록 비교에 쓴다.
     *
     * 남은 시간은 크로노미터가 세므로 비교에서 빼고, 크로노미터의 기준점을 정할 때만 쓴다.
     */
    private data class Content(
        val titleRes: Int,
        val phaseRes: Int?,
        val set: Int,
        val totalSets: Int,
        val isCounting: Boolean,
    ) {
        var remainingInPhase: Duration = Duration.ZERO
            private set

        companion object {
            fun of(state: IntervalTimerState): Content = when (state) {
                is IntervalTimerState.Preparing -> Content(
                    titleRes = R.string.interval_title_preparing,
                    phaseRes = null,
                    set = 0,
                    totalSets = state.config.sets,
                    isCounting = true,
                ).apply { remainingInPhase = state.remaining }
                is IntervalTimerState.Active -> {
                    val progress = state.progress
                    Content(
                        titleRes = when {
                            state.isFinished -> R.string.interval_title_finished
                            state.isPaused -> R.string.interval_title_paused
                            else -> R.string.interval_title_running
                        },
                        phaseRes = when (progress.phase) {
                            Phase.WORK -> R.string.interval_phase_work
                            Phase.REST -> R.string.interval_phase_rest
                            Phase.FINISHED -> null
                        },
                        set = progress.currentSet,
                        totalSets = state.config.sets,
                        isCounting = !state.isPaused && !state.isFinished,
                    ).apply { remainingInPhase = progress.remainingInPhase }
                }
                IntervalTimerState.Idle -> Content(R.string.interval_title_running, null, 0, 0, isCounting = false)
            }
        }
    }

    companion object {
        /** 러닝 기록 알림([com.beeeam.runpot.tracking.TrackingNotification])과 겹치지 않는 번호. */
        const val NOTIFICATION_ID = 2
        private const val CHANNEL_ID = "interval_timer"
    }
}
