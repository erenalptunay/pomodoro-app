package com.example.pomodoro

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.pomodoro.service.TimerNotifications
import com.example.pomodoro.service.TimerService
import com.example.pomodoro.timer.TimerStatus
import com.example.pomodoro.data.PomodoroRepository
import com.example.pomodoro.data.settings.SettingsRepository
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.PomodoroTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.example.pomodoro.data.settings.AppSettings
import com.example.pomodoro.sound.SoundPlayer
import com.example.pomodoro.sound.Sfx
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Bütün ekranların paylaştığı kayıt ve sayaç nesneleri uygulama açılınca bir kez oluşturulur
class PomodoroApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settingsRepository by lazy { SettingsRepository(this) }
    val repository by lazy { PomodoroRepository(this, appScope) }

    // Ayarların her an okunabilen son hali
    val settings by lazy { settingsRepository.settings.stateIn(appScope, SharingStarted.Eagerly, AppSettings()) }

    val sounds by lazy { SoundPlayer(this, settings) }

    // Görevler ekranından seçilen görevi sayaç ekranında başlatma isteği
    val pendingStart = MutableStateFlow(false)
    fun requestStart() {
        pendingStart.value = true
    }

    // Sayaç ekranlar arasında geçerken sıfırlanmasın diye uygulamaya bağlıdır
    val timer by lazy {
        PomodoroTimer(appScope, onFinished = { phase, minutes ->
            if (phase == Phase.FOCUS) {
                repository.recordFocus(minutes)?.let { harvested ->
                    Toast.makeText(this, getString(R.string.task_auto_harvested, harvested.title), Toast.LENGTH_LONG).show()
                }
            }
            sounds.play(if (phase == Phase.FOCUS) Sfx.FOCUS_DONE else Sfx.BREAK_DONE)
            // Uygulama açık değilse faz bitişi bildirimle haber verilir
            if (visibleActivities == 0) TimerNotifications.notifyFinished(this, phase)
        })
    }

    // Ekranda görünen Activity sayısı, bildirim gerekip gerekmediğini söyler
    private var visibleActivities = 0
    private val visibility = object : ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) { visibleActivities++ }
        override fun onActivityStopped(activity: Activity) { visibleActivities-- }
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(visibility)
        sounds
        TimerNotifications.createChannels(this)
        // Sayaç çalışmaya başlayınca arka plan servisi ve bildirimi açılır
        appScope.launch {
            timer.state.map { it.status == TimerStatus.RUNNING }.distinctUntilChanged().collect { running ->
                if (running) runCatching { TimerService.start(this@PomodoroApplication) }
            }
        }
        // Kayıtlı süreler değiştikçe sayaca iletilir
        appScope.launch {
            settingsRepository.settings
                .map { it.toTimerConfig() }
                .distinctUntilChanged()
                .collect(timer::updateConfig)
        }
    }
}
