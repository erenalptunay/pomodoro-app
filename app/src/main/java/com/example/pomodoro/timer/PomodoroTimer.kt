package com.example.pomodoro.timer

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Geri sayımı ve faz döngüsünü yöneten tek doğru kaynak
class PomodoroTimer(
    private val scope: CoroutineScope,
    private var config: TimerConfig = TimerConfig(),
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val onFinished: (phase: Phase, minutes: Int) -> Unit = { _, _ -> },
) {
    private val _state = MutableStateFlow(idleState(Phase.FOCUS, completedFocusCount = 0))
    val state: StateFlow<TimerState> = _state.asStateFlow()

    private var endTime = 0L
    private var tickJob: Job? = null

    // Bitiş zamanını kaydedip geri sayımı başlatır
    fun start() {
        val current = _state.value
        if (current.status == TimerStatus.RUNNING) return
        endTime = clock() + current.remainingMillis
        _state.value = current.copy(status = TimerStatus.RUNNING)
        tickJob = scope.launch { tick() }
    }

    // Kalan süreyi saklayıp geri sayımı durdurur
    fun pause() {
        if (_state.value.status != TimerStatus.RUNNING) return
        tickJob?.cancel()
        val remaining = (endTime - clock()).coerceAtLeast(0)
        _state.update { it.copy(status = TimerStatus.PAUSED, remainingMillis = remaining) }
    }

    // Mevcut fazı baştan ve beklemede başlatır
    fun reset() {
        tickJob?.cancel()
        _state.update { idleState(it.phase, it.completedFocusCount) }
    }

    // Fazı bitirmeden sıradakine geçer ve atlanan odak sayılmaz
    fun skip() {
        tickJob?.cancel()
        moveToNextPhase(focusCompleted = false)
    }

    // Yeni süreler sadece sayaç hiç başlamamışken hemen uygulanır
    // Süren ya da duraklatılmış oturum değişmez, yeni süre sıfırlayınca ya da faz bitince gelir
    fun updateConfig(newConfig: TimerConfig) {
        if (newConfig == config) return
        config = newConfig
        _state.update { current ->
            val untouched = current.status == TimerStatus.IDLE && current.remainingMillis == current.totalMillis
            if (untouched) idleState(current.phase, current.completedFocusCount)
            else current.copy(longBreakInterval = newConfig.longBreakInterval)
        }
    }

    // Kullanıcının seçtiği faza geçer
    fun selectPhase(phase: Phase) {
        tickJob?.cancel()
        _state.update {
            val count = if (it.completedFocusCount >= config.longBreakInterval) 0 else it.completedFocusCount
            idleState(phase, count)
        }
    }

    // Kalan süre her turda bitiş zamanından yeniden hesaplanır böylece sayaç kaymaz
    private suspend fun tick() {
        while (true) {
            val remaining = endTime - clock()
            if (remaining <= 0) {
                val finished = _state.value
                moveToNextPhase(focusCompleted = true)
                onFinished(finished.phase, (finished.totalMillis / if (config.fastMode) 1_000L else 60_000L).toInt())
                if (config.autoStartNext) start()
                return
            }
            _state.update { it.copy(remainingMillis = remaining) }
            delay(TICK_MILLIS)
        }
    }

    // Biten faza göre sıradaki fazı ve tamamlanan odak sayısını belirler
    private fun moveToNextPhase(focusCompleted: Boolean) {
        _state.update { current ->
            when (current.phase) {
                Phase.FOCUS -> {
                    val count = current.completedFocusCount + if (focusCompleted) 1 else 0
                    val next = if (count >= config.longBreakInterval) Phase.LONG_BREAK else Phase.SHORT_BREAK
                    idleState(next, count)
                }
                Phase.SHORT_BREAK -> idleState(Phase.FOCUS, current.completedFocusCount)
                Phase.LONG_BREAK -> idleState(Phase.FOCUS, 0)
            }
        }
    }

    // Verilen faz için süresi dolu ve beklemede bir state üretir
    private fun idleState(phase: Phase, completedFocusCount: Int): TimerState {
        val total = config.durationOf(phase)
        return TimerState(
            phase = phase,
            status = TimerStatus.IDLE,
            totalMillis = total,
            remainingMillis = total,
            completedFocusCount = completedFocusCount,
            longBreakInterval = config.longBreakInterval,
        )
    }

    private companion object {
        const val TICK_MILLIS = 200L
    }
}
