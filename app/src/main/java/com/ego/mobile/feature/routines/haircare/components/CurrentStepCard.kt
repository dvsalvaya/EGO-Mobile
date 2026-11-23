package com.ego.mobile.feature.routines.haircare.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.HaircareOccurrence
import com.ego.mobile.domain.model.HaircareOccurrenceStatus
import com.ego.mobile.feature.routines.RoutineCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val haircareLocale = Locale.forLanguageTag("pt-BR")
private val shortDate = DateTimeFormatter.ofPattern("d MMM", haircareLocale)

internal val HaircareOccurrenceStatus.label: String
    get() = when (this) {
        HaircareOccurrenceStatus.COMPLETED -> "Concluída"
        HaircareOccurrenceStatus.RESCHEDULED -> "Reagendada"
        HaircareOccurrenceStatus.SKIPPED -> "Pulada"
        HaircareOccurrenceStatus.PENDING -> "Pendente"
    }

@Composable
internal fun CurrentStepCard(
    occurrence: HaircareOccurrence,
    today: LocalDate,
    onRecordExecution: () -> Unit,
    onDetails: () -> Unit,
) {
    val date = LocalDate.parse(occurrence.scheduledDate)
    val dateText = date.format(shortDate).trimEnd('.')
    val prefix = when (date) {
        today -> "Hoje"
        today.plusDays(1) -> "Amanhã"
        else -> "Prevista para"
    }
    RoutineCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(
                Modifier.fillMaxWidth().clickable(onClickLabel = "Ver detalhes da etapa", onClick = onDetails),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (prefix == "Prevista para") "$prefix $dateText" else "$prefix · $dateText",
                        Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        occurrence.status.label,
                        Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Text(occurrence.stepTitle, style = MaterialTheme.typography.titleLarge)
            }
            Button(onClick = onRecordExecution, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Registrar execução")
            }
        }
    }
}
