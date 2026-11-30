package com.ego.mobile.feature.routines.workouts.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ego.mobile.R
import com.ego.mobile.domain.model.WorkoutSession
import com.ego.mobile.feature.routines.RoutineCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WorkoutHistoryView(
    completedSessions: List<WorkoutSession>,
    hasActiveSession: Boolean,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Text("Histórico", style = MaterialTheme.typography.titleMedium)

        Spacer(modifier = Modifier.height(12.dp))

        if (completedSessions.isEmpty()) {
            val actionLabel = if (hasActiveSession) "Voltar ao treino em andamento" else "Começar um treino"
            RoutineCard {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onStartWorkout).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_workouts), contentDescription = null, modifier = Modifier.size(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Nenhum treino concluído", style = MaterialTheme.typography.bodyMedium)
                        Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                completedSessions.forEach { session ->
                    HistoricalSessionItem(session = session)
                }
            }
        }
    }
}

@Composable
private fun HistoricalSessionItem(session: WorkoutSession) {
    RoutineCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workout_history_session_${session.id}")
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                Text(
                    text = formatDateTime(session.startedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            val durationFormatted = formatDuration(session.durationMillis())
            val exercisesCount = session.exercises.size
            val exerciseText = if (exercisesCount == 1) "1 exercício" else "$exercisesCount exercícios"

            Text(
                text = "Duração: $durationFormatted • $exerciseText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (session.exercises.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                session.exercises.forEach { exercise ->
                    Text(exercise.name, fontWeight = FontWeight.SemiBold)
                    exercise.sets.forEachIndexed { index, row ->
                        val load = row.weightKg?.let { " · ${it.toString().removeSuffix(".0").replace('.', ',')} kg" }.orEmpty()
                        Text("Série ${index + 1} · ${row.reps} reps$load", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun formatDateTime(epochMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.getDefault())
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}
