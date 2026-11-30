package com.ego.mobile.feature.routines.haircare

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.HaircareOccurrence
import com.ego.mobile.R
import com.ego.mobile.domain.model.HaircareOccurrenceStatus
import com.ego.mobile.domain.model.HaircarePresetStep
import com.ego.mobile.domain.model.HaircareStepType
import com.ego.mobile.domain.model.HaircareRoutineSource
import com.ego.mobile.feature.routines.RoutineHeading
import com.ego.mobile.feature.routines.haircare.components.HaircareWeek
import com.ego.mobile.feature.routines.haircare.components.haircareLocale
import com.ego.mobile.feature.routines.haircare.components.label
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import com.ego.mobile.feature.routines.haircare.components.CurrentStepCard
import com.ego.mobile.feature.routines.haircare.components.HaircareHistoryList
import com.ego.mobile.feature.routines.haircare.components.RescheduleStepDialog
import com.ego.mobile.feature.routines.haircare.components.HaircareCalendar
import com.ego.mobile.feature.common.EmptyState as CommonEmptyState
import com.ego.mobile.widget.WidgetRequest
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun HaircareScreen(
    viewModel: HaircareViewModel = rememberHaircareViewModel(),
    request: WidgetRequest? = null,
    consumed: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var reschedulingStepId by remember { mutableStateOf<Long?>(null) }
    var reschedulingDate by remember { mutableStateOf<String?>(null) }
    var showCustomRoutineDialog by remember { mutableStateOf(false) }

    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    val state = uiState as? HaircareUiState.ActiveRoutine
    val selected = state?.let { (it.upcomingSteps + it.history + listOfNotNull(it.currentStep)).find { step -> step.id == selectedId } }
    LaunchedEffect(request, uiState is HaircareUiState.Loading) {
        if (request != null && uiState !is HaircareUiState.Loading) {
            reschedulingStepId = null
            showCustomRoutineDialog = false
            selectedId = request.id.takeIf { request.date == LocalDate.now(com.ego.mobile.domain.model.habitZone) &&
                state?.let { s -> (s.upcomingSteps + s.history + listOfNotNull(s.currentStep)).any { it.id == request.id && it.scheduledDate == request.date.toString() } } == true }
            consumed()
        }
    }
    if (selected != null) {
        AlertDialog(onDismissRequest = { selectedId = null }, title = { Text(selected.stepTitle) },
            text = { Text("${selected.stepType.displayName} · ${selected.scheduledDate}") },
            confirmButton = {
                if (selected.status != HaircareOccurrenceStatus.COMPLETED) TextButton(onClick = {
                    selectedId = null
                    viewModel.recordExecution(selected.id)
                }) { Text("Concluir etapa") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { selectedId = null }) { Text("Fechar") }
                    if (selected.status != HaircareOccurrenceStatus.COMPLETED) TextButton(onClick = {
                        selectedId = null
                        reschedulingStepId = selected.id
                        reschedulingDate = selected.scheduledDate
                    }) { Text("Reagendar") }
                }
            })
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                HaircareEvent.RoutineCreated -> snackbarHostState.showSnackbar("Rotina salva.")
            }
        }
    }
    LaunchedEffect(uiState) {
        val message = when (val state = uiState) {
            is HaircareUiState.ActiveRoutine -> state.errorMessage
            is HaircareUiState.NoRoutineConfigured -> state.errorMessage
            is HaircareUiState.Error -> state.message
            HaircareUiState.Loading -> null
        }
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            when (val state = uiState) {
                is HaircareUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is HaircareUiState.NoRoutineConfigured -> {
                    NoRoutineScreen(
                        onSelectPreset = { viewModel.adoptStandardPreset() },
                        onCreateCustom = { showCustomRoutineDialog = true },
                    )
                }
                is HaircareUiState.ActiveRoutine -> {
                    ActiveRoutineScreen(
                        state = state,
                        onRecordExecution = { id -> viewModel.recordExecution(id) },
                        onReschedule = { step ->
                            reschedulingStepId = step.id
                            reschedulingDate = step.scheduledDate
                        },
                        onPreviousMonth = { viewModel.showPreviousMonth() },
                        onNextMonth = { viewModel.showNextMonth() },
                        onSelectDate = { date -> viewModel.selectDate(date) },
                        onShowDetails = { selectedId = it },
                    )
                }
                is HaircareUiState.Error -> {
                    Text(
                        text = state.message,
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    val stepId = reschedulingStepId
    val initialDate = reschedulingDate
    if (stepId != null && initialDate != null) {
        RescheduleStepDialog(
            initialDate = initialDate,
            today = (uiState as? HaircareUiState.ActiveRoutine)?.today
                ?: LocalDate.now(ZoneId.of("America/Sao_Paulo")),
            onDismiss = {
                reschedulingStepId = null
                reschedulingDate = null
            },
            onConfirm = { newDate ->
                viewModel.rescheduleStep(stepId, newDate)
                reschedulingStepId = null
                reschedulingDate = null
            },
        )
    }

    if (showCustomRoutineDialog) {
        CustomRoutineDialog(
            onDismiss = { showCustomRoutineDialog = false },
            onCreate = { name, steps ->
                viewModel.createCustomRoutine(name, steps)
                showCustomRoutineDialog = false
            },
        )
    }
}

@Composable
private fun NoRoutineScreen(
    onSelectPreset: (HaircareRoutineSource) -> Unit,
    onCreateCustom: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RoutineHeading("Cabelo")
        CommonEmptyState(
            title = "Crie seu cronograma",
            icon = { Icon(painterResource(R.drawable.ic_haircare), contentDescription = null) },
            isCard = true,
            message = "O cronograma pronto inclui hidratação, nutrição e reconstrução.",
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onSelectPreset(HaircareRoutineSource.PRESET) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Usar cronograma de 4 semanas")
        }
        OutlinedButton(
            onClick = onCreateCustom,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Montar minha rotina")
        }
    }
}

@Composable
private fun ActiveRoutineScreen(
    state: HaircareUiState.ActiveRoutine,
    onRecordExecution: (Long) -> Unit,
    onReschedule: (HaircareOccurrence) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onShowDetails: (Long) -> Unit,
) {
    var showMonth by rememberSaveable(state.routine.id) { mutableStateOf(false) }
    var detailsDate by rememberSaveable(state.routine.id) { mutableStateOf<String?>(null) }
    var showRoutineDetails by rememberSaveable(state.routine.id) { mutableStateOf(false) }
    var showAllUpcoming by rememberSaveable(state.routine.id) { mutableStateOf(false) }

    val openDay = { date: LocalDate ->
        onSelectDate(date)
        detailsDate = date.toString()
    }

    val upcoming = state.upcomingSteps
        .filter { it.scheduledDate >= state.today.toString() }
        .groupBy { it.scheduledDate }
        .toList()
        .sortedBy { it.first }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("haircare_active_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoutineHeading("Cabelo", state.routine.name, Modifier.weight(1f))
                TextButton(onClick = { showRoutineDetails = true }) { Text("Detalhes") }
            }
        }
        item {
            val current = state.currentStep
            if (current != null) CurrentStepCard(
                occurrence = current,
                today = state.today,
                onRecordExecution = { onRecordExecution(current.id) },
                onDetails = { onShowDetails(current.id) },
            ) else Text("Sem etapas pendentes.", Modifier.padding(horizontal = 8.dp))
        }
        item {
            TextButton(onClick = { showMonth = !showMonth }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showMonth) "Ver semana" else "Ver mês")
            }
            if (showMonth) {
                HaircareCalendar(
                    month = state.selectedMonth,
                    occurrences = state.occurrences,
                    selectedDate = state.selectedDate,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onSelectDate = openDay,
                )
            } else {
                val monday = state.selectedDate.with(DayOfWeek.MONDAY)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onSelectDate(state.selectedDate.minusWeeks(1)) }) {
                        Icon(painterResource(R.drawable.ic_chevron_left), "Semana anterior")
                    }
                    Text("Semana de ${monday.dayOfMonth}/${monday.monthValue}", Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { onSelectDate(state.selectedDate.plusWeeks(1)) }) {
                        Icon(painterResource(R.drawable.ic_chevron_right), "Próxima semana")
                    }
                }
                HaircareWeek(
                    occurrences = state.occurrences,
                    selectedDate = state.selectedDate,
                    onSelectDate = openDay,
                )
            }
        }
        if (upcoming.isNotEmpty()) {
            item { Text("Próximas etapas", Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.titleMedium) }
            items(if (showAllUpcoming) upcoming else upcoming.take(3), key = { it.first }) { (date, steps) ->
                val day = LocalDate.parse(date)
                val weekday = day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, haircareLocale)
                    .trimEnd('.').replaceFirstChar { it.titlecase(haircareLocale) }
                Column(Modifier.padding(horizontal = 8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().clickable(onClickLabel = "Ver etapas do dia") { openDay(day) }
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text("$weekday ${day.dayOfMonth}/${day.monthValue}", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(steps.joinToString(" · ") { it.stepTitle }, style = MaterialTheme.typography.bodyLarge)
                        }
                        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
                    }
                }
            }
            if (upcoming.size > 3) {
                item {
                    TextButton(onClick = { showAllUpcoming = !showAllUpcoming }, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(if (showAllUpcoming) "Ver menos etapas" else "Ver todas as etapas")
                    }
                }
            }
        }
        HaircareHistoryList(state.history)
    }
    if (showRoutineDetails) {
        AlertDialog(
            onDismissRequest = { showRoutineDetails = false },
            title = { Text(state.routine.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.routine.description?.let { Text(it) }
                    val completed = state.occurrences.count { it.status == HaircareOccurrenceStatus.COMPLETED }
                    Text("$completed de ${state.occurrences.size} etapas concluídas")
                }
            },
            confirmButton = { TextButton(onClick = { showRoutineDetails = false }) { Text("Fechar") } },
        )
    }
    detailsDate?.let { date ->
        val steps = state.occurrences.filter { it.scheduledDate == date }
        val day = LocalDate.parse(date)
        AlertDialog(
            onDismissRequest = { detailsDate = null },
            title = { Text("Etapas de ${day.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (steps.isEmpty()) Text("Nenhuma etapa neste dia.")
                    steps.forEach { step ->
                        Text(step.stepTitle, style = MaterialTheme.typography.titleMedium)
                        Text("${step.stepType.displayName} · ${step.status.label}", style = MaterialTheme.typography.bodyMedium)
                        step.notes?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        if (step.status == HaircareOccurrenceStatus.PENDING || step.status == HaircareOccurrenceStatus.RESCHEDULED) {
                            TextButton(onClick = { onRecordExecution(step.id); detailsDate = null }) { Text("Concluir etapa") }
                            TextButton(onClick = { detailsDate = null; onReschedule(step) }) { Text("Reagendar") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { detailsDate = null }) { Text("Fechar") } },
        )
    }
}

@Composable
private fun CustomRoutineDialog(
    onDismiss: () -> Unit,
    onCreate: (String, List<HaircarePresetStep>) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var interval by remember { mutableStateOf("2") }
    var steps by remember { mutableStateOf(listOf(HaircareStepType.HIDRATACAO)) }
    val intervalDays = interval.toIntOrNull()
    val canCreate = name.isNotBlank() && intervalDays != null && intervalDays > 0 && steps.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova rotina") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da rotina") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = interval,
                    onValueChange = { interval = it.filter(Char::isDigit) },
                    label = { Text("Dias entre etapas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                steps.forEachIndexed { index, stepType ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StepTypeSelector(
                            selected = stepType,
                            onSelect = { selected ->
                                steps = steps.toMutableList().also { it[index] = selected }
                            },
                        )
                        TextButton(
                            enabled = steps.size > 1,
                            onClick = { steps = steps.filterIndexed { stepIndex, _ -> stepIndex != index } },
                        ) {
                            Text("Remover")
                        }
                    }
                }
                TextButton(
                    onClick = { steps = steps + HaircareStepType.HIDRATACAO },
                ) {
                    Text("Adicionar etapa")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canCreate,
                onClick = {
                    val days = intervalDays ?: return@Button
                    onCreate(
                        name.trim(),
                        steps.mapIndexed { index, type ->
                            HaircarePresetStep(
                                stepType = type,
                                stepTitle = type.displayName,
                                dayOffset = index * days,
                            )
                        },
                    )
                },
            ) {
                Text("Criar rotina")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}

@Composable
private fun StepTypeSelector(
    selected: HaircareStepType,
    onSelect: (HaircareStepType) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        TextButton(onClick = { expanded = true }) {
            Text(selected.displayName)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            HaircareStepType.entries.forEach { stepType ->
                DropdownMenuItem(
                    text = { Text(stepType.displayName) },
                    onClick = {
                        onSelect(stepType)
                        expanded = false
                    },
                )
            }
        }
    }
}
