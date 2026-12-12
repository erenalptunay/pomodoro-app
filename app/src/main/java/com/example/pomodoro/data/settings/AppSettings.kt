package com.example.pomodoro.data.settings

import com.example.pomodoro.timer.TimerConfig

// Uygulama teması sistemden mi gelir yoksa elle mi seçilir
enum class ThemeMode { SYSTEM, LIGHT, DARK }

// Kullanıcının değiştirebildiği tüm ayarlar tek nesnede
data class AppSettings(
    val focusMinutes: Int = DEFAULT_FOCUS,
    val shortBreakMinutes: Int = DEFAULT_SHORT,
    val longBreakMinutes: Int = DEFAULT_LONG,
    val longBreakInterval: Int = DEFAULT_INTERVAL,
    val autoStartNext: Boolean = false,
    val soundOn: Boolean = true,
    val volume: Int = 50,
    val buttonSounds: Boolean = true,
    val stepSounds: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeColor: Int = 0,
    val accentColor: Int = 0,
    val fontScale: Int = 1,
    val bigTimer: Boolean = true,
    val knifeAnimation: Boolean = true,
    val fastMode: Boolean = false,
    val notifications: Boolean = true,
) {
    // Sayacın kullandığı süre ayarlarını üretir
    fun toTimerConfig() = TimerConfig(
        focusMinutes = focusMinutes,
        shortBreakMinutes = shortBreakMinutes,
        longBreakMinutes = longBreakMinutes,
        longBreakInterval = longBreakInterval,
        fastMode = fastMode,
        autoStartNext = autoStartNext,
    )

    companion object {
        const val DEFAULT_FOCUS = 25
        const val DEFAULT_SHORT = 5
        const val DEFAULT_LONG = 15
        const val DEFAULT_INTERVAL = 4

        // Süre ayarlarının izin verilen en küçük ve en büyük değerleri
        val FOCUS_RANGE = 1..90
        val SHORT_RANGE = 1..30
        val LONG_RANGE = 1..60
        val INTERVAL_RANGE = 2..8
        val VOLUME_RANGE = 0..100
        val FONT_SCALE_RANGE = 0..3
    }
}
