package com.example.pomodoro.service

import android.app.Service
import android.content.Context
import com.example.pomodoro.data.settings.AppLanguage
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.data.AppData
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import com.example.pomodoro.timer.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Uygulama arka plandayken ya da ekran kilitliyken sayacın durmamasını sağlar
class TimerService : Service() {
    // Bildirim metinleri seçili dilde yazılır
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watchJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as PomodoroApplication
        when (intent?.action) {
            TimerNotifications.ACTION_TOGGLE ->
                if (app.timer.state.value.status == TimerStatus.RUNNING) app.timer.pause() else app.timer.start()
            TimerNotifications.ACTION_SKIP -> app.timer.skip()
            TimerNotifications.ACTION_RESET -> app.timer.reset()
        }
        val data = app.repository.data.value
        val first = TimerNotifications.running(this, app.timer.state.value, data.activeTask, todayCount(data))
        ServiceCompat.startForeground(
            this, TimerNotifications.ID_RUNNING, first,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        if (watchJob == null) watchJob = scope.launch { watch(app) }
        // Bildirimler ayarlardan kapatılınca servis de kapanır
        scope.launch { app.settings.first { !it.notifications }; stop() }
        return START_NOT_STICKY
    }

    // Durum değiştikçe bildirim güncellenir, oturum bitince servis kapanır
    private suspend fun watch(app: PomodoroApplication) {
        // İlerleme çubuğu için çalışırken bildirim yüzde değiştikçe de yenilenir
        combine(app.timer.state, app.repository.data) { state, data -> Triple(state, data.activeTask, todayCount(data)) }
            .distinctUntilChanged { a, b ->
                a.first.status == b.first.status && a.first.phase == b.first.phase &&
                    a.second == b.second && a.third == b.third &&
                    (a.first.progress * 100).toInt() == (b.first.progress * 100).toInt() &&
                    (a.first.status == TimerStatus.RUNNING || a.first.remainingMillis == b.first.remainingMillis)
            }
            .collect { (state, task, today) ->
                if (!state.inSession || !app.settings.value.notifications) {
                    stop()
                    return@collect
                }
                if (TimerNotifications.canPost(this)) {
                    NotificationManagerCompat.from(this)
                        .notify(TimerNotifications.ID_RUNNING, TimerNotifications.running(this, state, task, today))
                }
            }
    }

    // Bugün biten odak sayısı
    private fun todayCount(data: AppData): Int {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        return data.sessions.count { Instant.ofEpochMilli(it.endedAt).atZone(zone).toLocalDate() == today }
    }

    private fun stop() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
        }
    }
}
