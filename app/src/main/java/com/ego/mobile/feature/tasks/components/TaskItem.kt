package com.ego.mobile.feature.tasks.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.Task
import com.ego.mobile.domain.model.TaskStatus
import com.ego.mobile.feature.tasks.PRODUCT_ZONE
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TaskItem(task: Task, nowMillis: Long, onComplete: () -> Unit, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val done = task.status == TaskStatus.COMPLETED
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().semantics {
        contentDescription = "Detalhes da tarefa: ${task.title}"
    }, color = colors.surfaceContainer, shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 4.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).then(
                if (done) Modifier.semantics { contentDescription = "Concluída" }
                else Modifier.toggleable(value = false, role = Role.Checkbox, onValueChange = { onComplete() })
                    .semantics { contentDescription = "Concluir tarefa: ${task.title}" }
            ), contentAlignment = Alignment.Center) {
                Box(Modifier.size(22.dp).then(if (done) Modifier.background(colors.primary, CircleShape)
                    else Modifier.border(2.dp, colors.outline, CircleShape)))
            }
            Text(task.title, modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodyLarge, textDecoration = if (done) TextDecoration.LineThrough else null)
            Text(task.deadlineLabel(nowMillis), style = MaterialTheme.typography.bodySmall,
                color = if (task.isOverdue(nowMillis)) colors.error else colors.onSurfaceVariant)
        }
    }
}

internal fun Task.deadlineLabel(nowMillis: Long): String {
    val due = dueAt?.let { Instant.ofEpochMilli(it).atZone(PRODUCT_ZONE) } ?: return "—"
    val date = due.toLocalDate()
    val today = toLocalDate(nowMillis)
    val dayLabel = when {
        date == today -> "Hoje"
        date == today.plusDays(1) -> "Amanhã"
        date == today.minusDays(1) && isOverdue(nowMillis) -> "Venceu ontem"
        isOverdue(nowMillis) -> "Venceu em ${date.format(shortDate)}"
        else -> date.format(shortDate)
    }
    val time = due.toLocalTime()
    return if (time == LocalTime.MIDNIGHT || isOverdue(nowMillis)) dayLabel
        else "$dayLabel, ${time.format(if (time.minute == 0) hourOnly else hourMinute)}"
}

private val shortDate = DateTimeFormatter.ofPattern("dd/MM/yy")
private val hourOnly = DateTimeFormatter.ofPattern("HH'h'")
internal val hourMinute = DateTimeFormatter.ofPattern("HH:mm")
