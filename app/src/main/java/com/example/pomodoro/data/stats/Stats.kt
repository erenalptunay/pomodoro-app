package com.example.pomodoro.data.stats

import com.example.pomodoro.data.AppData
import com.example.pomodoro.data.FocusSession
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

// Bir günün domates sayısı ve odak dakikası
data class DayStat(val date: LocalDate, val count: Int, val minutes: Int)

// Görev başına toplanan domates
data class TaskStat(val title: String, val count: Int)

// İstatistik ekranının ihtiyaç duyduğu bütün sayılar
data class Stats(
    val todayCount: Int,
    val todayMinutes: Int,
    val weekCount: Int,
    val weekMinutes: Int,
    val streak: Int,
    val longestStreak: Int,
    val totalCount: Int,
    val totalMinutes: Int,
    val last7: List<DayStat>,
    val bestDay: DayStat?,
    val busiestHour: Int?,
    val activeDays7: Int,
    val harvested: Int,
    val growing: Int,
    val byTask: List<TaskStat>,
    val earlyBird: Boolean,
    val nightOwl: Boolean,
    val weekendFocus: Boolean,
    val bestDayCount: Int,
    val labelsUsed: Int,
) {
    val average7: Float get() = if (activeDays7 == 0) 0f else weekCount.toFloat() / activeDays7
}

// Kayıtlardan istatistik hesaplar, saat dilimi ve bugün dışarıdan verilir ki test edilebilsin
object StatsCalculator {

    fun compute(data: AppData, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): Stats {
        val sessions = data.sessions
        val byDay: Map<LocalDate, List<FocusSession>> = sessions.groupBy { it.date(zone) }
        fun day(d: LocalDate) = byDay[d].orEmpty().let { DayStat(d, it.size, it.sumOf(FocusSession::minutes)) }

        val last7 = (6 downTo 0).map { day(today.minusDays(it.toLong())) }
        val activeDays = byDay.keys.sorted()

        return Stats(
            todayCount = day(today).count,
            todayMinutes = day(today).minutes,
            weekCount = last7.sumOf { it.count },
            weekMinutes = last7.sumOf { it.minutes },
            streak = currentStreak(byDay.keys, today),
            longestStreak = longestStreak(activeDays),
            totalCount = sessions.size,
            totalMinutes = sessions.sumOf { it.minutes },
            last7 = last7,
            bestDay = last7.filter { it.count > 0 }.maxByOrNull { it.count },
            busiestHour = sessions.groupingBy { it.hour(zone) }.eachCount().maxByOrNull { it.value }?.key,
            activeDays7 = last7.count { it.count > 0 },
            harvested = data.harvestedTasks.size,
            growing = data.openTasks.size,
            byTask = sessions.mapNotNull { s -> data.tasks.firstOrNull { it.id == s.taskId }?.title }
                .groupingBy { it }.eachCount()
                .map { TaskStat(it.key, it.value) }
                .sortedByDescending { it.count }
                .take(5),
            earlyBird = sessions.any { it.hour(zone) < 9 },
            nightOwl = sessions.any { it.hour(zone) >= 22 },
            weekendFocus = byDay.keys.any { it.dayOfWeek == DayOfWeek.SATURDAY || it.dayOfWeek == DayOfWeek.SUNDAY },
            bestDayCount = byDay.values.maxOfOrNull { it.size } ?: 0,
            labelsUsed = data.tasks.mapNotNull { it.labelId }.toSet().size,
        )
    }

    // Verilen haftanın pazartesiden pazara günleri, 0 bu hafta 1 geçen hafta
    fun week(data: AppData, offset: Int, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): List<DayStat> {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(offset.toLong())
        val byDay = data.sessions.groupBy { it.date(zone) }
        return (0 until 7).map { i ->
            val d = monday.plusDays(i.toLong())
            byDay[d].orEmpty().let { DayStat(d, it.size, it.sumOf(FocusSession::minutes)) }
        }
    }

    // Kayıt olan en eski haftanın bu haftaya uzaklığı
    fun oldestWeekOffset(data: AppData, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): Int {
        val first = data.sessions.minOfOrNull { it.endedAt } ?: return 0
        val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val firstMonday = Instant.ofEpochMilli(first).atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return ((thisMonday.toEpochDay() - firstMonday.toEpochDay()) / 7).toInt().coerceAtLeast(0)
    }

    // Bugün ya da dün biten ve geriye doğru aralıksız giden gün sayısı
    fun currentStreak(days: Set<LocalDate>, today: LocalDate): Int {
        var d = if (today in days) today else today.minusDays(1)
        var n = 0
        while (d in days) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    fun longestStreak(sortedDays: List<LocalDate>): Int {
        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in sortedDays) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            best = maxOf(best, run)
            prev = d
        }
        return best
    }

    private fun FocusSession.date(zone: ZoneId): LocalDate = Instant.ofEpochMilli(endedAt).atZone(zone).toLocalDate()
    private fun FocusSession.hour(zone: ZoneId): Int = Instant.ofEpochMilli(endedAt).atZone(zone).hour
}
