package com.example.pomodoro.timer

// Faz süreleri ve kaç odakta bir uzun mola verileceği
data class TimerConfig(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakInterval: Int = 4,
    // Deneme için her dakika bir saniyede geçer
    val fastMode: Boolean = false,
    // Bir faz bitince sıradaki faz kendiliğinden başlar
    val autoStartNext: Boolean = false,
) {
    // Verilen fazın süresini milisaniye olarak döner
    fun durationOf(phase: Phase): Long {
        val minutes = when (phase) {
            Phase.FOCUS -> focusMinutes
            Phase.SHORT_BREAK -> shortBreakMinutes
            Phase.LONG_BREAK -> longBreakMinutes
        }
        return minutes * if (fastMode) 1_000L else 60_000L
    }
}
