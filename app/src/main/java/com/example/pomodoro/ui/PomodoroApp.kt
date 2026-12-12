package com.example.pomodoro.ui

import androidx.compose.ui.platform.LocalContext
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.sound.Sfx
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.pomodoro.ui.navigation.FloatingNavBar
import com.example.pomodoro.ui.navigation.SettingsRoute
import com.example.pomodoro.ui.navigation.StatsRoute
import com.example.pomodoro.ui.navigation.TasksRoute
import com.example.pomodoro.ui.navigation.TimerRoute
import com.example.pomodoro.ui.navigation.TopLevelDestination
import com.example.pomodoro.ui.settings.SettingsScreen
import com.example.pomodoro.ui.stats.StatsScreen
import com.example.pomodoro.ui.tasks.TasksScreen
import com.example.pomodoro.ui.timer.TimerScreen

// Alt menü ve ekran geçişlerini içeren ana iskelet
@Composable
fun PomodoroApp() {
    val navController = rememberNavController()
    val sounds = (LocalContext.current.applicationContext as PomodoroApplication).sounds
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val selected = if (currentDestination == null) {
        TopLevelDestination.TIMER
    } else {
        TopLevelDestination.entries.firstOrNull { destination ->
            currentDestination.hierarchy.any { it.hasRoute(destination.route::class) }
        }
    }

    Scaffold(
        bottomBar = {
            // tappableElement sabit kaldığı için menü gesture çubuğuyla zıplamaz
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.tappableElement)
                    .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                FloatingNavBar(
                    selected = selected,
                    onSelect = {
                        if (it != selected) sounds.play(Sfx.NAV)
                        navController.navigateToTopLevel(it)
                    },
                )
            }
        },
    ) { innerPadding ->
        // Rotaları ekranlarla eşleyen navigasyon grafiği
        NavHost(
            navController = navController,
            startDestination = TimerRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<TimerRoute> {
                TimerScreen(onOpenTasks = { navController.navigateToTopLevel(TopLevelDestination.TASKS) })
            }
            composable<TasksRoute> {
                TasksScreen(onGoToTimer = { navController.navigateToTopLevel(TopLevelDestination.TIMER) })
            }
            composable<StatsRoute> { StatsScreen() }
            composable<SettingsRoute> { SettingsScreen() }
        }
    }
}

// Back stack şişmeden ve sekme state'i korunarak sekme değiştirir
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
