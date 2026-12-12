package com.example.pomodoro

import android.app.Application
import com.example.pomodoro.data.PomodoroRepository
import com.example.pomodoro.data.settings.SettingsRepository
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.PomodoroTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Bütün ekranların paylaştığı kayıt ve sayaç nesneleri uygulama açılınca bir kez oluşturulur
class PomodoroApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settingsRepository by lazy { SettingsRepository(this) }
    val repository by lazy { PomodoroRepository(this, appScope) }

    // Sayaç ekranlar arasında geçerken sıfırlanmasın diye uygulamaya bağlıdır
    val timer by lazy {
        PomodoroTimer(appScope, onFinished = { phase, minutes ->
            if (phase == Phase.FOCUS) repository.recordFocus(minutes)
        })
    }

    override fun onCreate() {
        super.onCreate()
        // Kayıtlı süreler değiştikçe sayaca iletilir
        appScope.launch {
            settingsRepository.settings
                .map { it.toTimerConfig() }
                .distinctUntilChanged()
                .collect(timer::updateConfig)
        }
    }
}
