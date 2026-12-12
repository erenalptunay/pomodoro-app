package com.example.pomodoro.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pomodoro.MainActivity
import com.example.pomodoro.R
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.TimerState
import com.example.pomodoro.timer.TimerStatus

// Sayaç bildirimlerinin kanalları ve içerikleri
object TimerNotifications {
    const val CHANNEL_RUNNING = "timer_running"
    const val CHANNEL_FINISHED = "timer_finished"
    const val ID_RUNNING = 1
    const val ID_FINISHED = 2

    const val ACTION_TOGGLE = "com.example.pomodoro.TOGGLE"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_RUNNING, context.getString(R.string.channel_running), NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_FINISHED, context.getString(R.string.channel_finished), NotificationManager.IMPORTANCE_HIGH),
        )
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun toggle(context: Context): PendingIntent = PendingIntent.getService(
        context, 1,
        Intent(context, TimerService::class.java).setAction(ACTION_TOGGLE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun phaseName(context: Context, phase: Phase): String = context.getString(
        when (phase) {
            Phase.FOCUS -> R.string.phase_focus
            Phase.SHORT_BREAK -> R.string.phase_short_break
            Phase.LONG_BREAK -> R.string.phase_long_break
        },
    )

    // Kilit ekranında ve bildirim çubuğunda kalan süreyi geri sayarak gösterir
    fun running(context: Context, state: TimerState, taskTitle: String?): android.app.Notification {
        val running = state.status == TimerStatus.RUNNING
        val builder = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_timer_fill)
            .setContentTitle(phaseName(context, state.phase))
            .setContentText(taskTitle ?: context.getString(if (running) R.string.notif_running else R.string.notif_paused))
            .setContentIntent(openApp(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                if (running) R.drawable.ic_pause_fill else R.drawable.ic_play_fill,
                context.getString(if (running) R.string.timer_pause else R.string.timer_start),
                toggle(context),
            )
        if (running) {
            builder.setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(System.currentTimeMillis() + state.remainingMillis)
                .setShowWhen(true)
        } else {
            builder.setShowWhen(false)
                .setSubText(com.example.pomodoro.ui.timer.formatTime(state.remainingMillis))
        }
        return builder.build()
    }

    // Faz bitince sesli ve titreşimli kısa bildirim
    fun notifyFinished(context: Context, finished: Phase) {
        if (!canPost(context)) return
        val title = context.getString(if (finished == Phase.FOCUS) R.string.notif_focus_done else R.string.notif_break_done)
        val text = context.getString(if (finished == Phase.FOCUS) R.string.notif_focus_done_text else R.string.notif_break_done_text)
        val notification = NotificationCompat.Builder(context, CHANNEL_FINISHED)
            .setSmallIcon(R.drawable.ic_timer_fill)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        NotificationManagerCompat.from(context).notify(ID_FINISHED, notification)
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}
