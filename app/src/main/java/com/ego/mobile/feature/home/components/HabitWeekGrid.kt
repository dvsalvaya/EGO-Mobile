package com.ego.mobile.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.unit.sp
import com.ego.mobile.core.ui.theme.EgoColors
import com.ego.mobile.domain.model.HabitDayGrid
import com.ego.mobile.domain.model.HabitGridBand
import com.ego.mobile.domain.model.HabitGridDay
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitWeekGrid(grid: HabitDayGrid, onOpenHistory: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall
    val markerSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = labelStyle.fontSize)
    val today = grid.days.last()
    val monday = today.date.with(DayOfWeek.MONDAY)
    val week = (0L..6L).map { offset ->
        val date = monday.plusDays(offset)
        date to grid.days.find { it.date == date }
    }
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sua semana", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onOpenHistory) { Text("Ver histórico") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for ((date, day) in week) {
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
                    val cell = Modifier.width(32.dp).height(44.dp)
                    if (day == null) {
                        Box(cell.border(1.dp, colors.outline, shape))
                    } else {
                        val outline = if (day.isToday) Modifier.border(2.dp, colors.primary, shape) else Modifier
                        Box(cell.then(outline).clip(shape).background(colors.surfaceVariant)) {
                            val fill = if (day.band == HabitGridBand.MISSED) 1f else day.completionRate?.toFloat() ?: 0f
                            val color = when {
                                day.isToday -> colors.primary
                                day.band == HabitGridBand.MISSED -> colors.errorContainer
                                day.band == HabitGridBand.LOW -> EgoColors.HabitGrid.lowProgress
                                day.band == HabitGridBand.PARTIAL -> EgoColors.HabitGrid.mediumProgress
                                else -> EgoColors.HabitGrid.fullProgress
                            }
                            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(fill).background(color))
                        }
                    }
                    Text(
                        day.visualMarker(),
                        style = labelStyle,
                        color = colors.onSurface,
                        maxLines = 1,
                        autoSize = markerSize,
                    )
                    Text(label, style = labelStyle, color = colors.onSurfaceVariant)
                }
            }
        }
        FlowRow(
            modifier = Modifier.padding(top = 8.dp).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val legendColor = colors.onSurfaceVariant
            if (week.any { (_, day) -> day != null && day.predicted == 0 && day.completed == 0 }) {
                Text("$NO_PREDICTION_MARKER Sem previsão", style = labelStyle, color = legendColor)
            }
            if (week.any { (_, day) -> day != null && day.predicted == 0 && day.completed > 0 }) {
                Text("$UNPLANNED_COMPLETION_MARKER Conclusão sem previsão", style = labelStyle, color = legendColor)
            }
            if (week.any { (_, day) -> day == null }) {
                Text("$FUTURE_MARKER Dia futuro", style = labelStyle, color = legendColor)
            }
            if (today.isInProgress) {
                Text("Hoje em andamento", style = labelStyle, color = legendColor)
            }
        }
    }
}

private const val NO_PREDICTION_MARKER = "—"
private const val UNPLANNED_COMPLETION_MARKER = "+"
private const val FUTURE_MARKER = "···"

private fun HabitGridDay?.visualMarker(): String {
    if (this == null) return FUTURE_MARKER
    if (predicted == 0) return if (completed > 0) UNPLANNED_COMPLETION_MARKER else NO_PREDICTION_MARKER

    val percentage = minOf(completed, predicted) * 100L / predicted
    return if (percentage == 0L && completed > 0) "<1%" else "$percentage%"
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
