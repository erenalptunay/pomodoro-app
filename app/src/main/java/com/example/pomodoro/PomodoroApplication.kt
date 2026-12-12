package com.example.pomodoro

import android.app.Application
import com.example.pomodoro.data.PomodoroRepository
import com.example.pomodoro.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

// Bütün ekranların paylaştığı kayıt sınıfları uygulama açılınca bir kez oluşturulur
class PomodoroApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob())

    val settingsRepository by lazy { SettingsRepository(this) }
    val repository by lazy { PomodoroRepository(this, appScope) }
}
