package com.example.pomodoro.data.stats

import androidx.annotation.StringRes
import com.example.pomodoro.R
import com.example.pomodoro.data.AppData

// Bir rozetin simgesi, adı, ne gerektiği ve ilerlemesi
data class Badge(
    val icon: String,
    @param:StringRes val name: Int,
    @param:StringRes val description: Int,
    val progress: Int,
    val goal: Int,
) {
    val earned: Boolean get() = progress >= goal
}

// Kayıtlardan rozetleri hesaplar, rozetler kalıcıdır
object Badges {
    fun all(data: AppData, s: Stats): List<Badge> {
        val longest = data.sessions.maxOfOrNull { it.minutes } ?: 0
        fun flag(v: Boolean) = if (v) 1 else 0
        return listOf(
            Badge("🌱", R.string.badge_first, R.string.badge_first_d, s.totalCount, 1),
            Badge("🍅", R.string.badge_10, R.string.badge_10_d, s.totalCount, 10),
            Badge("🧺", R.string.badge_50, R.string.badge_50_d, s.totalCount, 50),
            Badge("🏅", R.string.badge_100, R.string.badge_100_d, s.totalCount, 100),
            Badge("👑", R.string.badge_250, R.string.badge_250_d, s.totalCount, 250),
            Badge("🔥", R.string.badge_streak3, R.string.badge_streak3_d, s.longestStreak, 3),
            Badge("📅", R.string.badge_streak7, R.string.badge_streak7_d, s.longestStreak, 7),
            Badge("🌕", R.string.badge_streak30, R.string.badge_streak30_d, s.longestStreak, 30),
            Badge("🎯", R.string.badge_day4, R.string.badge_day4_d, s.bestDayCount, 4),
            Badge("🏃", R.string.badge_day8, R.string.badge_day8_d, s.bestDayCount, 8),
            Badge("🌅", R.string.badge_early, R.string.badge_early_d, flag(s.earlyBird), 1),
            Badge("🦉", R.string.badge_night, R.string.badge_night_d, flag(s.nightOwl), 1),
            Badge("⏳", R.string.badge_hours, R.string.badge_hours_d, s.totalMinutes / 60, 10),
            Badge("🛋️", R.string.badge_weekend, R.string.badge_weekend_d, flag(s.weekendFocus), 1),
            Badge("✅", R.string.badge_harvest5, R.string.badge_harvest5_d, s.harvested, 5),
            Badge("🚜", R.string.badge_harvest20, R.string.badge_harvest20_d, s.harvested, 20),
            Badge("🏷️", R.string.badge_labels, R.string.badge_labels_d, s.labelsUsed, 3),
            Badge("🧘", R.string.badge_long, R.string.badge_long_d, flag(longest >= 45), 1),
        )
    }
}
