package com.example.pomodoro

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pomodoro.data.settings.AppSettings
import com.example.pomodoro.ui.PomodoroApp
import com.example.pomodoro.ui.theme.PomodoroTheme
import com.example.pomodoro.ui.theme.isDark

// Tüm ekranları Compose ile çizen tek Activity
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = (application as PomodoroApplication).settingsRepository.settings
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val dark = isDark(settings.themeMode)

            // Durum çubuğu simgeleri seçilen temaya göre açık ya da koyu olur
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            PomodoroTheme(settings) {
                PomodoroApp()
            }
        }
    }
}
