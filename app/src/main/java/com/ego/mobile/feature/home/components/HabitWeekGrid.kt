package com.ego.mobile.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.ego.mobile.core.ui.theme.EgoColors
import com.ego.mobile.domain.model.HabitDayGrid
import com.ego.mobile.domain.model.HabitGridBand
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HabitWeekGrid(grid: HabitDayGrid, onOpenHistory: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sua semana", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onOpenHistory) { Text("Ver histórico") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val today = grid.days.last().date
            val monday = today.with(DayOfWeek.MONDAY)
            for (offset in 0L..6L) {
                val date = monday.plusDays(offset)
                val day = grid.days.find { it.date == date }
                val label = date.format(DAY).trimEnd('.').replaceFirstChar { it.uppercase() }
                val description = when {
                    day == null -> "Dia futuro"
                    day.isInProgress -> "Em andamento"
                    else -> day.band.accessibleName
                }
                Column(
                    Modifier.weight(1f).clearAndSetSemantics {
                        contentDescription = if (day == null) "${date.format(DATE)}, dia futuro" else
                            "${date.format(DATE)}: ${day.completed} de ${day.predicted} hábitos concluídos, $description"
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val shape = RoundedCornerShape(10.dp)
                    val outline = if (day?.isToday == true) Modifier.border(2.dp, colors.primary, shape) else Modifier
                    Box(Modifier.width(32.dp).height(44.dp).then(outline).clip(shape).background(colors.surfaceVariant)) {
                        val fill = when {
                            day == null -> 0f
                            day.predicted == 0 && day.completed > 0 -> 1f
                            day.band == HabitGridBand.MISSED -> 1f
                            else -> day.completionRate?.toFloat() ?: 0f
                        }
                        val color = when {
                            day == null -> colors.surfaceVariant
                            day.isToday -> colors.primary
                            day.band == HabitGridBand.MISSED -> colors.errorContainer
                            day.band == HabitGridBand.LOW -> EgoColors.HabitGrid.lowProgress
                            day.band == HabitGridBand.PARTIAL -> EgoColors.HabitGrid.mediumProgress
                            else -> EgoColors.HabitGrid.fullProgress
                        }
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(fill).background(color))
                    }
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

private val locale = Locale.forLanguageTag("pt-BR")
private val DATE = DateTimeFormatter.ofPattern("d 'de' MMMM", locale)
private val DAY = DateTimeFormatter.ofPattern("EEE", locale)

private val HabitGridBand.accessibleName: String
    get() = when (this) {
        HabitGridBand.NO_PREDICTION -> "Sem previsão"
        HabitGridBand.IN_PROGRESS -> "Em andamento"
        HabitGridBand.MISSED -> "Nenhum concluído"
        HabitGridBand.LOW -> "Abaixo de 50 por cento"
        HabitGridBand.PARTIAL -> "Parcialmente concluído"
        HabitGridBand.COMPLETE -> "Tudo concluído"
    }
