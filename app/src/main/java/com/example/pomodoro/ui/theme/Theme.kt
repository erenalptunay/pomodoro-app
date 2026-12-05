package com.example.pomodoro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Tomato,
    onPrimary = Color.White,
    primaryContainer = TomatoContainer,
    onPrimaryContainer = OnTomatoContainer,
    background = WarmSurface,
    onBackground = WarmOnSurface,
    surface = WarmSurface,
    onSurface = WarmOnSurface,
    onSurfaceVariant = WarmOnSurfaceVariant,
    surfaceContainer = WarmSurfaceContainer,
)

private val DarkColors = darkColorScheme(
    primary = TomatoLight,
    onPrimary = OnTomatoDark,
    primaryContainer = TomatoContainerDark,
    onPrimaryContainer = TomatoContainer,
    background = WarmSurfaceDark,
    onBackground = WarmOnSurfaceDark,
    surface = WarmSurfaceDark,
    onSurface = WarmOnSurfaceDark,
    onSurfaceVariant = WarmOnSurfaceVariantDark,
    surfaceContainer = WarmSurfaceContainerDark,
)

// Telefon koyu moddaysa koyu renkleri kullanan uygulama teması
@Composable
fun PomodoroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
