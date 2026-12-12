package com.example.pomodoro.ui.timer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.data.Task
import com.example.pomodoro.data.settings.AppSettings
import com.example.pomodoro.sound.Sfx
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.TimerState
import com.example.pomodoro.timer.TimerStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Bıçakla kesme ve kapağın düşmesi toplam bu kadar sürer
const val CUT_MILLIS = 1_000L

// Ekrandaki olayları uygulamanın paylaşılan sayacına iletir
class TimerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PomodoroApplication
    private val timer = app.timer

    val state: StateFlow<TimerState> = timer.state

    val activeTask: StateFlow<Task?> = app.repository.data
        .map { it.activeTask }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), app.repository.data.value.activeTask)

    val settings: StateFlow<AppSettings> = app.settings
    private val sounds = app.sounds

    // Kesim sürerken başlat düğmesi duraklat gibi görünür
    private val _starting = MutableStateFlow(false)
    val starting: StateFlow<Boolean> = _starting.asStateFlow()

    // Domates kesildi ama süre henüz akmıyor
    private val _armed = MutableStateFlow(false)
    val armed: StateFlow<Boolean> = _armed.asStateFlow()

    // Her yeni kesimde artar ve ekrandaki animasyonu başlatır
    private val _cutToken = MutableStateFlow(0)
    val cutToken: StateFlow<Int> = _cutToken.asStateFlow()

    private var cutJob: Job? = null

    init {
        // Faz değişince yeni domates bütün olarak gelir
        viewModelScope.launch {
            state.map { it.phase }.distinctUntilChanged().drop(1).collect { clearCut() }
        }
        // Görevler ekranında ▶ basılınca süre başlar
        viewModelScope.launch {
            app.pendingStart.collect { wanted ->
                if (!wanted) return@collect
                app.pendingStart.value = false
                if (state.value.status != TimerStatus.RUNNING && cutJob?.isActive != true) onStartPause()
            }
        }
    }

    // Kesim sürerken basılırsa süre başlamaz, değilse çalışıyorsa duraklatır değilse başlatır
    fun onStartPause() {
        val current = state.value
        when {
            cutJob?.isActive == true -> {
                cutJob?.cancel()
                _starting.value = false
                sounds.play(Sfx.PAUSE)
            }
            current.status == TimerStatus.RUNNING -> {
                timer.pause()
                sounds.play(Sfx.PAUSE)
            }
            !current.inSession && !_armed.value && settings.value.knifeAnimation -> {
                sounds.play(Sfx.START)
                sounds.play(Sfx.CUT, delayMillis = 120)
                startWithCut()
            }
            else -> {
                sounds.play(if (current.inSession) Sfx.RESUME else Sfx.START)
                timer.start()
            }
        }
    }

    // Süre ancak domates kesildikten sonra akmaya başlar
    private fun startWithCut() {
        _armed.value = true
        _starting.value = true
        _cutToken.value += 1
        cutJob = viewModelScope.launch {
            delay(CUT_MILLIS)
            _starting.value = false
            timer.start()
        }
    }

    private fun clearCut() {
        cutJob?.cancel()
        _starting.value = false
        _armed.value = false
    }

    fun onReset() {
        sounds.play(Sfx.RESET)
        clearCut()
        timer.reset()
    }

    fun onSkip() {
        sounds.play(Sfx.SKIP)
        clearCut()
        timer.skip()
    }

    // Sayaç ayarları panelinden gelen değişiklikler kalıcı kaydedilir
    private val store = app.settingsRepository
    fun setFocus(v: Int) = step { store.setFocusMinutes(v) }
    fun setShort(v: Int) = step { store.setShortBreakMinutes(v) }
    fun setLong(v: Int) = step { store.setLongBreakMinutes(v) }
    fun setInterval(v: Int) = step { store.setLongBreakInterval(v) }
    fun setAutoStart(v: Boolean) = save(Sfx.SWITCH) { store.setAutoStartNext(v) }
    fun setStepSounds(v: Boolean) = save(Sfx.SWITCH) { store.setStepSounds(v) }
    fun resetDurations() = save(Sfx.RESET) { store.resetDurations() }

    // Ses açılınca duyulsun diye kayıttan sonra çalar
    fun toggleSound() {
        val turnOn = !settings.value.soundOn
        viewModelScope.launch {
            store.setSoundOn(turnOn)
            if (turnOn) sounds.play(Sfx.SWITCH)
        }
    }

    fun playFocusIn() = sounds.play(Sfx.FOCUS_IN)
    fun playFocusOut() = sounds.play(Sfx.FOCUS_OUT)

    private fun step(block: suspend () -> Unit) = save(Sfx.STEP, block)

    private fun save(sfx: Sfx? = null, block: suspend () -> Unit) {
        sfx?.let(sounds::play)
        viewModelScope.launch { block() }
    }

    fun onSelectPhase(phase: Phase) {
        sounds.play(Sfx.SELECT)
        clearCut()
        timer.selectPhase(phase)
    }
}
