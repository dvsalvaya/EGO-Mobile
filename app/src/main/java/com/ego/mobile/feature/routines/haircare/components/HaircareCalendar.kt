package com.ego.mobile.feature.routines.haircare.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ego.mobile.R
import com.ego.mobile.domain.model.HaircareOccurrence
import com.ego.mobile.domain.model.HaircareOccurrenceStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HaircareCalendar(
    month: YearMonth,
    selectedDate: LocalDate,
    occurrences: List<HaircareOccurrence>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.forLanguageTag("pt-BR")
    val monthName = month.month.getDisplayName(TextStyle.FULL, locale)
        .replaceFirstChar { it.titlecase(locale) }
    Column(modifier = modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onPreviousMonth) {
                Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = "Mês anterior")
            }
            Text(
                "$monthName ${month.year}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            IconButton(onClick = onNextMonth) {
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = "Próximo mês")
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "T", "Q", "Q", "S", "S", "D").forEachIndexed { index, label ->
                Text(label, modifier = Modifier.weight(1f).semantics { contentDescription = listOf("Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado", "Domingo")[index] }, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val firstCell = month.atDay(1).dayOfWeek.value - 1
        val cells = ((firstCell + month.lengthOfMonth() + 6) / 7) * 7
        repeat(cells / 7) { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val dayNumber = week * 7 + weekday - firstCell + 1
                    if (dayNumber in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayNumber)
                        val isSelected = date == selectedDate
                        val dayOccurrences = occurrences.filter { it.scheduledDate == date.toString() }
                        val pending = dayOccurrences.count { it.status == HaircareOccurrenceStatus.PENDING || it.status == HaircareOccurrenceStatus.RESCHEDULED }
                        val completed = dayOccurrences.count { it.status == HaircareOccurrenceStatus.COMPLETED }
                        val skipped = dayOccurrences.count { it.status == HaircareOccurrenceStatus.SKIPPED }
                        val description = buildString {
                            append("${date.dayOfMonth} de $monthName de ${month.year}")
                            if (pending > 0) append(", $pending pendente${if (pending == 1) "" else "s"}")
                            if (completed > 0) append(", $completed concluída${if (completed == 1) "" else "s"}")
                            if (skipped > 0) append(", $skipped pulada${if (skipped == 1) "" else "s"}")
                        }
                        val colors = MaterialTheme.colorScheme
                        val dayColor = if (isSelected) colors.onPrimary else colors.onSurfaceVariant
                        val cellColor = when {
                            isSelected -> colors.primary
                            dayOccurrences.isNotEmpty() -> colors.surfaceVariant
                            else -> Color.Transparent
                        }
                        Column(
                            modifier = Modifier.weight(1f).aspectRatio(0.9f)
                                .selectable(selected = isSelected, onClick = { onSelectDate(date) })
                                .semantics { contentDescription = description }
                                .padding(2.dp)
                                .background(cellColor, MaterialTheme.shapes.medium),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("$dayNumber", style = MaterialTheme.typography.bodyMedium, color = dayColor)
                            if (dayOccurrences.isNotEmpty()) {
                                Text("${if (pending > 0) "•" else if (completed > 0) "✓" else "–"} ${dayOccurrences.size}", style = MaterialTheme.typography.labelSmall, color = dayColor)
                            }
                        }
                    } else {
                        Text("", modifier = Modifier.weight(1f).aspectRatio(0.9f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun HaircareWeek(
    selectedDate: LocalDate,
    occurrences: List<HaircareOccurrence>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val monday = selectedDate.with(DayOfWeek.MONDAY)
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        repeat(7) { offset ->
            val date = monday.plusDays(offset.toLong())
            val count = occurrences.count { it.scheduledDate == date.toString() }
            val selected = date == selectedDate
            val weekday = date.dayOfWeek.getDisplayName(TextStyle.SHORT, haircareLocale)
                .trimEnd('.').replaceFirstChar { it.titlecase(haircareLocale) }
            val fullDate = date.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.FULL).withLocale(haircareLocale))
            val countLabel = if (count == 1) "1 etapa" else "$count etapas"
            Column(
                modifier = Modifier.weight(1f)
                    .selectable(selected = selected, onClick = { onSelectDate(date) })
                    .semantics { contentDescription = "$fullDate, $countLabel" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(weekday, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    Modifier.size(40.dp).background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        CircleShape,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (count > 0) {
                    Spacer(Modifier.size(5.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                } else {
                    Spacer(Modifier.height(5.dp))
                }
            }
        }
    }
}
