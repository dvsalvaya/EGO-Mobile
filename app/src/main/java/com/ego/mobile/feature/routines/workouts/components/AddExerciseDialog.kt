package com.ego.mobile.feature.routines.workouts.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ego.mobile.domain.model.WorkoutExercise
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, sets: Int, reps: String?, weight: Double?, notes: String?) -> Unit,
    exercise: WorkoutExercise? = null,
) {
    var name by rememberSaveable(exercise?.id) { mutableStateOf(exercise?.name.orEmpty()) }
    var setsText by rememberSaveable(exercise?.id) { mutableStateOf(exercise?.setsCount?.toString() ?: "3") }
    var repsText by rememberSaveable(exercise?.id) { mutableStateOf(if (exercise == null) "10" else exercise.reps.orEmpty()) }
    var weightText by rememberSaveable(exercise?.id) { mutableStateOf(exercise?.weightKg?.toString()?.replace('.', ',').orEmpty()) }
    var notesText by rememberSaveable(exercise?.id) { mutableStateOf(exercise?.notes.orEmpty()) }

    val setsCount = setsText.toIntOrNull() ?: 0
    val weightKg = weightText.replace(',', '.').toDoubleOrNull()
    val validWeight = weightText.isBlank() || (weightKg != null && weightKg.isFinite() && weightKg >= 0.0)
    val isValid = name.isNotBlank() && name.length <= 80 && setsCount > 0 && validWeight

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (exercise == null) "Adicionar exercício" else "Editar exercício") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Nome do exercício *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (exercise == null) Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter { char -> char.isDigit() } },
                        label = { Text("Séries *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )

                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it },
                        label = { Text("Reps (ex: 10-12)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (exercise == null) OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    isError = !validWeight,
                    supportingText = if (validWeight) null else ({ Text("Informe uma carga maior ou igual a zero.") }),
                    label = { Text("Carga (kg - opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Observações (opcional)") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid) {
                        onConfirm(name, setsCount, repsText.ifBlank { null }, weightKg, notesText.ifBlank { null })
                    }
                },
                enabled = isValid,
            ) {
                Text(if (exercise == null) "Adicionar" else "Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
