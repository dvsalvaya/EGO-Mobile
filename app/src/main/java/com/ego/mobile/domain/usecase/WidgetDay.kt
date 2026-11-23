package com.ego.mobile.domain.usecase

import com.ego.mobile.domain.model.*
import com.ego.mobile.widget.WidgetRoute
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class WidgetKind(val label: String, val action: String) {
    TASK("Tarefa", "Abrir tarefa"),
    HABIT("Hábito", "Marcar como feito"),
    HAIR("Cabelo", "Registrar"),
}

data class WidgetItem(
    val kind: WidgetKind,
    val id: Long,
    val name: String,
    val completed: Boolean,
    val time: LocalTime? = null,
    val orderIndex: Long = 0L,
)

data class WidgetHighlight(
    val category: String,
    val title: String,
    val actionText: String,
    val route: WidgetRoute,
    val itemId: Long = 0L,
    val isWorkout: Boolean = false,
)

data class WidgetDay(
    val date: LocalDate,
    val items: List<WidgetItem>,
    val overdue: Int,
    val workout: WorkoutSession?,
) {
    val total get() = items.size
    val done get() = items.count { it.completed }
    val isEmpty get() = items.isEmpty()
    val isAllDone get() = items.isNotEmpty() && done == total
    val next get() = items.firstOrNull { !it.completed }

    /**
     * Ação principal e destaque exibidos no widget Hoje 4×2.
     * Conforme Q2: prioriza "Continuar treino" durante sessão ativa ou pausada.
     * Sem treino em andamento, exibe a próxima atividade contada (ou estado vazio/concluído).
     */
    val highlight: WidgetHighlight
        get() {
            if (workout != null) {
                return WidgetHighlight(
                    category = "Treino",
                    title = workout.title,
                    actionText = "Continuar treino",
                    route = WidgetRoute.WORKOUT,
                    itemId = workout.id,
                    isWorkout = true,
                )
            }
            val nextItem = next
            if (nextItem != null) {
                val actionRoute = when (nextItem.kind) {
                    WidgetKind.TASK -> WidgetRoute.TASK
                    WidgetKind.HABIT -> WidgetRoute.COMPLETE
                    WidgetKind.HAIR -> WidgetRoute.HAIR
                }
                return WidgetHighlight(
                    category = nextItem.kind.label,
                    title = nextItem.name,
                    actionText = nextItem.kind.action,
                    route = actionRoute,
                    itemId = nextItem.id,
                    isWorkout = false,
                )
            }
            if (isEmpty) {
                return WidgetHighlight(
                    category = "",
                    title = "Nada previsto para hoje",
                    actionText = "Abrir EGO",
                    route = WidgetRoute.HOME,
                    itemId = 0L,
                    isWorkout = false,
                )
            }
            return WidgetHighlight(
                category = "",
                title = "Tudo feito por hoje",
                actionText = "Abrir EGO",
                route = WidgetRoute.HOME,
                itemId = 0L,
                isWorkout = false,
            )
        }
}

fun widgetDay(
    date: LocalDate,
    habits: List<HabitCalendar>,
    tasks: List<Task>,
    hair: List<HaircareOccurrence>,
    workout: WorkoutSession?,
): WidgetDay {
    val rawItems = buildList {
        // Tarefas com vencimento para hoje
        for (task in tasks) {
            val due = task.dueAt?.let { Instant.ofEpochMilli(it).atZone(habitZone) } ?: continue
            if (due.toLocalDate() == date) {
                val time = due.toLocalTime().takeUnless { due == date.atStartOfDay(habitZone) }
                add(
                    WidgetItem(
                        kind = WidgetKind.TASK,
                        id = task.id,
                        name = task.title,
                        completed = task.status == TaskStatus.COMPLETED,
                        time = time,
                        orderIndex = task.id,
                    )
                )
            }
        }
        // Hábitos previstos para hoje
        for (calendar in habits) {
            val day = calendar.days(date, date).firstOrNull() ?: continue
            if (day.expected) {
                add(
                    WidgetItem(
                        kind = WidgetKind.HABIT,
                        id = calendar.habit.id,
                        name = calendar.habit.name,
                        completed = day.completed,
                        time = null,
                        orderIndex = calendar.habit.id,
                    )
                )
            }
        }
        // Cuidados capilares previstos para hoje
        for (step in hair) {
            if (step.scheduledDate == date.toString() && step.status != HaircareOccurrenceStatus.SKIPPED) {
                add(
                    WidgetItem(
                        kind = WidgetKind.HAIR,
                        id = step.id,
                        name = step.stepTitle,
                        completed = step.status == HaircareOccurrenceStatus.COMPLETED,
                        time = null,
                        orderIndex = step.orderIndex.toLong(),
                    )
                )
            }
        }
    }

    // Regra de ordenação Q2:
    // 1. Pendentes primeiro, depois concluídos.
    // 2. Pendentes com hora explícita: mais cedo ao mais tarde.
    // 3. Pendentes sem hora: Tarefas, Hábitos, Cabelo (nessa ordem).
    //    Dentro de cada grupo, ordem estável da origem (orderIndex).
    // 4. Concluídos na mesma ordem relativa.
    val sortedItems = rawItems.sortedWith { a, b ->
        // Status: pendente (false) antes de concluído (true)
        if (a.completed != b.completed) return@sortedWith a.completed.compareTo(b.completed)

        val aHasTime = a.time != null
        val bHasTime = b.time != null
        if (aHasTime && bHasTime) {
            val timeCompare = a.time!!.compareTo(b.time!!)
            if (timeCompare != 0) return@sortedWith timeCompare
        } else if (aHasTime != bHasTime) {
            // Com horário explícito vem antes de sem horário
            return@sortedWith if (aHasTime) -1 else 1
        }

        // Sem horário ou mesmo horário: Tarefas -> Hábitos -> Cabelo
        val kindCompare = a.kind.ordinal.compareTo(b.kind.ordinal)
        if (kindCompare != 0) return@sortedWith kindCompare

        // Desempate estável da lista de origem
        a.orderIndex.compareTo(b.orderIndex)
    }

    val now = date.atStartOfDay(habitZone).toInstant().toEpochMilli()
    val overdueCount = tasks.count { it.isOverdue(now) }
    val activeWorkout = workout?.takeIf { it.status.isActive }

    return WidgetDay(
        date = date,
        items = sortedItems,
        overdue = overdueCount,
        workout = activeWorkout,
    )
}
