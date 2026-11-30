package com.ego.mobile.feature.habits

import com.ego.mobile.domain.model.Habit
import com.ego.mobile.domain.model.HabitProgress
import com.ego.mobile.domain.model.HabitCalendar
import com.ego.mobile.domain.model.HabitDay
import java.time.DayOfWeek
import java.time.LocalDate

data class HabitsUiState(
    val activeHabits: List<Habit> = emptyList(),
    val pausedHabits: List<Habit> = emptyList(),
    val progressByHabitId: Map<Long, HabitProgress> = emptyMap(),
    val weeksByHabitId: Map<Long, HabitWeek> = emptyMap(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isLoadError: Boolean = false,
) {
    val isEmpty: Boolean
        get() = activeHabits.isEmpty() && pausedHabits.isEmpty()
}

data class HabitWeek(val today: LocalDate, val days: List<HabitDay>) {
    val elapsedDays = days.filter { it.date <= today && (it.expected || it.completed) }
}

internal fun HabitCalendar.weekThrough(today: LocalDate): HabitWeek {
    val monday = today.with(DayOfWeek.MONDAY)
    val planned = days(monday, monday.plusDays(6)).associateBy { it.date }
    return HabitWeek(today, (0L..6L).map { offset ->
        val date = monday.plusDays(offset)
        planned[date] ?: HabitDay(date, expected = false, occurrence = null, weeklyTarget = null)
    })
}
