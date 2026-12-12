package com.example.pomodoro.data.stats

import com.example.pomodoro.data.AppData
import com.example.pomodoro.data.FocusSession
import com.example.pomodoro.data.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class StatsCalculatorTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 10) // perşembe

    private fun at(date: LocalDate, hour: Int, taskId: Long? = null) =
        FocusSession(LocalDateTime.of(date, java.time.LocalTime.of(hour, 0)).toInstant(zone).toEpochMilli(), 25, taskId)

    @Test
    fun countsTodayWeekAndTotals() {
        val data = AppData(
            sessions = listOf(
                at(today, 10), at(today, 11),
                at(today.minusDays(2), 9),
                at(today.minusDays(10), 8),
            ),
        )
        val s = StatsCalculator.compute(data, today, zone)
        assertEquals(2, s.todayCount)
        assertEquals(50, s.todayMinutes)
        assertEquals(3, s.weekCount)
        assertEquals(4, s.totalCount)
        assertEquals(100, s.totalMinutes)
        assertEquals(2, s.activeDays7)
    }

    @Test
    fun streakCountsBackFromTodayOrYesterday() {
        val days = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(3), today.minusDays(6))
        assertEquals(3, StatsCalculator.currentStreak(days, today))
        assertEquals(0, StatsCalculator.currentStreak(setOf(today.minusDays(2)), today))
        assertEquals(3, StatsCalculator.longestStreak(days.sorted()))
    }

    @Test
    fun weekStartsOnMonday() {
        val data = AppData(sessions = listOf(at(today, 12), at(today.minusDays(7), 12)))
        val week = StatsCalculator.week(data, 0, today, zone)
        assertEquals(LocalDate.of(2026, 12, 7), week.first().date)
        assertEquals(1, week[3].count)
        assertEquals(1, StatsCalculator.week(data, 1, today, zone)[3].count)
        assertEquals(1, StatsCalculator.oldestWeekOffset(data, today, zone))
    }

    @Test
    fun groupsByTaskAndFindsBusiestHour() {
        val data = AppData(
            tasks = listOf(Task(1, "Rapor"), Task(2, "Sunum")),
            sessions = listOf(at(today, 23, 1), at(today, 23, 1), at(today, 7, 2)),
        )
        val s = StatsCalculator.compute(data, today, zone)
        assertEquals(TaskStat("Rapor", 2), s.byTask.first())
        assertEquals(23, s.busiestHour)
        assertEquals(true, s.nightOwl)
        assertEquals(true, s.earlyBird)
    }
}
