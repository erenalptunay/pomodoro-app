package com.example.pomodoro.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File

// Görevleri etiketleri ve odak geçmişini tek bir JSON dosyasında saklar
class PomodoroRepository(
    context: Context,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val file = File(context.filesDir, "pomodoro.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val writeLock = Mutex()

    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    fun addTask(title: String, estimate: Int, labelId: Long?) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        update { d ->
            val task = Task(d.nextId, clean, estimate.coerceIn(1, 20), labelId = labelId, createdAt = now())
            d.copy(tasks = d.tasks + task, nextId = d.nextId + 1, activeTaskId = d.activeTaskId ?: task.id)
        }
    }

    fun updateTask(id: Long, title: String, estimate: Int, labelId: Long?) = updateTasks(id) {
        it.copy(title = title.trim().ifEmpty { it.title }, estimate = estimate.coerceIn(1, 20), labelId = labelId)
    }

    // Görevi hasat eder ya da hasattan geri alır
    fun setDone(id: Long, done: Boolean) {
        update { d ->
            val tasks = d.tasks.map { if (it.id == id) it.copy(done = done, doneAt = if (done) now() else null) else it }
            d.copy(tasks = tasks, activeTaskId = nextActive(d.activeTaskId, tasks))
        }
    }

    fun deleteTask(id: Long) = update { d ->
        val tasks = d.tasks.filterNot { it.id == id }
        d.copy(tasks = tasks, activeTaskId = nextActive(d.activeTaskId, tasks))
    }

    fun setActive(id: Long?) = update { it.copy(activeTaskId = id) }

    fun addLabel(name: String, colorIndex: Int) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        update { d -> d.copy(labels = d.labels + Label(d.nextId, clean, colorIndex), nextId = d.nextId + 1) }
    }

    // Silinen etiketin görevleri etiketsiz kalır
    fun deleteLabel(id: Long) = update { d ->
        d.copy(
            labels = d.labels.filterNot { it.id == id },
            tasks = d.tasks.map { if (it.labelId == id) it.copy(labelId = null) else it },
        )
    }

    // Biten odak kaydedilir ve aktif göreve bir domates eklenir
    // Görev tahmine ulaştıysa otomatik hasat edilir ve o görev döner
    fun recordFocus(minutes: Int): Task? {
        var harvested: Task? = null
        update { d ->
            val active = d.activeTask
            val session = FocusSession(now(), minutes, active?.id)
            if (active == null) return@update d.copy(sessions = d.sessions + session)
            val grown = active.copy(pomodoros = active.pomodoros + 1)
            val finished = grown.pomodoros >= grown.estimate
            val saved = if (finished) grown.copy(done = true, doneAt = now()) else grown
            if (finished) harvested = saved
            val tasks = d.tasks.map { if (it.id == active.id) saved else it }
            d.copy(tasks = tasks, sessions = d.sessions + session, activeTaskId = nextActive(d.activeTaskId, tasks))
        }
        return harvested
    }

    fun clearTasks() = update { it.copy(tasks = emptyList(), activeTaskId = null) }

    fun clearStats() = update { it.copy(sessions = emptyList()) }

    fun clearAll() = update { AppData() }

    // Aktif görev bittiyse sıradaki açık görev seçilir
    private fun nextActive(current: Long?, tasks: List<Task>): Long? =
        if (tasks.any { it.id == current && !it.done }) current else tasks.firstOrNull { !it.done }?.id

    private fun updateTasks(id: Long, change: (Task) -> Task) =
        update { d -> d.copy(tasks = d.tasks.map { if (it.id == id) change(it) else it }) }

    // Bellekteki kayıt hemen değişir, dosyaya her zaman en son hali yazılır
    private fun update(change: (AppData) -> AppData) {
        _data.updateAndGet(change)
        scope.launch(Dispatchers.IO) {
            writeLock.withLock {
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(json.encodeToString(AppData.serializer(), _data.value))
                tmp.renameTo(file)
            }
        }
    }

    // Dosya yoksa ya da bozuksa boş kayıtla başlanır
    private fun load(): AppData = runCatching {
        if (file.exists()) json.decodeFromString(AppData.serializer(), file.readText()) else AppData()
    }.getOrElse { AppData() }
}
