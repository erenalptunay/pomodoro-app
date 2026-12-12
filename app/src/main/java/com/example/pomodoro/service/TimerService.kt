package com.example.pomodoro.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.timer.TimerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// Uygulama arka plandayken ya da ekran kilitliyken sayacın durmamasını sağlar
class TimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watchJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as PomodoroApplication
        if (intent?.action == TimerNotifications.ACTION_TOGGLE) {
            if (app.timer.state.value.status == TimerStatus.RUNNING) app.timer.pause() else app.timer.start()
        }
        val first = TimerNotifications.running(this, app.timer.state.value, app.repository.data.value.activeTask?.title)
        ServiceCompat.startForeground(
            this, TimerNotifications.ID_RUNNING, first,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        if (watchJob == null) watchJob = scope.launch { watch(app) }
        return START_NOT_STICKY
    }

    // Durum değiştikçe bildirim güncellenir, oturum bitince servis kapanır
    private suspend fun watch(app: PomodoroApplication) {
        combine(app.timer.state, app.repository.data) { state, data -> state to data.activeTask?.title }
            .distinctUntilChanged { a, b ->
                a.first.status == b.first.status && a.first.phase == b.first.phase &&
                    a.second == b.second && (a.first.status == TimerStatus.RUNNING || a.first.remainingMillis == b.first.remainingMillis)
            }
            .collect { (state, title) ->
                if (!state.inSession) {
                    stop()
                    return@collect
                }
                if (TimerNotifications.canPost(this)) {
                    NotificationManagerCompat.from(this)
                        .notify(TimerNotifications.ID_RUNNING, TimerNotifications.running(this, state, title))
                }
            }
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
