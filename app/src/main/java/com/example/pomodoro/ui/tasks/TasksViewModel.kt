package com.example.pomodoro.ui.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.data.AppData
import com.example.pomodoro.sound.Sfx
import kotlinx.coroutines.flow.StateFlow

// Görevler ekranının işlemlerini kayıt sınıfına iletir ve sesini çalar
class TasksViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PomodoroApplication
    private val repo = app.repository
    private val sounds = app.sounds

    val data: StateFlow<AppData> = repo.data

    fun add(title: String, estimate: Int, labelId: Long?) {
        if (title.isBlank()) return
        sounds.play(Sfx.ADD)
        repo.addTask(title, estimate, labelId)
    }

    fun select(id: Long) {
        if (data.value.activeTaskId == id) return
        sounds.play(Sfx.SELECT)
        repo.setActive(id)
    }

    // Görevi seçip sayaç ekranında hemen başlatır
    fun startNow(id: Long) {
        repo.setActive(id)
        app.requestStart()
    }

    fun update(id: Long, title: String, estimate: Int, labelId: Long?) {
        sounds.play(Sfx.ADD)
        repo.updateTask(id, title, estimate, labelId)
    }

    fun harvest(id: Long) {
        sounds.play(Sfx.TASK_DONE)
        repo.setDone(id, true)
    }

    fun restore(id: Long) {
        sounds.play(Sfx.SWITCH)
        repo.setDone(id, false)
    }

    fun delete(id: Long) {
        sounds.play(Sfx.DELETE)
        repo.deleteTask(id)
    }

    fun addLabel(name: String, colorIndex: Int) {
        if (name.isBlank()) return
        sounds.play(Sfx.ADD)
        repo.addLabel(name, colorIndex)
    }

    fun deleteLabel(id: Long) {
        sounds.play(Sfx.DELETE)
        repo.deleteLabel(id)
    }

    fun clearTasks() {
        sounds.play(Sfx.DELETE)
        repo.clearTasks()
    }

    fun play(sfx: Sfx) = sounds.play(sfx)
}
