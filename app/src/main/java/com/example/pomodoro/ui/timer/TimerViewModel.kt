package com.example.pomodoro.ui.timer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.data.Task
import com.example.pomodoro.data.settings.AppSettings
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.TimerState
import com.example.pomodoro.timer.TimerStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Ekrandaki olayları uygulamanın paylaşılan sayacına iletir
class TimerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PomodoroApplication
    private val timer = app.timer

    val state: StateFlow<TimerState> = timer.state

    val activeTask: StateFlow<Task?> = app.repository.data
        .map { it.activeTask }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), app.repository.data.value.activeTask)

    val settings: StateFlow<AppSettings> = app.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    // Timer çalışıyorsa duraklatır değilse başlatır
    fun onStartPause() {
        if (state.value.status == TimerStatus.RUNNING) timer.pause() else timer.start()
    }

    fun onReset() = timer.reset()

    fun onSkip() = timer.skip()

    fun onSelectPhase(phase: Phase) = timer.selectPhase(phase)
}
