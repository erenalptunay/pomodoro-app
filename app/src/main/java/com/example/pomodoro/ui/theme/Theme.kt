package com.example.pomodoro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.pomodoro.data.settings.AppSettings
import com.example.pomodoro.data.settings.ThemeMode

// Yazı boyutu ayarının dört adımı
private val FontScales = listOf(0.9f, 1f, 1.12f, 1.25f)

// Seçilen tema rengi yüzeylere vurgu rengi düğmelere uygulanır
fun buildColorScheme(dark: Boolean, tint: Color, accent: Color): ColorScheme {
    val t = (if (dark) DarkTones else LightTones).map { it.with(tint) }
    val bg = t[0]
    val accentSoft = lerp(bg, accent, if (dark) 0.28f else 0.18f)
    val onAccentSoft = lerp(accent, if (dark) Color.White else Color.Black, 0.35f)
    return if (dark) {
        darkColorScheme(
            primary = accent, onPrimary = Color.White,
            primaryContainer = accentSoft, onPrimaryContainer = onAccentSoft,
            secondaryContainer = t[2], onSecondaryContainer = t[4],
            tertiaryContainer = t[2], onTertiaryContainer = t[4],
            background = bg, onBackground = t[4],
            surface = bg, onSurface = t[4], onSurfaceVariant = t[5],
            surfaceContainerLowest = bg, surfaceContainerLow = t[1], surfaceContainer = t[1],
            surfaceContainerHigh = t[2], surfaceContainerHighest = t[3],
            outline = t[6], outlineVariant = t[3],
            error = Color(0xFFFF8A80), onError = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = accent, onPrimary = Color.White,
            primaryContainer = accentSoft, onPrimaryContainer = onAccentSoft,
            secondaryContainer = t[2], onSecondaryContainer = t[4],
            tertiaryContainer = t[2], onTertiaryContainer = t[4],
            background = bg, onBackground = t[4],
            surface = bg, onSurface = t[4], onSurfaceVariant = t[5],
            surfaceContainerLowest = Color.White, surfaceContainerLow = t[1], surfaceContainer = t[1],
            surfaceContainerHigh = t[2], surfaceContainerHighest = t[3],
            outline = t[6], outlineVariant = t[3],
            error = Color(0xFFC62828), onError = Color.White,
        )
    }
}

// Ayarlardaki tema yazı boyutu ve renk seçimlerini bütün uygulamaya uygular
@Composable
fun PomodoroTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit,
) {
    val dark = isDark(settings.themeMode)
    val tint = PaletteColor.at(settings.themeColor).color
    val accent = PaletteColor.at(settings.accentColor).color
    val colors = remember(dark, tint, accent) { buildColorScheme(dark, tint, accent) }
    val density = LocalDensity.current
    val scaled = Density(density.density, density.fontScale * FontScales.getOrElse(settings.fontScale) { 1f })

    CompositionLocalProvider(LocalDensity provides scaled) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}

// Sistem seçiliyse telefonun açık ya da koyu ayarı izlenir
@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
