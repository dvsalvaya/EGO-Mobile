package com.ego.mobile.domain.usecase

import com.ego.mobile.domain.model.*
import com.ego.mobile.widget.WidgetRoute
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class WidgetDayTest {
    private val day = LocalDate.of(2026, 11, 22)
    private val due = day.atStartOfDay(habitZone).toInstant().toEpochMilli()
    private val task = Task(1, "Ler", dueAt = due, createdAt = due, updatedAt = due)
    private val hair = HaircareOccurrence(1, 1, HaircareStepType.HIDRATACAO, "Hidratação", day.toString())
    private val workout = WorkoutSession(1, "Treino A", due)
    private val habits = (1L..2L).map { id ->
        val habit = Habit(id, "Hábito $id", frequency = HabitFrequency.Daily, createdAt = due, updatedAt = due)
        HabitCalendar(habit, listOf(HabitPlan(day, habit.frequency, habit.status)), listOf(
            HabitOccurrence(habitId = id, date = day, status = HabitOccurrenceStatus.COMPLETED, createdAt = due, updatedAt = due),
        ))
    }

    @Test
    fun fractionExcludesWorkoutAndIncludesFinishedItems() {
        for (status in WorkoutSessionStatus.entries) {
            val summary = widgetDay(day, habits, listOf(task), listOf(hair), workout.copy(status = status))
            assertEquals(2, summary.done)
            assertEquals(4, summary.items.size)
            assertEquals(status.isActive, summary.workout != null)
        }
        assertEquals(3, widgetDay(day, habits, listOf(task), listOf(hair.complete(due)), null).done)
    }

    @Test
    fun midnightMovesOnlyOpenDatedTasksToOverdue() {
        val summary = widgetDay(
            day.plusDays(1),
            emptyList(),
            listOf(task, task.copy(id = 2, dueAt = null)),
            listOf(hair),
            workout.copy(status = WorkoutSessionStatus.PAUSED),
        )
        assertTrue(summary.items.isEmpty())
        assertEquals(1, summary.overdue)
        assertNotNull(summary.workout)
    }

    @Test
    fun onlyWorkoutProducesEmptyDayWithShortcutNotZeroZero() {
        val summary = widgetDay(
            day,
            emptyList(),
            emptyList(),
            emptyList(),
            workout.copy(status = WorkoutSessionStatus.PAUSED),
        )
        assertTrue(summary.isEmpty)
        assertEquals(0, summary.total)
        assertEquals(0, summary.done)
        assertNotNull(summary.workout)
        assertEquals("Treino", summary.highlight.category)
        assertEquals("Treino A", summary.highlight.title)
        assertEquals("Continuar treino", summary.highlight.actionText)
        assertEquals(WidgetRoute.WORKOUT, summary.highlight.route)
    }

    @Test
    fun sortingOrderFollowsQ2Decision() {
        // Tarefa com horário explícito (14:00)
        val taskAt14 = task.copy(
            id = 10,
            title = "Tarefa 14h",
            dueAt = day.atTime(14, 0).atZone(habitZone).toInstant().toEpochMilli(),
        )
        // Tarefa com horário explícito mais cedo (09:00)
        val taskAt9 = task.copy(
            id = 11,
            title = "Tarefa 9h",
            dueAt = day.atTime(9, 0).atZone(habitZone).toInstant().toEpochMilli(),
        )
        // Tarefa sem horário (apenas data civil)
        val taskNoTime = task.copy(id = 12, title = "Tarefa sem hora")
        // Hábito pendente sem horário
        val habitPending = Habit(20, "Beber água", frequency = HabitFrequency.Daily, createdAt = due, updatedAt = due)
        val habitCalendar = HabitCalendar(
            habitPending,
            listOf(HabitPlan(day, habitPending.frequency, habitPending.status)),
            emptyList(),
        )
        // Cuidado capilar pendente sem horário
        val hairPending = hair.copy(id = 30, stepTitle = "Nutrição")

        val summary = widgetDay(
            day,
            listOf(habitCalendar),
            listOf(taskAt14, taskAt9, taskNoTime),
            listOf(hairPending),
            null,
        )

        // Ordem esperada para pendentes:
        // 1. Tarefa 9h (horário explícito 09:00)
        // 2. Tarefa 14h (horário explícito 14:00)
        // 3. Tarefa sem hora (grupo Tarefas)
        // 4. Hábito sem hora (grupo Hábitos)
        // 5. Cabelo sem hora (grupo Cabelo)
        assertEquals(5, summary.items.size)
        assertEquals("Tarefa 9h", summary.items[0].name)
        assertEquals(LocalTime.of(9, 0), summary.items[0].time)

        assertEquals("Tarefa 14h", summary.items[1].name)
        assertEquals(LocalTime.of(14, 0), summary.items[1].time)

        assertEquals("Tarefa sem hora", summary.items[2].name)
        assertNull(summary.items[2].time)

        assertEquals("Beber água", summary.items[3].name)
        assertNull(summary.items[3].time)

        assertEquals("Nutrição", summary.items[4].name)
        assertNull(summary.items[4].time)

        // Próximo item contado deve ser o primeiro pendente
        assertEquals("Tarefa 9h", summary.next?.name)
    }

    @Test
    fun highlightPrioritizesActiveOrPausedWorkoutThenNextCountedActivity() {
        val habitPending = Habit(20, "Beber água", frequency = HabitFrequency.Daily, createdAt = due, updatedAt = due)
        val habitCalendar = HabitCalendar(
            habitPending,
            listOf(HabitPlan(day, habitPending.frequency, habitPending.status)),
            emptyList(),
        )

        // Sessão pausada: destaque é Continuar treino, mas próximo item contado é o hábito
        val withPausedWorkout = widgetDay(day, listOf(habitCalendar), emptyList(), emptyList(), workout.copy(status = WorkoutSessionStatus.PAUSED))
        assertEquals("Beber água", withPausedWorkout.next?.name)
        assertEquals("Treino", withPausedWorkout.highlight.category)
        assertEquals("Treino A", withPausedWorkout.highlight.title)
        assertEquals("Continuar treino", withPausedWorkout.highlight.actionText)
        assertEquals(WidgetRoute.WORKOUT, withPausedWorkout.highlight.route)

        // Sessão finalizada: destaque volta para o próximo item contado
        val withFinishedWorkout = widgetDay(day, listOf(habitCalendar), emptyList(), emptyList(), workout.copy(status = WorkoutSessionStatus.COMPLETED))
        assertEquals("Beber água", withFinishedWorkout.next?.name)
        assertEquals("Hábito", withFinishedWorkout.highlight.category)
        assertEquals("Beber água", withFinishedWorkout.highlight.title)
        assertEquals("Marcar como feito", withFinishedWorkout.highlight.actionText)
        assertEquals(WidgetRoute.COMPLETE, withFinishedWorkout.highlight.route)
    }

    @Test
    fun completedItemsPlacedAfterPendingInSameOrder() {
        val habitCompleted = habits.first()
        val summary = widgetDay(day, listOf(habitCompleted), listOf(task), listOf(hair), null)

        // Pendentes: Tarefa (sem hora), Cabelo (sem hora)
        // Concluídos: Hábito
        assertEquals("Ler", summary.items[0].name)
        assertFalse(summary.items[0].completed)
        assertEquals("Hidratação", summary.items[1].name)
        assertFalse(summary.items[1].completed)
        assertEquals("Hábito 1", summary.items[2].name)
        assertTrue(summary.items[2].completed)
    }
}
