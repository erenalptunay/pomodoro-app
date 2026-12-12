package com.example.pomodoro.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

// Ayarları telefonda saklar böylece uygulama kapanınca kaybolmaz
class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore

    // Okuma hatasında varsayılan ayarlarla devam edilir
    val settings: Flow<AppSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    suspend fun setFocusMinutes(value: Int) = setInt(Keys.FOCUS, value.coerceIn(AppSettings.FOCUS_RANGE))

    suspend fun setShortBreakMinutes(value: Int) = setInt(Keys.SHORT, value.coerceIn(AppSettings.SHORT_RANGE))

    suspend fun setLongBreakMinutes(value: Int) = setInt(Keys.LONG, value.coerceIn(AppSettings.LONG_RANGE))

    suspend fun setLongBreakInterval(value: Int) = setInt(Keys.INTERVAL, value.coerceIn(AppSettings.INTERVAL_RANGE))

    suspend fun setAutoStartNext(value: Boolean) = setBoolean(Keys.AUTO_START, value)

    suspend fun setSoundOn(value: Boolean) = setBoolean(Keys.SOUND_ON, value)

    suspend fun setVolume(value: Int) = setInt(Keys.VOLUME, value.coerceIn(AppSettings.VOLUME_RANGE))

    suspend fun setButtonSounds(value: Boolean) = setBoolean(Keys.BUTTON_SOUNDS, value)

    suspend fun setStepSounds(value: Boolean) = setBoolean(Keys.STEP_SOUNDS, value)

    suspend fun setThemeMode(value: ThemeMode) = store.edit { it[Keys.THEME_MODE] = value.name }

    suspend fun setThemeColor(value: Int) = setInt(Keys.THEME_COLOR, value)

    suspend fun setAccentColor(value: Int) = setInt(Keys.ACCENT_COLOR, value)

    suspend fun setFontScale(value: Int) = setInt(Keys.FONT_SCALE, value.coerceIn(AppSettings.FONT_SCALE_RANGE))

    suspend fun setBigTimer(value: Boolean) = setBoolean(Keys.BIG_TIMER, value)

    suspend fun setKnifeAnimation(value: Boolean) = setBoolean(Keys.KNIFE_ANIMATION, value)

    suspend fun setFastMode(value: Boolean) = setBoolean(Keys.FAST_MODE, value)

    suspend fun setNotifications(value: Boolean) = setBoolean(Keys.NOTIFICATIONS, value)

    // Süreleri 25 / 5 / 15 ve 4 tura döndürür
    suspend fun resetDurations() = store.edit {
        it.remove(Keys.FOCUS)
        it.remove(Keys.SHORT)
        it.remove(Keys.LONG)
        it.remove(Keys.INTERVAL)
    }

    // Tüm ayarları siler ve uygulamayı ilk açıldığı hale döndürür
    suspend fun clearAll() = store.edit(MutablePreferences::clear)

    private suspend fun setInt(key: Preferences.Key<Int>, value: Int) = store.edit { it[key] = value }

    private suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean) = store.edit { it[key] = value }

    // Kayıtta olmayan her ayar için varsayılan değer kullanılır
    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            focusMinutes = this[Keys.FOCUS] ?: defaults.focusMinutes,
            shortBreakMinutes = this[Keys.SHORT] ?: defaults.shortBreakMinutes,
            longBreakMinutes = this[Keys.LONG] ?: defaults.longBreakMinutes,
            longBreakInterval = this[Keys.INTERVAL] ?: defaults.longBreakInterval,
            autoStartNext = this[Keys.AUTO_START] ?: defaults.autoStartNext,
            soundOn = this[Keys.SOUND_ON] ?: defaults.soundOn,
            volume = this[Keys.VOLUME] ?: defaults.volume,
            buttonSounds = this[Keys.BUTTON_SOUNDS] ?: defaults.buttonSounds,
            stepSounds = this[Keys.STEP_SOUNDS] ?: defaults.stepSounds,
            themeMode = this[Keys.THEME_MODE]
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: defaults.themeMode,
            themeColor = this[Keys.THEME_COLOR] ?: defaults.themeColor,
            accentColor = this[Keys.ACCENT_COLOR] ?: defaults.accentColor,
            fontScale = this[Keys.FONT_SCALE] ?: defaults.fontScale,
            bigTimer = this[Keys.BIG_TIMER] ?: defaults.bigTimer,
            knifeAnimation = this[Keys.KNIFE_ANIMATION] ?: defaults.knifeAnimation,
            fastMode = this[Keys.FAST_MODE] ?: defaults.fastMode,
            notifications = this[Keys.NOTIFICATIONS] ?: defaults.notifications,
        )
    }

    private object Keys {
        val FOCUS = intPreferencesKey("focus_minutes")
        val SHORT = intPreferencesKey("short_break_minutes")
        val LONG = intPreferencesKey("long_break_minutes")
        val INTERVAL = intPreferencesKey("long_break_interval")
        val AUTO_START = booleanPreferencesKey("auto_start_next")
        val SOUND_ON = booleanPreferencesKey("sound_on")
        val VOLUME = intPreferencesKey("volume")
        val BUTTON_SOUNDS = booleanPreferencesKey("button_sounds")
        val STEP_SOUNDS = booleanPreferencesKey("step_sounds")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_COLOR = intPreferencesKey("theme_color")
        val ACCENT_COLOR = intPreferencesKey("accent_color")
        val FONT_SCALE = intPreferencesKey("font_scale")
        val BIG_TIMER = booleanPreferencesKey("big_timer")
        val KNIFE_ANIMATION = booleanPreferencesKey("knife_animation")
        val FAST_MODE = booleanPreferencesKey("fast_mode")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
    }
}
