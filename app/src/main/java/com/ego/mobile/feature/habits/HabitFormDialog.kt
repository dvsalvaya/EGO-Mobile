package com.ego.mobile.feature.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.HabitFrequency
import java.time.DayOfWeek

private val week = DayOfWeek.values()
private val shortDays = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
private val fullDays = listOf("segunda-feira", "terça-feira", "quarta-feira", "quinta-feira", "sexta-feira", "sábado", "domingo")

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HabitFormDialog(
    initialName: String = "",
    initialDescription: String = "",
    initialFrequency: HabitFrequency = HabitFrequency.Daily,
    title: String = if (initialName.isBlank()) "Novo hábito" else "Editar hábito",
    onDismiss: () -> Unit,
    onSave: (name: String, description: String?, frequency: HabitFrequency) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var nameError by remember(initialName) { mutableStateOf<String?>(null) }
    var descriptionError by remember(initialDescription) { mutableStateOf<String?>(null) }
    var mode by remember(initialFrequency) { mutableStateOf(initialFrequency.mode()) }
    var count by remember(initialFrequency) { mutableStateOf((initialFrequency as? HabitFrequency.TimesPerWeek)?.count ?: 3) }
    var days by remember(initialFrequency) { mutableStateOf(initialFrequency.days()) }

    var showDescription by remember(initialDescription) { mutableStateOf(initialDescription.isNotEmpty()) }
    var dayError by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(value = name, onValueChange = { name = it; nameError = null },
                label = { Text("Nome") }, placeholder = { Text("Ex.: Beber 2 L de água") },
                isError = nameError != null, supportingText = nameError?.let { { Text(it) } },
                singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            Text("Frequência", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Todos os dias", "Dias da semana", "Vezes por semana").forEachIndexed { index, label ->
                    HabitChoice(label, mode == index, onClick = { mode = index; dayError = false })
                }
            }
            if (mode == 2) {
                Text("Meta semanal: $count vezes", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..7).forEach { value ->
                        HabitChoice(value.toString(), count == value, onClick = { count = value })
                    }
                }
            }
            if (mode != 0) {
                Text(if (mode == 1) "Dias da semana" else "Dias preferidos (opcional)",
                    style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEachIndexed { index, day ->
                        val selected = day in days
                        HabitChoice(shortDays[index], selected, onClick = {
                            days = if (selected) days - day else days + day
                            dayError = false
                        }, modifier = Modifier.semantics {
                            contentDescription = "${fullDays[index]}, ${if (selected) "selecionado" else "não selecionado"}"
                        })
                    }
                }
                if (dayError) Text("Escolha pelo menos um dia da semana.", color = MaterialTheme.colorScheme.error)
            }
            if (showDescription) {
                OutlinedTextField(value = description, onValueChange = { description = it; descriptionError = null },
                    label = { Text("Descrição (opcional)") }, isError = descriptionError != null,
                    supportingText = descriptionError?.let { { Text(it) } }, maxLines = 4,
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
            } else {
                TextButton(onClick = { showDescription = true }) { Text("Adicionar descrição") }
            }
            Button(onClick = {
                nameError = when {
                    name.isBlank() -> "Informe um nome."
                    name.trim().length > 80 -> "Use no máximo 80 caracteres."
                    else -> null
                }
                descriptionError = if (description.length > 250) "Use no máximo 250 caracteres." else null
                dayError = mode == 1 && days.isEmpty()
                if (nameError == null && descriptionError == null && !dayError) {
                    val frequency = when (mode) {
                        1 -> HabitFrequency.WeeklyDays(days)
                        2 -> HabitFrequency.TimesPerWeek(count, days)
                        else -> HabitFrequency.Daily
                    }
                    onSave(name.trim(), description.trim().ifEmpty { null }, frequency)
                }
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Salvar hábito") }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
        }
    }
}

@Composable
private fun HabitChoice(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(selected = selected, onClick = onClick, modifier = modifier, shape = CircleShape,
        color = if (selected) colors.primary else Color.Transparent,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline)) {
        Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 44.dp).padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun HabitFrequency.mode(): Int = when (this) {
    HabitFrequency.Daily -> 0
    is HabitFrequency.WeeklyDays -> 1
    is HabitFrequency.TimesPerWeek -> 2
}

private fun HabitFrequency.days(): Set<DayOfWeek> = when (this) {
    HabitFrequency.Daily -> emptySet()
    is HabitFrequency.WeeklyDays -> days
    is HabitFrequency.TimesPerWeek -> preferredDays
}
