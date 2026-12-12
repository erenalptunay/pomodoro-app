package com.example.pomodoro

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pomodoro.data.settings.AppLanguage
import com.example.pomodoro.data.settings.AppSettings
import com.example.pomodoro.ui.PomodoroApp
import com.example.pomodoro.ui.theme.PomodoroTheme
import com.example.pomodoro.ui.theme.isDark

// Tüm ekranları Compose ile çizen tek Activity
class MainActivity : ComponentActivity() {
    // Ekran seçili dilde açılır
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Ses tuşları uygulamadaki sesleri ayarlar
        volumeControlStream = AudioManager.STREAM_MUSIC
        askNotificationPermission()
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

    // Android 13 ve sonrasında sayaç bildirimi için bir kez izin istenir
    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
