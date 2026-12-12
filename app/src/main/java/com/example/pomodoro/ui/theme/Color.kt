package com.example.pomodoro.ui.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.pomodoro.R

// Tema ve vurgu için aynı sekiz renklik palet kullanılır
enum class PaletteColor(val color: Color, @param:StringRes val label: Int) {
    TOMATO(Color(0xFFE5533D), R.string.color_tomato),
    ROSE(Color(0xFFD6457A), R.string.color_rose),
    LAVENDER(Color(0xFF8B6FD6), R.string.color_lavender),
    OCEAN(Color(0xFF4A7FD6), R.string.color_ocean),
    TURQUOISE(Color(0xFF1FA2A6), R.string.color_turquoise),
    FOREST(Color(0xFF3FA66B), R.string.color_forest),
    MUSTARD(Color(0xFFD99A0B), R.string.color_mustard),
    GRAPHITE(Color(0xFF6B7280), R.string.color_graphite);

    companion object {
        fun at(index: Int): PaletteColor = entries.getOrElse(index) { TOMATO }
    }
}

// Etiketlere verilebilen on iki renk
val LabelColors = listOf(
    Color(0xFFE5533D), Color(0xFFF08A3C), Color(0xFFD99A0B), Color(0xFF8DB33A),
    Color(0xFF3FA66B), Color(0xFF1FA2A6), Color(0xFF4A7FD6), Color(0xFF5B5FD6),
    Color(0xFF8B6FD6), Color(0xFFD6457A), Color(0xFF9C6B4E), Color(0xFF6B7280),
)

fun labelColor(index: Int): Color = LabelColors[index.mod(LabelColors.size)]

// Timer fazlarının iki temada da okunan renkleri
val FocusColor = Color(0xFFE5533D)
val ShortBreakColor = Color(0xFF3FA66B)
val LongBreakColor = Color(0xFFE6A817)

// Nötr taban renkler tema rengiyle verilen oranda karıştırılır
internal data class ToneRecipe(val base: Color, val tint: Float)

internal val LightTones = listOf(
    ToneRecipe(Color(0xFFFFFFFF), 0.17f), // arka plan
    ToneRecipe(Color(0xFFFFFFFF), 0.06f), // kart
    ToneRecipe(Color(0xFFFFFFFF), 0.26f), // ikinci yüzey
    ToneRecipe(Color(0xFFFFFFFF), 0.34f), // çizgi
    ToneRecipe(Color(0xFF1B1B1B), 0.12f), // yazı
    ToneRecipe(Color(0xFF4A4A4A), 0.25f), // ikinci yazı
    ToneRecipe(Color(0xFF777777), 0.25f), // soluk yazı
)

internal val DarkTones = listOf(
    ToneRecipe(Color(0xFF101010), 0.10f),
    ToneRecipe(Color(0xFF1A1A1A), 0.13f),
    ToneRecipe(Color(0xFF242424), 0.15f),
    ToneRecipe(Color(0xFF2C2C2C), 0.16f),
    ToneRecipe(Color(0xFFF2F2F2), 0.06f),
    ToneRecipe(Color(0xFFCFCFCF), 0.10f),
    ToneRecipe(Color(0xFF8F8F8F), 0.12f),
)

internal fun ToneRecipe.with(tint: Color): Color = lerp(base, tint, this.tint)
