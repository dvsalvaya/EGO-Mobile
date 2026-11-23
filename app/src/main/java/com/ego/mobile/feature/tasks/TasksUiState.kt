package com.ego.mobile.feature.tasks

import com.ego.mobile.domain.model.Task
import java.time.Instant
import java.time.ZoneId

data class TasksUiState(
    val openTasks: List<Task> = emptyList(),
    val completedTasks: List<Task> = emptyList(),
    val showCompletedTasks: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val currentTimeMillis: Long = System.currentTimeMillis(),
) {
    val visibleTasks: List<Task>
        get() = if (showCompletedTasks) completedTasks else openTasks

    val taskGroups: List<TaskGroup>
        get() {
            val today = Instant.ofEpochMilli(currentTimeMillis).atZone(PRODUCT_ZONE).toLocalDate()
            val groups = openTasks.groupBy { task ->
                val due = task.dueAt?.let { Instant.ofEpochMilli(it).atZone(PRODUCT_ZONE).toLocalDate() }
                when {
                    due == null -> TaskGroupType.NO_DEADLINE
                    due < today -> TaskGroupType.OVERDUE
                    due == today -> TaskGroupType.TODAY
                    else -> TaskGroupType.UPCOMING
                }
            }
            val order = compareBy<Task> { it.dueAt }.thenByDescending { it.createdAt }
            return TaskGroupType.values().map { TaskGroup(it, groups[it].orEmpty().sortedWith(order)) }
        }
}

data class TaskGroup(val type: TaskGroupType, val tasks: List<Task>)

enum class TaskGroupType(val title: String) {
    OVERDUE("Atrasadas"),
    TODAY("Hoje"),
    UPCOMING("Próximas"),
    NO_DEADLINE("Sem prazo"),
}

internal val PRODUCT_ZONE = ZoneId.of("America/Sao_Paulo")

sealed interface TasksEvent {
    data class TaskDeleted(val title: String) : TasksEvent
}
