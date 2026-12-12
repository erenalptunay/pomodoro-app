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
import com.example.pomodoro.data.Task
import android.text.format.DateFormat
import java.util.Date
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
    const val ACTION_SKIP = "com.example.pomodoro.SKIP"
    const val ACTION_RESET = "com.example.pomodoro.RESET"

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

    private fun serviceAction(context: Context, action: String, code: Int): PendingIntent = PendingIntent.getService(
        context, code,
        Intent(context, TimerService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    // Faz adının başına konan emoji
    private fun phaseEmoji(phase: Phase) = when (phase) {
        Phase.FOCUS -> "🍅"
        Phase.SHORT_BREAK -> "☕"
        Phase.LONG_BREAK -> "🌿"
    }

    fun phaseName(context: Context, phase: Phase): String = context.getString(
        when (phase) {
            Phase.FOCUS -> R.string.phase_focus
            Phase.SHORT_BREAK -> R.string.phase_short_break
            Phase.LONG_BREAK -> R.string.phase_long_break
        },
    )

    // Kilit ekranında ve bildirim çubuğunda kalan süreyi geri sayarak gösterir
    // Açılınca görev, tur, bugünkü domates sayısı ve bitiş saati de görünür
    fun running(context: Context, state: TimerState, task: Task?, todayCount: Int): android.app.Notification {
        val running = state.status == TimerStatus.RUNNING
        val left = com.example.pomodoro.ui.timer.formatTime(state.remainingMillis)
        val endsAt = DateFormat.getTimeFormat(context).format(Date(System.currentTimeMillis() + state.remainingMillis))
        val status = if (running) context.getString(R.string.notif_ends, endsAt) else context.getString(R.string.notif_paused_left, left)
        val taskLine = task?.let { context.getString(R.string.notif_task, it.title, it.pomodoros, it.estimate) }
            ?: context.getString(R.string.notif_no_task)
        val round = (state.completedFocusCount % state.longBreakInterval) + 1
        val roundLine = context.getString(R.string.notif_round, round, state.longBreakInterval, todayCount)
        val percent = (state.progress * 100).toInt().coerceIn(0, 100)
        val builder = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_timer_fill)
            .setColor(phaseColor(state.phase))
            .setContentTitle("${phaseEmoji(state.phase)} ${phaseName(context, state.phase)}")
            .setContentText(listOfNotNull(status, task?.title).joinToString(" · "))
            .setSubText("%$percent")
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOf(status, taskLine, roundLine).joinToString("\n")))
            .setProgress(1000, (state.progress * 1000).toInt(), false)
            .setContentIntent(openApp(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                if (running) R.drawable.ic_pause_fill else R.drawable.ic_play_fill,
                context.getString(if (running) R.string.timer_pause else R.string.timer_start),
                serviceAction(context, ACTION_TOGGLE, 1),
            )
            .addAction(R.drawable.ic_skip_forward, context.getString(R.string.timer_skip), serviceAction(context, ACTION_SKIP, 2))
            .addAction(R.drawable.ic_arrow_counter_clockwise, context.getString(R.string.timer_reset), serviceAction(context, ACTION_RESET, 3))
        if (running) {
            builder.setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(System.currentTimeMillis() + state.remainingMillis)
                .setShowWhen(true)
        } else {
            builder.setShowWhen(false)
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

    // Bildirimdeki vurgu rengi faz rengidir
    private fun phaseColor(phase: Phase): Int = when (phase) {
        Phase.FOCUS -> 0xFFE5533D.toInt()
        Phase.SHORT_BREAK -> 0xFF3FA66B.toInt()
        Phase.LONG_BREAK -> 0xFFD99A0B.toInt()
    }
}
