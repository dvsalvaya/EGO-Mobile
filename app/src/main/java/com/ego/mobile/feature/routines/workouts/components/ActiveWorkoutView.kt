package com.ego.mobile.feature.routines.workouts.components

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.WorkoutExercise
import com.ego.mobile.domain.model.WorkoutSession
import com.ego.mobile.domain.model.WorkoutSessionStatus
import com.ego.mobile.feature.common.EmptyState
import com.ego.mobile.domain.model.SetChange
import com.ego.mobile.domain.model.WorkoutSet
import com.ego.mobile.domain.model.initialReps
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.border
import java.math.BigDecimal

private val Mint = Color(0xff6ce4ba)

@Composable
fun ActiveWorkoutView(
    session: WorkoutSession,
    elapsedTimeMillis: Long,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onComplete: () -> Unit,
    onDiscard: () -> Unit,
    onChange: (Long, SetChange) -> Unit,
    onAppend: (Long) -> Unit,
    onOverview: () -> Unit,
    onAddExerciseClick: () -> Unit,
    onEditExercise: (WorkoutExercise) -> Unit,
    onRemoveExercise: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showCompleteConfirm by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<WorkoutExercise?>(null) }
    val isPaused = session.status == WorkoutSessionStatus.PAUSED
    val duration = formatDuration(elapsedTimeMillis)

    val rows = session.exercises.flatMap { it.sets }
    val done = rows.count { it.completed }
    Column(modifier = modifier.imePadding().fillMaxSize().padding(horizontal = 16.dp)) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isPaused) "Pausado" else "Em andamento", style = MaterialTheme.typography.labelLarge)
                        Text(session.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                    Box {
                        Surface(
                            onClick = { menuExpanded = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.semantics { contentDescription = "Tempo decorrido $duration. Abrir opções do treino" },
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("●", color = Mint, style = MaterialTheme.typography.labelLarge)
                                Text("  $duration", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(text = { Text(if (isPaused) "Retomar" else "Pausar") }, onClick = {
                                menuExpanded = false
                                if (isPaused) onResume() else onPause()
                            })
                            DropdownMenuItem(text = { Text("Visão geral") }, onClick = { menuExpanded = false; onOverview() })
                            DropdownMenuItem(text = { Text("Descartar treino") }, onClick = { menuExpanded = false; showDiscardConfirm = true })
                        }
                    }
                }
            }
            if (session.exercises.isEmpty()) {
                item {
                    EmptyState(title = "Nenhum exercício registrado", message = "Adicione um exercício para registrar suas séries e cargas.", modifier = Modifier.fillMaxWidth(), actionLabel = "Adicionar exercício", onActionClick = onAddExerciseClick, isCard = true)
                }
            } else {
                itemsIndexed(session.exercises, key = { _, exercise -> exercise.id }) { index, exercise ->
                    ExerciseItem(exercise, onChange, onAppend, initiallyExpanded = index == 0, onEdit = { editingExercise = exercise }, onDelete = { onRemoveExercise(exercise.id) })
                }
            }
            if (session.exercises.isNotEmpty()) item {
                TextButton(onClick = onAddExerciseClick, modifier = Modifier.heightIn(min = 48.dp)) { Text("+ Adicionar exercício", color = Mint) }
            }
        }
        Button(onClick = { showCompleteConfirm = true }, colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Color.Black), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).heightIn(min = 48.dp)) {
            Text("Finalizar treino")
        }
    }

    editingExercise?.let { exercise ->
        AddExerciseDialog(exercise = exercise, onDismiss = { editingExercise = null }, onConfirm = { name, sets, reps, weight, notes ->
            onEditExercise(exercise.copy(name = name.trim(), setsCount = sets, reps = reps?.trim()?.ifBlank { null }, weightKg = weight, notes = notes?.trim()?.ifBlank { null }))
            editingExercise = null
        })
    }
    if (showCompleteConfirm) {
        AlertDialog(onDismissRequest = { showCompleteConfirm = false }, title = { Text("Finalizar Treino?") },
            text = { Text("$done de ${rows.size} séries concluídas." + if (done == 0) " Conclua pelo menos uma série para finalizar." else "") },
            confirmButton = { Button(onClick = { showCompleteConfirm = false; if (done > 0) onComplete() else showDiscardConfirm = true }) { Text(if (done > 0) "Sim, Finalizar" else "Descartar treino") } },
            dismissButton = { TextButton(onClick = { showCompleteConfirm = false }) { Text(if (done > 0) "Cancelar" else "Continuar") } })
    }
    if (showDiscardConfirm) {
        AlertDialog(onDismissRequest = { showDiscardConfirm = false }, title = { Text("Descartar Treino?") },
            text = { Text("Tem certeza de que deseja descartar este treino? Os registros não serão salvos no histórico.") },
            confirmButton = { Button(onClick = { showDiscardConfirm = false; onDiscard() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Descartar") } },
            dismissButton = { TextButton(onClick = { showDiscardConfirm = false }) { Text("Voltar") } })
    }
}

@Composable
private fun ExerciseItem(exercise: WorkoutExercise, onChange: (Long, SetChange) -> Unit, onAppend: (Long) -> Unit, initiallyExpanded: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by rememberSaveable(exercise.id) { mutableStateOf(initiallyExpanded) }
    var options by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<WorkoutSet?>(null) }
    Card(shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(exercise.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (expanded) {
                Box {
                    IconButton(onClick = { options = true }, modifier = Modifier.semantics { contentDescription = "Opções do exercício" }) {
                        Text("⋮", style = MaterialTheme.typography.titleLarge)
                    }
                    DropdownMenu(options, onDismissRequest = { options = false }) {
                        DropdownMenuItem(text = { Text("Adicionar série") }, onClick = { options = false; onAppend(exercise.id) })
                        exercise.sets.forEachIndexed { index, row ->
                            DropdownMenuItem(text = { Text("Remover série ${index + 1}") }, onClick = {
                                options = false
                                if (row.completed) remove = row else onChange(row.id, SetChange.Remove)
                            })
                        }
                        DropdownMenuItem(text = { Text("Editar exercício") }, onClick = { options = false; onEdit() })
                        DropdownMenuItem(text = { Text("Remover exercício") }, onClick = { options = false; onDelete() })
                    }
                }
                } else Text("${exercise.sets.size} séries", style = MaterialTheme.typography.labelMedium)
            }
            if (expanded) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Série", Modifier.width(44.dp))
                    Text("Carga", Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text("Reps", Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(48.dp))
                }
                val firstPending = exercise.sets.firstOrNull { !it.completed }?.id
                exercise.sets.forEachIndexed { index, row ->
                    key(row.id) { SetRow(exercise, row, index + 1, firstPending == row.id, onChange) }
                }
                exercise.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            }
        }
    }
    remove?.let { row ->
        AlertDialog(onDismissRequest = { remove = null }, title = { Text("Remover série concluída?") },
            confirmButton = { TextButton(onClick = { remove = null; onChange(row.id, SetChange.Remove) }) { Text("Remover") } },
            dismissButton = { TextButton(onClick = { remove = null }) { Text("Cancelar") } })
    }
}

@Composable
private fun SetRow(exercise: WorkoutExercise, row: WorkoutSet, number: Int, highlighted: Boolean, onChange: (Long, SetChange) -> Unit) {
    var weight by rememberSaveable(row.id) { mutableStateOf(row.weightKg?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString().replace('.', ',') }.orEmpty()) }
    var reps by rememberSaveable(row.id) { mutableStateOf(row.reps?.toString().orEmpty()) }
    val description = "${exercise.name}, série $number"
    val outline = if (highlighted) Mint else Color.Transparent
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(number.toString(), Modifier.width(36.dp), textAlign = TextAlign.Center)
        SetField(weight, "$description, carga em kg", "kg", KeyboardType.Decimal, outline, Modifier.weight(1f)) {
            val parsed = it.replace(',', '.').toDoubleOrNull()
            if (it.isEmpty() || (it.matches(Regex("[0-9]+([.,][0-9]*)?")) && parsed?.isFinite() == true)) {
                weight = it
                onChange(row.id, SetChange.Weight(parsed))
            }
        }
        SetField(reps, "$description, repetições", exercise.reps?.takeIf { it.initialReps() == null }.orEmpty(),
            KeyboardType.Number, outline, Modifier.weight(1f)) {
            if (it.isEmpty() || (it.all(Char::isDigit) && it.toIntOrNull() != null)) {
                reps = it
                onChange(row.id, SetChange.Repetitions(it.toIntOrNull()))
            }
        }
        val shape = if (row.completed) MaterialTheme.shapes.small else androidx.compose.foundation.shape.CircleShape
        Box(Modifier.size(48.dp)
            .toggleable(value = row.completed, enabled = (reps.toIntOrNull() ?: 0) > 0,
                role = androidx.compose.ui.semantics.Role.Checkbox,
                onValueChange = { onChange(row.id, SetChange.Check(it)) })
            .semantics { contentDescription = "$description, concluída" }
            .padding(3.dp).background(if (row.completed) Mint else Color.Transparent, shape)
            .border(2.dp, if (row.completed) Mint else MaterialTheme.colorScheme.outline, shape),
            contentAlignment = Alignment.Center) {
            if (row.completed) Text("✓", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SetField(value: String, description: String, hint: String, type: KeyboardType,
    outline: Color, modifier: Modifier, change: (String) -> Unit) {
    Surface(modifier.padding(vertical = 3.dp).border(1.dp, outline, MaterialTheme.shapes.small),
        shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        androidx.compose.foundation.text.BasicTextField(value, change, singleLine = true,
            visualTransformation = if (type == KeyboardType.Decimal && value.isNotEmpty()) KgSuffix else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = type),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center),
            modifier = Modifier.semantics { contentDescription = description },
            decorationBox = { field ->
                Box(Modifier.defaultMinSize(minHeight = 48.dp), contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    field()
                }
            })
    }
}

private val KgSuffix = VisualTransformation { text ->
    TransformedText(AnnotatedString("${text.text} kg"), object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = offset
        override fun transformedToOriginal(offset: Int) = offset.coerceAtMost(text.length)
    })
}

fun formatDuration(durationMillis: Long): String {
    val totalSeconds = durationMillis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) String.format("%02d:%02d:%02d", hours, minutes, seconds)
    else String.format("%02d:%02d", minutes, seconds)
}
