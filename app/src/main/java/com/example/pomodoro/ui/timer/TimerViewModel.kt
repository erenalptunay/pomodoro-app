package com.example.pomodoro.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.PomodoroTimer
import com.example.pomodoro.timer.TimerState
import com.example.pomodoro.timer.TimerStatus
import kotlinx.coroutines.flow.StateFlow

// Ekrandaki olayları PomodoroTimer'a iletip onun state'ini ekrana açar
class TimerViewModel : ViewModel() {
    private val timer = PomodoroTimer(viewModelScope)

    val state: StateFlow<TimerState> = timer.state

    // Timer çalışıyorsa duraklatır değilse başlatır
    fun onStartPause() {
        if (state.value.status == TimerStatus.RUNNING) timer.pause() else timer.start()
    }

    fun onReset() = timer.reset()

    fun onSkip() = timer.skip()

    fun onSelectPhase(phase: Phase) = timer.selectPhase(phase)
}
