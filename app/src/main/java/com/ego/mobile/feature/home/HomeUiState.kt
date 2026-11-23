package com.ego.mobile.feature.home

import com.ego.mobile.domain.model.ActivityType
import com.ego.mobile.domain.model.HabitDayGrid
import com.ego.mobile.domain.model.HomeSummary
import com.ego.mobile.domain.model.habitZone
import java.time.Instant
import java.time.LocalDate

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Content(
        val summary: HomeSummary,
        val dayGrid: HabitDayGrid,
        val errorMessage: String? = null,
        val completions: List<HomeCompletion> = emptyList(),
        val pendingHaircareSteps: Int? = null,
    ) : HomeUiState {
        val date: LocalDate get() = dayGrid.days.last().date
        val dueHaircare get() = summary.haircareRoutine?.takeIf { routine ->
            val scheduled = routine.subtitle?.substringAfterLast(" · ", "")
            scheduled != null && runCatching { LocalDate.parse(scheduled) }.getOrNull()?.let { it <= date } == true
        }
        val remaining get() = summary.todayHabitsTotal + summary.priorityTasksTotal +
            (pendingHaircareSteps ?: if (dueHaircare == null) 0 else 1) + (if (summary.activeWorkout == null) 0 else 1)
    }

    data class Error(val message: String) : HomeUiState
}

data class HomeCompletion(val id: Long, val type: ActivityType, val title: String)

internal fun Long.civilDate(): LocalDate = Instant.ofEpochMilli(this).atZone(habitZone).toLocalDate()
