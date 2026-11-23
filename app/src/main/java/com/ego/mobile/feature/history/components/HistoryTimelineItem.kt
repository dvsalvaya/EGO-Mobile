package com.ego.mobile.feature.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ego.mobile.R
import com.ego.mobile.domain.model.ActivityType
import com.ego.mobile.domain.model.HabitPeriod
import com.ego.mobile.domain.model.HistoryItem
import com.ego.mobile.domain.model.habitZone
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val HistoryItem.recordDay: LocalDate
    get() = habitPeriod?.takeIf { it.weeklyTarget == null }?.start ?: occurredAt.toLocalDateTime().toLocalDate()

@Composable
internal fun HistoryTimelineItem(
    item: HistoryItem,
    workoutMinutes: Long?,
    onOpenPeriod: (HabitPeriod) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val period = item.habitPeriod
    val dateTime = item.occurredAt.toLocalDateTime()
    val detail = when {
        period?.weeklyTarget != null -> "Semana de ${SHORT_DATE.format(period.start)} a ${SHORT_DATE.format(period.start.plusDays(6))}"
        period != null -> null
        else -> item.subtitle
    }
    val trailing = when {
        item.status != "COMPLETED" -> item.status
        item.type == ActivityType.WORKOUT && workoutMinutes != null -> "$workoutMinutes min"
        period == null -> TIME.format(dateTime)
        else -> period.days.single().occurrence?.completedAt?.toLocalDateTime()
            ?.takeIf { it.toLocalDate() == period.start && it.toLocalTime() != LocalTime.MIDNIGHT }
            ?.format(TIME) ?: "Concluído"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        val openRecord = if (period == null) Modifier else Modifier.clickable(onClickLabel = "Ver registro") {
            onOpenPeriod(period)
        }
        Row(
            Modifier.fillMaxWidth().then(openRecord).heightIn(min = 64.dp).padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).background(colors.surfaceContainerHigh, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val (icon, label) = when (item.type) {
                    ActivityType.HABIT -> R.drawable.ic_habits to "Hábito"
                    ActivityType.TASK -> R.drawable.ic_tasks to "Tarefa"
                    ActivityType.WORKOUT -> R.drawable.ic_workouts to "Treino"
                    ActivityType.HAIRCARE -> R.drawable.ic_haircare to "Cabelo"
                }
                Icon(painterResource(icon), label, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.bodyLarge)
                detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
                if (period?.weeklyTarget != null) {
                    item.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
            Text(trailing, Modifier.widthIn(max = 100.dp), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}

private val SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM")
private val TIME = DateTimeFormatter.ofPattern("HH:mm")

@Composable
internal fun HabitRecordDialog(
    title: String,
    period: HabitPeriod,
    onCorrect: (Long, LocalDate, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (day in period.days) {
                    val status = when {
                        day.completed -> "Concluído"
                        day.missedOn(period.today) -> "Não fiz"
                        !day.expected -> "Fora do plano"
                        else -> "Em andamento"
                    }
                    Text("${recordDate(day.date, day.occurrence?.completedAt)} · $status")
                    day.occurrence?.notes?.takeIf(String::isNotBlank)?.let { Text(it) }
                    TextButton(onClick = { onCorrect(period.habitId, day.date, !day.completed) }) {
                        Text(if (day.completed) "Não fiz" else "Fiz nesse dia")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun recordDate(date: LocalDate, completedAt: Long?): String {
    val time = completedAt?.toLocalDateTime()
    return if (time?.toLocalDate() == date && time.toLocalTime() != LocalTime.MIDNIGHT) {
        DATE_TIME_FORMATTER.format(time)
    } else {
        DATE.format(date)
    }
}

private fun Long.toLocalDateTime() = Instant.ofEpochMilli(this)
    .atZone(habitZone)
    .toLocalDateTime()

private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(
    "dd/MM/yyyy · HH:mm",
    Locale.forLanguageTag("pt-BR"),
)
