package com.ego.mobile.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ego.mobile.R
import com.ego.mobile.domain.model.HabitPeriod
import com.ego.mobile.domain.model.habitZone
import com.ego.mobile.feature.common.EmptyState
import com.ego.mobile.feature.history.components.HabitRecordDialog
import com.ego.mobile.feature.history.components.HistoryFilterChips
import com.ego.mobile.feature.history.components.HistoryTimelineItem
import com.ego.mobile.feature.history.components.recordDay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = rememberHistoryViewModel(),
    onBack: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()

    var selectedRecord by rememberSaveable { mutableStateOf<String?>(null) }
    val groups = remember(uiState.items, uiState.selectedFilter) {
        uiState.visibleItems.groupBy { it.recordDay }.toSortedMap(reverseOrder())
    }

    Scaffold(
        containerColor = Color.Transparent,
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
        ) {
            Row(
                Modifier.padding(start = 16.dp, top = 20.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Box(
                        Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ic_chevron_left), "Voltar", Modifier.size(20.dp))
                    }
                }
                Column {
                    Text("Seu registro", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Histórico", style = MaterialTheme.typography.headlineLarge)
                }
            }
            HistoryFilterChips(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = viewModel::setFilter,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                when {
                    uiState.isLoading -> Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                    uiState.errorMessage != null && groups.isEmpty() -> Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        uiState.errorMessage?.let { message ->
                            Text(message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    groups.isEmpty() -> EmptyState(
                        title = if (uiState.items.isEmpty()) "Nenhuma atividade registrada." else "Nenhuma atividade encontrada",
                        message = if (uiState.items.isEmpty()) "As atividades registradas aparecerão aqui."
                        else "Experimente selecionar outro filtro para ver atividades.",
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        actionLabel = null,
                        onActionClick = null,
                    )
                    else -> Column(modifier = Modifier.fillMaxSize()) {
                        uiState.errorMessage?.let { message ->
                            Text(
                                text = message,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val today = LocalDate.now(habitZone)
                            for ((date, entries) in groups) {
                                item(key = "day-$date") {
                                    Text(
                                        sectionLabel(date, today), style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                items(entries) { item ->
                                    HistoryTimelineItem(
                                        item = item,
                                        workoutMinutes = uiState.workoutMinutesByEnd[item.occurredAt],
                                        onOpenPeriod = { selectedRecord = it.recordKey },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    val selected = selectedRecord?.let { key -> uiState.items.find { it.habitPeriod?.recordKey == key } }
    selected?.habitPeriod?.let { period ->
        HabitRecordDialog(selected.title, period, viewModel::correctOccurrence) { selectedRecord = null }
    }
}

private val HabitPeriod.recordKey get() = "$habitId/$start/$weeklyTarget"
private val locale = Locale.forLanguageTag("pt-BR")
private val monthDay = DateTimeFormatter.ofPattern("d MMM", locale)
private val fullDate = DateTimeFormatter.ofPattern("d MMM yyyy", locale)

private fun sectionLabel(date: LocalDate, today: LocalDate): String {
    val prefix = when (date) {
        today -> "Hoje, "
        today.minusDays(1) -> "Ontem, "
        else -> ""
    }
    val formatter = if (date.year == today.year) monthDay else fullDate
    return (prefix + date.format(formatter).replace(".", "")).uppercase(locale)
}
