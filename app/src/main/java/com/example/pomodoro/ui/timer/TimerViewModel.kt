package com.example.pomodoro.ui.timer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.PomodoroTimer
import com.example.pomodoro.timer.TimerState
import com.example.pomodoro.timer.TimerStatus
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Ekrandaki olayları PomodoroTimer'a iletip onun state'ini ekrana açar
class TimerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PomodoroApplication
    private val settingsRepository = app.settingsRepository
    private val repository = app.repository

    // Biten her odak geçmişe yazılır ve aktif göreve domates eklenir
    private val timer = PomodoroTimer(viewModelScope, onFinished = { phase, minutes ->
        if (phase == Phase.FOCUS) repository.recordFocus(minutes)
    })

    val state: StateFlow<TimerState> = timer.state

    init {
        // Kayıtlı süreler değiştikçe sayaca iletilir
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.toTimerConfig() }
                .distinctUntilChanged()
                .collect(timer::updateConfig)
        }
    }

    // Timer çalışıyorsa duraklatır değilse başlatır
    fun onStartPause() {
        if (state.value.status == TimerStatus.RUNNING) timer.pause() else timer.start()
    }

    fun onReset() = timer.reset()

    fun onSkip() = timer.skip()

    fun onSelectPhase(phase: Phase) = timer.selectPhase(phase)
}
