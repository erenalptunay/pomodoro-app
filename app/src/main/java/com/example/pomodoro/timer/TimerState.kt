package com.example.pomodoro.timer

// Pomodoro döngüsündeki fazlar
enum class Phase { FOCUS, SHORT_BREAK, LONG_BREAK }

// Sayacın çalışıyor duraklatılmış ya da bekliyor olma durumu
enum class TimerStatus { IDLE, RUNNING, PAUSED }

// Ekranın timer hakkında bilmesi gereken her şey tek nesnede
data class TimerState(
    val phase: Phase,
    val status: TimerStatus,
    val totalMillis: Long,
    val remainingMillis: Long,
    val completedFocusCount: Int,
    val longBreakInterval: Int,
) {
    val remainingFraction: Float
        get() = if (totalMillis > 0) remainingMillis.toFloat() / totalMillis else 0f

    // Biten kısmın oranı, ilerleme halkası ve yüzde için
    val progress: Float get() = 1f - remainingFraction

    // Sayaç başlamış ya da duraklatılmışsa kaybedilecek bir oturum vardır
    val inSession: Boolean
        get() = status != TimerStatus.IDLE || remainingMillis < totalMillis
}
