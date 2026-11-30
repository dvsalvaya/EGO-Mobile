package com.ego.mobile.feature.routines.workouts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import com.ego.mobile.domain.model.WorkoutSessionStatus
import com.ego.mobile.feature.routines.RoutineCard
import com.ego.mobile.feature.routines.RoutineHeading
import com.ego.mobile.feature.routines.workouts.components.ActiveWorkoutView
import com.ego.mobile.feature.routines.workouts.components.AddExerciseDialog
import com.ego.mobile.feature.routines.workouts.components.WorkoutHistoryView
import com.ego.mobile.feature.routines.workouts.components.formatDuration
import com.ego.mobile.feature.routines.workouts.components.WorkoutStatisticsSection
import com.ego.mobile.feature.routines.workouts.components.WorkoutTemplatesSection

@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel = rememberWorkoutViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val pendingRetry by viewModel.pendingRetry.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showStartDialog by remember { mutableStateOf(false) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var viewingActiveWorkout by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.hasActiveSession) {
        if (uiState.hasActiveSession) {
            viewingActiveWorkout = true
        }
    }

    LaunchedEffect(uiState.errorMessage, pendingRetry) {
        uiState.errorMessage?.let { message ->
            if (pendingRetry) {
                if (snackbarHostState.showSnackbar(
                        message,
                        actionLabel = "Tentar novamente",
                        duration = androidx.compose.material3.SnackbarDuration.Indefinite,
                    ) == androidx.compose.material3.SnackbarResult.ActionPerformed
                ) viewModel.retryWrite()
            } else snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is WorkoutEvent.Error -> {
                    snackbarHostState.showSnackbar(event.error)
                }
                is WorkoutEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                WorkoutEvent.SessionStarted -> {
                    viewingActiveWorkout = true
                    snackbarHostState.showSnackbar("Treino iniciado.")
                }
                WorkoutEvent.SessionCompleted -> {
                    viewingActiveWorkout = false
                    snackbarHostState.showSnackbar("Treino salvo no histórico.")
                }
                WorkoutEvent.SessionDiscarded -> {
                    viewingActiveWorkout = false
                    snackbarHostState.showSnackbar("Treino descartado.")
                }
            }
        }
    }

    BackHandler(enabled = viewingActiveWorkout && uiState.hasActiveSession) { viewingActiveWorkout = false }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val activeSession = uiState.activeSession

                if (viewingActiveWorkout && activeSession != null) {
                    ActiveWorkoutView(
                        session = activeSession,
                        elapsedTimeMillis = uiState.elapsedTimeMillis,
                        onPause = viewModel::pauseSession,
                        onResume = viewModel::resumeSession,
                        onComplete = viewModel::completeSession,
                        onDiscard = viewModel::discardSession,
                        onOverview = { viewingActiveWorkout = false },
                        onAddExerciseClick = { showAddExerciseDialog = true },
                        onEditExercise = viewModel::updateExercise,
                        onChange = viewModel::changeSet,
                        onAppend = viewModel::appendSet,
                        onRemoveExercise = viewModel::removeExercise,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag("workout_overview"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item { RoutineHeading("Treinos") }
                        item {
                            if (activeSession == null) {
                                Button(
                                    onClick = { showStartDialog = true },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) { Text("Iniciar treino") }
                            } else {
                                RoutineCard {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(activeSession.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${if (activeSession.status == WorkoutSessionStatus.PAUSED) "Pausado" else "Em andamento"} · ${formatDuration(uiState.elapsedTimeMillis)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Button(
                                            onClick = { viewingActiveWorkout = true },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                        ) { Text("Continuar treino") }
                                    }
                                }
                            }
                        }
                        item {
                            WorkoutTemplatesSection(
                                templates = uiState.templates,
                                hasActiveSession = activeSession != null,
                                onStart = viewModel::startFromTemplate,
                                onSave = viewModel::saveTemplate,
                                onDelete = viewModel::deleteTemplate,
                            )
                        }

                        if (uiState.completedSessions.isNotEmpty()) {
                            item { WorkoutStatisticsSection(stats = uiState.stats) }
                        }

                        item {
                            WorkoutHistoryView(
                                completedSessions = uiState.completedSessions,
                                hasActiveSession = activeSession != null,
                                onStartWorkout = {
                                    if (activeSession != null) viewingActiveWorkout = true else showStartDialog = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStartDialog) {
        var titleInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStartDialog = false },
            title = { Text("Novo treino") },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Nome do treino (opcional)") },
                    placeholder = { Text("Ex.: Peito e tríceps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStartDialog = false
                        viewModel.startSession(titleInput)
                    },
                ) {
                    Text("Iniciar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    if (showAddExerciseDialog) {
        AddExerciseDialog(
            onDismiss = { showAddExerciseDialog = false },
            onConfirm = { name, sets, reps, weight, notes ->
                showAddExerciseDialog = false
                viewModel.addExercise(name, sets, reps, weight, notes)
            },
        )
    }
}
