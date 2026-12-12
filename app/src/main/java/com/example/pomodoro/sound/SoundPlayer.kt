package com.example.pomodoro.sound

import kotlin.math.pow
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import com.example.pomodoro.R
import com.example.pomodoro.data.settings.AppSettings
import kotlinx.coroutines.flow.StateFlow

// Her işlevin kendi yumuşak sesi ve düzeyi, aynı işi yapan düğmeler aynı sesi çalar
enum class Sfx(val res: Int, val gain: Float, val isButton: Boolean = true, val isControl: Boolean = false) {
    START(R.raw.sfx_start, .45f, isButton = false, isControl = true),
    FOCUS_DONE(R.raw.sfx_focus_done, .55f, isButton = false),
    BREAK_DONE(R.raw.sfx_break_done, .55f, isButton = false),
    RESUME(R.raw.sfx_resume, .42f, isControl = true),
    PAUSE(R.raw.sfx_pause, .42f, isControl = true),
    CUT(R.raw.sfx_cut, .5f, isControl = true),
    RESET(R.raw.sfx_reset, .32f),
    SKIP(R.raw.sfx_skip, .32f),
    SELECT(R.raw.sfx_select, .32f),
    NAV(R.raw.sfx_nav, .3f),
    SWITCH(R.raw.sfx_switch, .32f),
    STEP(R.raw.sfx_step, .3f),
    TAP(R.raw.sfx_tap, .3f),
    ADD(R.raw.sfx_add, .38f),
    TASK_DONE(R.raw.sfx_task_done, .45f),
    DELETE(R.raw.sfx_delete, .35f),
    SEED(R.raw.sfx_seed, .28f),
    FOCUS_IN(R.raw.sfx_focus_in, .34f),
    FOCUS_OUT(R.raw.sfx_focus_out, .34f),
}

// Sesleri bir kez yükleyip ayarlara göre çalar
// Medya sesinden çalar: telefon sessizdeyken de duyulur ve ses tuşlarıyla ayarlanır
class SoundPlayer(context: Context, private val settings: StateFlow<AppSettings>) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val ids: Map<Sfx, Int> = Sfx.entries.associateWith { pool.load(context, it.res, 1) }
    private val handler = Handler(Looper.getMainLooper())

    // Başlat, durdur ve kesim sesleri üst üste binmesin diye çalanlar tutulur
    private val controlStreams = mutableMapOf<Int, Float>()
    private val pending = Any()

    // Ses kapalıysa hiçbir şey çalmaz, düğme sesleri kapalıysa sadece başlangıç ve bitiş sesleri çalar
    fun play(sfx: Sfx, delayMillis: Long = 0) {
        val s = settings.value
        if (!s.soundOn) return
        if (sfx.isButton && !s.buttonSounds) return
        if (sfx == Sfx.STEP && !s.stepSounds) return
        // Düzeyler HTML ile aynı: dolu sesler telefon hoparlöründe çatlamasın
        val volume = loudness(s.volume) * sfx.gain
        if (volume <= 0f) return
        // Yeni bir başlat ya da durdur sesi öncekini hemen susturur
        if (sfx.isControl && delayMillis == 0L) {
            handler.removeCallbacksAndMessages(pending)
            controlStreams.forEach { (stream, v) -> fadeOut(stream, v) }
            controlStreams.clear()
        }
        val fire = Runnable {
            ids[sfx]?.let {
                val stream = pool.play(it, volume, volume, 1, 0, 1f)
                if (sfx.isControl && stream != 0) controlStreams[stream] = volume
            }
        }
        if (delayMillis > 0) handler.postAtTime(fire, pending, android.os.SystemClock.uptimeMillis() + delayMillis) else fire.run()
    }

    // Çalan sesi birden kesmek pıt diye ses çıkarır, bu yüzden 80 ms içinde kısılarak susar
    private fun fadeOut(stream: Int, volume: Float) {
        val steps = 4
        for (i in 1..steps) {
            handler.postDelayed({
                if (i == steps) {
                    pool.stop(stream)
                } else {
                    val v = volume * (1f - i.toFloat() / steps)
                    pool.setVolume(stream, v, v)
                }
            }, i * 20L)
        }
    }

    // Ses düzeyi ayarlanırken düzeyi duyurmak için ayarlardan bağımsız çalar
    fun preview(volumePercent: Int) {
        val volume = loudness(volumePercent) * Sfx.START.gain
        ids[Sfx.START]?.let { pool.play(it, volume, volume, 1, 0, 1f) }
    }

    // Kulak sesi logaritmik duyar, bu yüzden yüzde desibele çevrilir
    // %100 tam düzey, %50 yaklaşık dörtte biri, %1 neredeyse sessiz
    private fun loudness(percent: Int): Float {
        if (percent <= 0) return 0f
        val db = 40f * (percent.coerceAtMost(100) / 100f - 1f)
        return 10f.pow(db / 20f)
    }
}
