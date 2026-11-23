package com.ego.mobile.feature.tasks.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.Task
import com.ego.mobile.feature.tasks.PRODUCT_ZONE
import com.ego.mobile.feature.tasks.TaskChoice
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormDialog(
    task: Task?,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String?, dueAt: Long?) -> Unit,
) {
    var title by remember(task) { mutableStateOf(task?.title.orEmpty()) }
    var description by remember(task) { mutableStateOf(task?.description.orEmpty()) }
    var showDescription by remember(task) { mutableStateOf(description.isNotEmpty()) }
    val original = task?.dueAt?.let { Instant.ofEpochMilli(it).atZone(PRODUCT_ZONE) }
    var dueDate by remember(task) { mutableStateOf(original?.toLocalDate()) }
    val initialTime = original?.toLocalTime()?.takeUnless { it == LocalTime.MIDNIGHT }?.format(hourMinute).orEmpty()
    var timeText by remember(task) { mutableStateOf(initialTime) }
    var showDatePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }
    var timeError by remember { mutableStateOf(false) }
    val descriptionError = description.length > 300
    val today = LocalDate.now(PRODUCT_ZONE)
    val tomorrow = today.plusDays(1)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (task == null) "Nova tarefa" else "Editar tarefa", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(value = title, onValueChange = { title = it; titleError = false },
                label = { Text("Título") }, placeholder = { Text("Ex.: Enviar relatório") }, singleLine = true,
                isError = titleError, supportingText = if (titleError) {{ Text("Informe um título de 1 a 100 caracteres.") }} else null,
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
            Text("Prazo (opcional)", style = MaterialTheme.typography.labelLarge)
            val customDate = dueDate?.takeUnless { it == today || it == tomorrow }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskChoice("Hoje", dueDate == today) { dueDate = today }
                TaskChoice("Amanhã", dueDate == tomorrow) { dueDate = tomorrow }
                TaskChoice(customDate?.format(DATE_FORMATTER) ?: "Escolher data", customDate != null) { showDatePicker = true }
            }
            if (dueDate != null) {
                TextButton(onClick = { dueDate = null; timeText = ""; timeError = false }) { Text("Remover prazo") }
            }
            OutlinedTextField(value = timeText, onValueChange = { timeText = it; timeError = false },
                enabled = dueDate != null, label = { Text("Horário (opcional)") }, placeholder = { Text("HH:mm") },
                singleLine = true, isError = timeError,
                supportingText = if (timeError) {{ Text("Informe um horário entre 00:00 e 23:59.") }} else null,
                shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            if (showDescription) {
                OutlinedTextField(value = description, onValueChange = { description = it },
                    label = { Text("Descrição (opcional)") }, maxLines = 4, isError = descriptionError,
                    supportingText = if (descriptionError) {{ Text("A descrição deve ter até 300 caracteres.") }} else null,
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
            } else {
                TextButton(onClick = { showDescription = true }) { Text("Adicionar descrição") }
            }
            Button(onClick = {
                titleError = title.trim().length !in 1..100
                val time = if (timeText.isBlank()) LocalTime.MIDNIGHT
                    else runCatching { LocalTime.parse(timeText.trim(), strictTime) }.getOrNull()
                timeError = dueDate != null && time == null
                if (!titleError && !descriptionError && !timeError) {
                    val dueAt = dueDate?.let { date ->
                        if (date == original?.toLocalDate() && timeText == initialTime) task?.dueAt
                        else toDueAt(date, time ?: LocalTime.MIDNIGHT)
                    }
                    onSave(title.trim(), description.trim().ifEmpty { null }, dueAt)
                }
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Salvar tarefa") }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
        }
    }

    if (showDatePicker) {
        TaskDatePickerDialog(initialDate = dueDate ?: today, onDismiss = { showDatePicker = false },
            onSelect = { dueDate = it; showDatePicker = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskDatePickerDialog(
    initialDate: LocalDate?,
    dialogTitle: String = "Selecionar prazo",
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onSelect(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = state.selectedDateMillis != null,
            ) {
                Text("Selecionar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    ) {
        Column {
            Text(dialogTitle, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            DatePicker(state = state)
        }
    }
}

internal fun toDueAt(date: LocalDate, time: LocalTime = LocalTime.MIDNIGHT): Long =
    date.atTime(time).atZone(PRODUCT_ZONE).toInstant().toEpochMilli()

internal fun toLocalDate(epochMillis: Long): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(PRODUCT_ZONE).toLocalDate()

private val strictTime = hourMinute.withResolverStyle(java.time.format.ResolverStyle.STRICT)
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy")
