package com.ego.mobile.feature.home.components

import androidx.compose.runtime.Composable
import com.ego.mobile.domain.model.Task
import com.ego.mobile.domain.model.habitZone
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun PriorityTaskRow(task: Task, today: LocalDate, onComplete: (Long) -> Unit, onDetails: () -> Unit) {
    val due = task.dueAt?.let { Instant.ofEpochMilli(it).atZone(habitZone) }
    val overdue = due?.toLocalDate()?.isBefore(today) == true
    TodayActivityRow(
        title = task.title,
        label = when {
            overdue -> "Atrasada"
            due == null || due.toLocalTime() == LocalTime.MIDNIGHT -> "Tarefa"
            else -> "Tarefa · até ${due.format(TIME)}"
        },
        overdue = overdue,
        onOpen = onDetails,
        onToggle = { onComplete(task.id) },
    )
}

private val TIME = DateTimeFormatter.ofPattern("HH:mm")
