package com.ego.mobile.domain.usecase

import com.ego.mobile.domain.model.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class HistoryIndicatorsTest {
    private val monday = LocalDate.of(2024, 2, 26)
    private fun f(id: String, date: LocalDate = monday, type: ActivityType = ActivityType.HABIT, duration: Long = 0) = HistoryFact(type, id, date, duration)
    @Test fun countsPlannedAdHocLateAndDuplicates() {
        val facts = HistoryFacts(listOf(f("a"), f("b"), f("a"), f("task", type = ActivityType.TASK)),
            listOf(f("a"), f("a"), f("work", type = ActivityType.WORKOUT), f("task", monday.plusDays(1), ActivityType.TASK)))
        val days = consolidateHistory(facts, monday.plusDays(2))
        assertEquals(HistoryCount(2, 4), days[0].count)
        assertEquals(HistoryCount(1, 1), days[1].count)
        assertEquals(HistoryCount(0, 1), days[0].categories[ActivityType.TASK])
        assertTrue(consolidateHistory(HistoryFacts(emptyList(), emptyList()), monday).isEmpty())
    }
    @Test fun streakSkipsEmptyTodayAndRecalculatesGoal() {
        val facts = HistoryFacts((0..3).flatMap { d -> (1..4).map { f("$d-$it", monday.plusDays(d.toLong())) } },
            (0..2).flatMap { d -> (1..3).map { f("$d-$it", monday.plusDays(d.toLong())) } })
        val days = consolidateHistory(facts, monday.plusDays(3)).filter { it.date != monday.plusDays(1) }
        assertEquals(HistoryStreak(2, 2), historyStreak(days, monday.plusDays(3), 75))
        assertEquals(HistoryStreak(0, 0), historyStreak(days, monday.plusDays(3), 80))
        assertEquals(HistoryStreak(0, 2), historyStreak(days, monday.plusDays(4), 75))
    }
    @Test fun windowsPointsAndUnweightedMean() {
        val facts = HistoryFacts(listOf(f("a"), f("b", monday.plusDays(1)), f("c", monday.plusDays(1)), f("d", monday.plusDays(1))), listOf(f("a"), f("b", monday.plusDays(1))))
        val week = calculateHistoryIndicators(facts, HistoryPeriod.WEEK, monday.plusDays(1), 80)
        assertEquals(66.666, week.average!!, 0.01); assertNull(week.averageDelta); assertEquals(7, week.points.size)
        assertEquals(4, calculateHistoryIndicators(facts, HistoryPeriod.MONTH, monday.plusDays(1), 80).points.size)
        assertEquals(monday, calculateHistoryIndicators(facts, HistoryPeriod.ALL, monday.plusDays(1), 80).window.start)
        val leap = historyWindow(HistoryPeriod.YEAR, LocalDate.of(2024, 2, 29), null)
        assertEquals(LocalDate.of(2023, 2, 28), previousHistoryWindow(HistoryPeriod.YEAR, leap)!!.end)
    }
    @Test fun categoriesDurationAndLocalDates() {
        val instant = Instant.parse("2024-02-27T01:00:00Z").toEpochMilli()
        val tasks = listOf(Task(id = 1, title = "x", dueAt = monday.atStartOfDay(habitZone).toInstant().toEpochMilli(), status = TaskStatus.COMPLETED, createdAt = 1, updatedAt = 1, completedAt = instant))
        val workouts = listOf(WorkoutSession(id = 1, title = "a", startedAt = instant - 60000, endedAt = instant, status = WorkoutSessionStatus.COMPLETED), WorkoutSession(id = 2, title = "b", startedAt = instant - 120000, endedAt = instant, status = WorkoutSessionStatus.COMPLETED))
        val facts = historyFacts(emptyList(), tasks, workouts, emptyList(), monday.plusDays(1), ZoneId.of("UTC"))
        val result = calculateHistoryIndicators(facts, HistoryPeriod.WEEK, monday.plusDays(1), 80)
        assertEquals(180000L, result.totals.workoutMillis)
        assertEquals(HistoryCount(1, 2), result.totals.categories[ActivityType.TASK])
        assertNull(result.totals.categories[ActivityType.HAIRCARE]!!.percent)
        assertEquals(3, result.totals.completed)
    }
    @Test fun flexibleHabitHasNoDailyPlan() {
        val habit = Habit(id = 1, name = "x", frequency = HabitFrequency.TimesPerWeek(2, setOf(DayOfWeek.MONDAY)), createdAt = 1, updatedAt = 1)
        val calendar = HabitCalendar(habit, listOf(HabitPlan(monday, habit.frequency, HabitStatus.ACTIVE)), emptyList())
        assertTrue(historyFacts(listOf(calendar), emptyList(), emptyList(), emptyList(), monday, ZoneId.of("UTC")).planned.isEmpty())
    }
    @Test fun supersededHaircareKeepsPastPlansAndAllExecutions() {
        val replacement = monday.plusDays(2).atTime(12, 0).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
        fun care(id: Long, day: LocalDate, executedAt: Long? = null, supersededAt: Long? = replacement) = HaircareOccurrence(
            id = id, routineId = 1, stepType = HaircareStepType.HIDRATACAO, stepTitle = "Care", scheduledDate = day.toString(),
            status = if (executedAt == null) HaircareOccurrenceStatus.PENDING else HaircareOccurrenceStatus.COMPLETED,
            executedAt = executedAt, supersededAt = supersededAt)
        val rows = listOf(care(1, monday), care(2, monday.plusDays(2)), care(3, monday.plusDays(3)),
            care(4, monday.plusDays(2), replacement - 1000), care(5, monday.plusDays(3), replacement + 1000),
            care(6, monday.plusDays(3), supersededAt = null))
        val facts = historyFacts(emptyList(), emptyList(), emptyList(), rows, monday.plusDays(3), ZoneId.of("UTC"))
        assertEquals(setOf("1", "4", "6"), facts.planned.map { it.id }.toSet())
        assertEquals(setOf("4", "5"), facts.completed.map { it.id }.toSet())
        val days = consolidateHistory(facts, monday.plusDays(3))
        assertEquals(HistoryCount(2, 2), days[1].count)
        assertEquals(HistoryCount(0, 1), days.last().count)
    }
    @Test fun taskDeadlinePreservesEditorCivilDateForTimeAndDateOnly() {
        val dateOnly = monday.atStartOfDay(habitZone).toInstant().toEpochMilli()
        val timed = monday.atTime(23, 30).atZone(habitZone).toInstant().toEpochMilli()
        val tasks = listOf(Task(id = 1, title = "date", dueAt = dateOnly, createdAt = 1, updatedAt = 1),
            Task(id = 2, title = "time", dueAt = timed, createdAt = 1, updatedAt = 1))
        val facts = historyFacts(emptyList(), tasks, emptyList(), emptyList(), monday.plusDays(1), ZoneId.of("Asia/Tokyo"))
        assertEquals(listOf(monday, monday), facts.planned.map { it.date })
    }
}
