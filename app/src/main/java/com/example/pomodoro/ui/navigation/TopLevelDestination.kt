package com.example.pomodoro.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.pomodoro.R
import kotlinx.serialization.Serializable

// Her ekranın rotası string yerine bir Kotlin nesnesidir
@Serializable
object TimerRoute

@Serializable
object TasksRoute

@Serializable
object StatsRoute

@Serializable
object SettingsRoute

// Alt menüdeki her sekmenin rota ad ve ikon bilgisi
enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val selectedIcon: Int,
) {
    TIMER(TimerRoute, R.string.nav_timer, R.drawable.ic_timer, R.drawable.ic_timer_fill),
    TASKS(TasksRoute, R.string.nav_tasks, R.drawable.ic_list_checks, R.drawable.ic_list_checks_fill),
    STATS(StatsRoute, R.string.nav_stats, R.drawable.ic_chart_bar, R.drawable.ic_chart_bar_fill),
    SETTINGS(SettingsRoute, R.string.nav_settings, R.drawable.ic_gear_six, R.drawable.ic_gear_six_fill),
}
