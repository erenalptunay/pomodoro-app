package com.example.pomodoro.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.pomodoro.R
import com.example.pomodoro.data.settings.AppSettings
import kotlinx.coroutines.flow.StateFlow

// Her işlevin kendi yumuşak sesi, aynı işi yapan düğmeler aynı sesi çalar
enum class Sfx(val res: Int, val isButton: Boolean = true) {
    START(R.raw.sfx_start, isButton = false),
    FOCUS_DONE(R.raw.sfx_focus_done, isButton = false),
    BREAK_DONE(R.raw.sfx_break_done, isButton = false),
    RESUME(R.raw.sfx_resume),
    PAUSE(R.raw.sfx_pause),
    CUT(R.raw.sfx_cut),
    RESET(R.raw.sfx_reset),
    SKIP(R.raw.sfx_skip),
    SELECT(R.raw.sfx_select),
    NAV(R.raw.sfx_nav),
    SWITCH(R.raw.sfx_switch),
    STEP(R.raw.sfx_step),
    TAP(R.raw.sfx_tap),
    ADD(R.raw.sfx_add),
    TASK_DONE(R.raw.sfx_task_done),
    DELETE(R.raw.sfx_delete),
    SEED(R.raw.sfx_seed),
    FOCUS_IN(R.raw.sfx_focus_in),
    FOCUS_OUT(R.raw.sfx_focus_out),
}

// Sesleri bir kez yükleyip ayarlara göre çalar
class SoundPlayer(context: Context, private val settings: StateFlow<AppSettings>) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val ids: Map<Sfx, Int> = Sfx.entries.associateWith { pool.load(context, it.res, 1) }

    // Ses kapalıysa hiçbir şey çalmaz, düğme sesleri kapalıysa sadece başlangıç ve bitiş sesleri çalar
    fun play(sfx: Sfx) {
        val s = settings.value
        if (!s.soundOn) return
        if (sfx.isButton && !s.buttonSounds) return
        if (sfx == Sfx.STEP && !s.stepSounds) return
        val volume = s.volume / 100f
        if (volume <= 0f) return
        ids[sfx]?.let { pool.play(it, volume, volume, 1, 0, 1f) }
    }

    // Ses düzeyi ayarlanırken düzeyi duyurmak için ayarlardan bağımsız çalar
    fun preview(volumePercent: Int) {
        val volume = volumePercent / 100f
        ids[Sfx.START]?.let { pool.play(it, volume, volume, 1, 0, 1f) }
    }
}
