package com.ego.mobile.feature.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.ActivityType
import com.ego.mobile.domain.model.HomeSummary

@Composable
internal fun DailyProgressCard(
    done: Int,
    remaining: Int,
    next: HomeSummary.ActiveRoutine?,
    onContinue: (ActivityType) -> Unit,
    onCreateTask: () -> Unit,
    onCreateHabit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val total = done + remaining
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (total == 0 && next == null) {
                Text("Nenhuma atividade para hoje.", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onCreateTask, modifier = Modifier.fillMaxWidth()) { Text("Adicionar tarefa") }
                OutlinedButton(onClick = onCreateHabit, modifier = Modifier.fillMaxWidth()) { Text("Adicionar hábito") }
            }
            if (total > 0) Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(96.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { done.toFloat() / total },
                        modifier = Modifier.size(88.dp),
                        color = colors.primary,
                        trackColor = colors.surfaceVariant,
                        strokeWidth = 8.dp,
                        gapSize = 0.dp,
                    )
                    Text("$done/$total", style = MaterialTheme.typography.titleLarge)
                }
                Column {
                    Text(
                        "$done de $total feitos hoje",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val message = when (remaining) {
                        0 -> "Tudo concluído por hoje."
                        1 -> "Falta 1 atividade."
                        else -> "Faltam $remaining atividades."
                    }
                    Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            if (next != null) {
                if (total > 0) HorizontalDivider(color = colors.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val haircare = next.type == ActivityType.HAIRCARE
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (haircare) "Próxima · Cabelo" else next.subtitle ?: "Treino",
                            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant,
                        )
                        Text(next.displayTitle(), style = MaterialTheme.typography.titleMedium)
                    }
                    Button(onClick = { onContinue(next.type) }) {
                        Text(if (haircare) "Ver etapa" else "Continuar treino")
                    }
                }
            }
        }
    }
}

internal fun HomeSummary.ActiveRoutine.displayTitle(): String =
    if (type == ActivityType.HAIRCARE) subtitle?.substringBeforeLast(" · ") ?: title else title
