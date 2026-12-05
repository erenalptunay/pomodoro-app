package com.example.pomodoro.timer

// Faz süreleri ve kaç odakta bir uzun mola verileceği
data class TimerConfig(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakInterval: Int = 4,
) {
    // Verilen fazın süresini milisaniye olarak döner
    fun durationOf(phase: Phase): Long {
        val minutes = when (phase) {
            Phase.FOCUS -> focusMinutes
            Phase.SHORT_BREAK -> shortBreakMinutes
            Phase.LONG_BREAK -> longBreakMinutes
        }
        return minutes * 60_000L
    }
}
