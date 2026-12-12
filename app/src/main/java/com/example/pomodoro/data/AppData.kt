package com.example.pomodoro.data

import kotlinx.serialization.Serializable

// Kullanıcının oluşturduğu tek görev, her biten odak bir domates sayılır
@Serializable
data class Task(
    val id: Long,
    val title: String,
    val estimate: Int = 1,
    val pomodoros: Int = 0,
    val labelId: Long? = null,
    val done: Boolean = false,
    val createdAt: Long = 0,
    val doneAt: Long? = null,
) {
    val remaining: Int get() = (estimate - pomodoros).coerceAtLeast(0)

    // Yeşilden kırmızıya olgunlaşma oranı
    val ripeness: Float get() = (pomodoros.toFloat() / estimate.coerceAtLeast(1)).coerceIn(0f, 1f)
}

// Görevleri gruplamak için ad ve renk
@Serializable
data class Label(
    val id: Long,
    val name: String,
    val colorIndex: Int,
)

// Biten her odak turu istatistik için saklanır
@Serializable
data class FocusSession(
    val endedAt: Long,
    val minutes: Int,
    val taskId: Long? = null,
)

// Dosyaya yazılan bütün kayıtlar
@Serializable
data class AppData(
    val tasks: List<Task> = emptyList(),
    val labels: List<Label> = DEFAULT_LABELS,
    val sessions: List<FocusSession> = emptyList(),
    val activeTaskId: Long? = null,
    val nextId: Long = 100,
) {
    val openTasks: List<Task> get() = tasks.filter { !it.done }
    val harvestedTasks: List<Task> get() = tasks.filter { it.done }
    val activeTask: Task? get() = tasks.firstOrNull { it.id == activeTaskId && !it.done }

    fun labelOf(task: Task): Label? = labels.firstOrNull { it.id == task.labelId }

    companion object {
        // İlk açılışta hazır gelen etiketler
        val DEFAULT_LABELS = listOf(
            Label(1, "Okul", 4),
            Label(2, "İş", 6),
            Label(3, "Proje", 3),
            Label(4, "Kişisel", 1),
        )
    }
}
