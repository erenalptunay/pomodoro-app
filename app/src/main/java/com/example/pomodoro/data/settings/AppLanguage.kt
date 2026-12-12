package com.example.pomodoro.data.settings

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

// Uygulamanın dili: Türkçe ya da İngilizce
// İlk açılışta telefonun dili Türkçe ise Türkçe, değilse İngilizce seçilir ve kaydedilir
object AppLanguage {
    const val TURKISH = "tr"
    const val ENGLISH = "en"
    private const val PREFS = "language"
    private const val KEY = "code"

    // Ekran açılmadan önce okunması gerektiği için DataStore yerine hemen okunan küçük bir kayıt kullanılır
    fun get(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(KEY, null)?.let { return it }
        val phone = Resources.getSystem().configuration.locales[0]?.language
        val first = if (phone == TURKISH) TURKISH else ENGLISH
        prefs.edit().putString(KEY, first).apply()
        return first
    }

    // Verilen bağlamı seçili dilde metin gösterecek şekilde sarar
    fun wrap(base: Context): Context {
        val locale = Locale.forLanguageTag(get(base))
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    // Dili kaydeder, uygulama genelindeki metinleri günceller ve ekranı yeniden kurar
    @Suppress("DEPRECATION")
    fun set(activity: Activity, code: String) {
        if (get(activity) == code) return
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, code).commit()
        val locale = Locale.forLanguageTag(code)
        Locale.setDefault(locale)
        val app = activity.applicationContext.resources
        val config = Configuration(app.configuration).apply { setLocale(locale) }
        app.updateConfiguration(config, app.displayMetrics)
        activity.recreate()
    }
}
