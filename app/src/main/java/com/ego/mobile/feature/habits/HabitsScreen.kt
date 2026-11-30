package com.ego.mobile.feature.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ego.mobile.R
import com.ego.mobile.core.ui.theme.EgoColors
import com.ego.mobile.domain.model.Habit
import com.ego.mobile.domain.model.HabitFrequency
import com.ego.mobile.domain.model.HabitProgress
import com.ego.mobile.domain.model.HabitStatus
import com.ego.mobile.feature.common.EmptyState
import com.ego.mobile.widget.WidgetRequest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HabitsScreen(
    viewModel: HabitsViewModel = rememberHabitsViewModel(),
    request: WidgetRequest? = null,
    consumed: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    var isDialogOpen by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var archivingHabit by remember { mutableStateOf<Habit?>(null) }
    var pendingFrequencyChange by remember { mutableStateOf<PendingHabitEdit?>(null) }
    var detailHabit by remember { mutableStateOf<Habit?>(null) }
    var dateHabit by remember { mutableStateOf<Habit?>(null) }
    val datePickerState = androidx.compose.material3.rememberDatePickerState()
    val showEmptyState = !uiState.isLoading && uiState.isEmpty && uiState.errorMessage == null

    LaunchedEffect(request, uiState.isLoading) {
        if (request != null && !uiState.isLoading) {
            isDialogOpen = false
            editingHabit = null
            archivingHabit = null
            dateHabit = null
            pendingFrequencyChange = null
            detailHabit = uiState.activeHabits.find { it.id == request.id && request.date == java.time.LocalDate.now(com.ego.mobile.domain.model.habitZone) }
            consumed()
        }
    }

    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = colors.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (!showEmptyState) {
                FloatingActionButton(onClick = { isDialogOpen = true }, containerColor = colors.primary,
                    contentColor = colors.onPrimary) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = "Novo hábito")
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            val activeProgress = uiState.activeHabits.mapNotNull { uiState.progressByHabitId[it.id] }
            Column(Modifier.padding(top = 20.dp, bottom = 8.dp)) {
                if (activeProgress.isNotEmpty()) {
                    val completed = activeProgress.count { it.completedToday }
                    val eligible = activeProgress.count { it.completedToday || it.canCompleteToday }
                    Text("$completed de $eligible concluídos hoje", color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium)
                }
                Text("Hábitos", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
            }
            uiState.errorMessage?.let { message ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(message, color = colors.error)
                    if (uiState.isLoadError) {
                        TextButton(onClick = viewModel::retryLoading) { Text("Tentar novamente") }
                    }
                }
            }
            when {
                uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                showEmptyState -> EmptyState(
                    title = "Nenhum hábito ainda",
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                    isCard = true,
                    icon = { Icon(painterResource(R.drawable.ic_habits), contentDescription = null) },
                    actionLabel = "Adicionar hábito",
                    onActionClick = { isDialogOpen = true },
                )
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (uiState.activeHabits.isNotEmpty()) {
                        item { HabitSection("ATIVOS") }
                        items(uiState.activeHabits, key = { it.id }) { habit ->
                            val progress = uiState.progressByHabitId.getValue(habit.id)
                            ActiveHabitRow(habit, progress, uiState.weeksByHabitId.getValue(habit.id),
                                onDetails = { detailHabit = habit },
                                onToggle = {
                                    if (progress.completedToday) viewModel.onUndoCompletion(habit.id)
                                    else viewModel.onQuickComplete(habit.id)
                                })
                        }
                    }
                    if (uiState.pausedHabits.isNotEmpty()) {
                        item { HabitSection("PAUSADOS") }
                        items(uiState.pausedHabits, key = { it.id }) { habit ->
                            Surface(onClick = { detailHabit = habit }, shape = MaterialTheme.shapes.large,
                                color = colors.surfaceContainer, border = BorderStroke(1.dp, colors.outlineVariant)) {
                                Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 16.dp, end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(habit.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${formatFrequency(habit.frequency)} · Pausado",
                                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                    }
                                    TextButton(onClick = { viewModel.onResumeHabit(habit.id) }) { Text("Retomar") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isDialogOpen) {
        HabitFormDialog(
            initialName = editingHabit?.name.orEmpty(),
            initialDescription = editingHabit?.description.orEmpty(),
            initialFrequency = editingHabit?.frequency ?: HabitFrequency.Daily,
            title = if (editingHabit == null) "Novo hábito" else "Editar hábito",
            onDismiss = { isDialogOpen = false; editingHabit = null },
            onSave = { name, description, frequency ->
                val current = editingHabit
                if (current == null) viewModel.onCreateHabit(name, description, frequency)
                else if (current.frequency != frequency) {
                    pendingFrequencyChange = PendingHabitEdit(current, name, description, frequency)
                } else {
                    viewModel.onUpdateHabitDetails(current.id, name, description, frequency)
                }
                isDialogOpen = false
                editingHabit = null
            },
        )
    }

    pendingFrequencyChange?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingFrequencyChange = null },
            title = { Text("Alterar frequência?") },
            text = { Text("A nova frequência vale a partir de hoje. O que você já registrou fica no histórico.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.onUpdateHabitDetails(pending.habit.id, pending.name, pending.description, pending.frequency)
                    pendingFrequencyChange = null
                }) { Text("Alterar frequência") }
            },
            dismissButton = { OutlinedButton(onClick = { pendingFrequencyChange = null }) { Text("Cancelar") } },
        )
    }

    archivingHabit?.let { habit ->
        AlertDialog(
            onDismissRequest = { archivingHabit = null },
            title = { Text("Arquivar hábito?") },
            text = { Text("O histórico de \"${habit.name}\" será mantido, mas ele sairá do painel diário.") },
            confirmButton = {
                Button(onClick = { viewModel.onArchiveHabit(habit.id); archivingHabit = null }) { Text("Arquivar") }
            },
            dismissButton = { OutlinedButton(onClick = { archivingHabit = null }) { Text("Cancelar") } },
        )
    }

    detailHabit?.let { habit ->
        ModalBottomSheet(onDismissRequest = { detailHabit = null }, containerColor = MaterialTheme.colorScheme.surface, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(habit.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                habit.description?.takeIf(String::isNotBlank)?.let { Text(it) }
                Text("Frequência: ${formatFrequency(habit.frequency)}", style = MaterialTheme.typography.bodyMedium)
                uiState.progressByHabitId[habit.id]?.let { progress ->
                    Text("Concluídos nesta semana: ${progress.completedThisWeek}", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { detailHabit = null; editingHabit = habit; isDialogOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Editar hábito")
                }
                if (habit.status == HabitStatus.ACTIVE) {
                    OutlinedButton(onClick = { viewModel.onPauseHabit(habit.id); detailHabit = null }, modifier = Modifier.fillMaxWidth()) { Text("Pausar hábito") }
                } else {
                    Button(onClick = { viewModel.onResumeHabit(habit.id); detailHabit = null }, modifier = Modifier.fillMaxWidth()) { Text("Retomar hábito") }
                }
                OutlinedButton(onClick = { detailHabit = null; dateHabit = habit }, modifier = Modifier.fillMaxWidth()) { Text("Registrar em outra data") }
                OutlinedButton(onClick = { detailHabit = null; archivingHabit = habit }, modifier = Modifier.fillMaxWidth()) { Text("Arquivar") }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    dateHabit?.let { habit ->
        DatePickerDialog(
            onDismissRequest = { dateHabit = null },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.onCompleteAt(habit.id, Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    dateHabit = null
                }) { Text("Registrar") }
            },
            dismissButton = { TextButton(onClick = { dateHabit = null }) { Text("Cancelar") } },
        ) { DatePicker(state = datePickerState) }
    }
}

private data class PendingHabitEdit(
    val habit: Habit,
    val name: String,
    val description: String?,
    val frequency: HabitFrequency,
)

@Composable
private fun HabitSection(title: String) {
    Text(title, modifier = Modifier.padding(top = 6.dp).semantics { heading() },
        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ActiveHabitRow(
    habit: Habit, progress: HabitProgress, week: HabitWeek, onDetails: () -> Unit, onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val target = progress.weeklyTarget
    val summary = if (target != null) "${progress.completedThisWeek} de $target na semana"
        else "${week.elapsedDays.count { it.completed }} de ${week.elapsedDays.size} dias"
    Surface(onClick = onDetails, shape = MaterialTheme.shapes.large, color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(habit.name, style = MaterialTheme.typography.titleMedium)
                    Text("${formatFrequency(habit.frequency)} · $summary", style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant)
                }
                val done = progress.completedToday
                val action = if (done) "Desfazer conclusão" else "Concluir hábito"
                Box(Modifier.size(48.dp).clip(CircleShape).toggleable(value = done,
                    enabled = done || progress.canCompleteToday, role = Role.Checkbox, onValueChange = { onToggle() })
                    .semantics { contentDescription = "$action: ${habit.name}" }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(22.dp).then(if (done) Modifier.background(colors.primary, CircleShape)
                        else Modifier.border(2.dp, if (progress.canCompleteToday) colors.outline else colors.outlineVariant, CircleShape)))
                }
            }
            Spacer(Modifier.height(8.dp))
            HabitWeekStrip(week)
        }
    }
}

@Composable
private fun HabitWeekStrip(week: HabitWeek) {
    val colors = MaterialTheme.colorScheme
    val description = week.days.joinToString(", ") { day ->
        val state = when {
            day.completed -> "concluído"
            day.missedOn(week.today) -> "perdido"
            day.date == week.today && day.expected -> "pendente hoje"
            day.expected -> "previsto"
            else -> "sem previsão"
        }
        "${day.date.dayOfWeek.getDisplayName(TextStyle.FULL, portuguese)}: $state"
    }
    Row(Modifier.fillMaxWidth().semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        week.days.forEach { day ->
            val tint = when {
                day.completed -> EgoColors.HabitGrid.fullProgress
                day.missedOn(week.today) -> colors.errorContainer
                day.date == week.today -> colors.primary
                else -> colors.surfaceVariant
            }
            Spacer(Modifier.weight(1f).height(8.dp).background(tint, CircleShape))
        }
    }
}

private val portuguese = Locale.forLanguageTag("pt-BR")

private fun formatFrequency(frequency: HabitFrequency): String = when (frequency) {
    HabitFrequency.Daily -> "Todos os dias"
    is HabitFrequency.WeeklyDays -> frequency.days.sorted().joinToString(", ") {
        it.getDisplayName(TextStyle.SHORT, portuguese).trimEnd('.')
    }
    is HabitFrequency.TimesPerWeek -> "${frequency.count}x por semana"
}
