package com.ego.mobile.feature.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ego.mobile.R
import com.ego.mobile.domain.model.Task
import com.ego.mobile.feature.common.EmptyState
import com.ego.mobile.feature.tasks.components.DeleteConfirmDialog
import com.ego.mobile.feature.tasks.components.RescheduleDialog
import com.ego.mobile.feature.tasks.components.TaskFormDialog
import com.ego.mobile.feature.tasks.components.TaskItem
import com.ego.mobile.feature.tasks.components.TaskDetailsBottomSheet
import com.ego.mobile.widget.WidgetRequest
import com.ego.mobile.widget.WidgetRoute
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TasksScreen(
    viewModel: TasksViewModel = rememberTasksViewModel(),
    request: WidgetRequest? = null,
    consumed: () -> Unit = {},
) {
    val uiState by viewModel.tasksUiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showForm by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var taskToReschedule by remember { mutableStateOf<Task?>(null) }
    var taskToDelete by remember { mutableStateOf<Task?>(null) }
    var taskDetails by remember { mutableStateOf<Task?>(null) }
    val showOpenTasksEmptyState = !uiState.isLoading && !uiState.showCompletedTasks &&
        uiState.visibleTasks.isEmpty() && uiState.errorMessage == null

    LaunchedEffect(request, uiState.isLoading) {
        if (request != null && !uiState.isLoading) {
            taskToDelete = null
            taskToReschedule = null
            editingTask = null
            showForm = request.route == WidgetRoute.NEW_TASK
            taskDetails = (uiState.openTasks + uiState.completedTasks).find { it.id == request.id &&
                request.date == LocalDate.now(com.ego.mobile.domain.model.habitZone) &&
                it.dueAt?.let { due -> java.time.Instant.ofEpochMilli(due).atZone(com.ego.mobile.domain.model.habitZone).toLocalDate() } == request.date }
            if (request.route == WidgetRoute.OVERDUE) viewModel.setShowCompletedTasks(false)
            consumed()
        }
    }

    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is TasksEvent.TaskDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "\"${event.title}\" excluída.",
                        actionLabel = "Desfazer",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete()
                    } else {
                        viewModel.discardPendingUndo()
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!showOpenTasksEmptyState) {
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        showForm = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = "Adicionar tarefa")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
            ) {
                val count = uiState.openTasks.size
                if (!uiState.isLoading && (count > 0 || uiState.errorMessage == null)) {
                    Text(if (count == 1) "1 aberta" else "$count abertas",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Tarefas", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
                Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()).selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskChoice("Abertas", !uiState.showCompletedTasks) { viewModel.setShowCompletedTasks(false) }
                    TaskChoice("Concluídas (${uiState.completedTasks.size})", uiState.showCompletedTasks) { viewModel.setShowCompletedTasks(true) }
                }
            }

            uiState.errorMessage?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )
            }

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                showOpenTasksEmptyState -> EmptyState(
                    title = "Nenhuma tarefa aberta",
                    message = "O prazo é opcional.",
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    isCard = true,
                    icon = { Icon(painterResource(R.drawable.ic_tasks), contentDescription = null) },
                    actionLabel = "Adicionar tarefa",
                    onActionClick = { editingTask = null; showForm = true },
                )

                uiState.showCompletedTasks && uiState.completedTasks.isEmpty() -> EmptyState(
                    title = "Nenhuma tarefa concluída",
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    isCard = true,
                    icon = { Icon(painterResource(R.drawable.ic_tasks), contentDescription = null) },
                    actionLabel = "Ver tarefas abertas",
                    onActionClick = { viewModel.setShowCompletedTasks(false) },
                )

                uiState.visibleTasks.isEmpty() -> EmptyState(
                    title = "Nenhuma tarefa",
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    isCard = true,
                    icon = { Icon(painterResource(R.drawable.ic_tasks), contentDescription = null) },
                    actionLabel = if (uiState.showCompletedTasks) "Ver tarefas abertas" else "Adicionar tarefa",
                    onActionClick = if (uiState.showCompletedTasks) {
                        { viewModel.setShowCompletedTasks(false) }
                    } else {
                        { editingTask = null; showForm = true }
                    },
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("tasks_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (uiState.showCompletedTasks) {
                        items(uiState.completedTasks, key = { "completed-${it.id}" }) { task ->
                            TaskItem(
                                task = task,
                                nowMillis = uiState.currentTimeMillis,
                                onComplete = {},
                                onClick = { taskDetails = task },
                            )
                        }
                    } else {
                        uiState.taskGroups.filter { it.tasks.isNotEmpty() }.forEach { group ->
                            item(key = "heading-${group.type.name}") {
                                Text(group.type.title.uppercase(), Modifier.padding(top = 4.dp).semantics { heading() },
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            items(group.tasks, key = { it.id }) { task ->
                                    TaskItem(
                                        task = task,
                                        nowMillis = uiState.currentTimeMillis,
                                        onComplete = { viewModel.onCompleteTask(task.id) },
                                        onClick = { taskDetails = task },
                                    )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        TaskFormDialog(
            task = editingTask,
            onDismiss = { showForm = false },
            onSave = { title, description, dueAt ->
                if (editingTask == null) {
                    viewModel.onCreateTask(title, description, dueAt)
                } else {
                    viewModel.onUpdateTask(
                        editingTask!!.copy(
                            title = title,
                            description = description,
                            dueAt = dueAt,
                        ),
                    )
                }
                showForm = false
            },
        )
    }

    taskDetails?.let { task ->
        TaskDetailsBottomSheet(
            task = task,
            nowMillis = uiState.currentTimeMillis,
            onDismiss = { taskDetails = null },
            onComplete = {
                viewModel.onCompleteTask(task.id)
                taskDetails = null
            },
            onEdit = {
                editingTask = task
                taskDetails = null
                showForm = true
            },
            onReschedule = {
                taskDetails = null
                taskToReschedule = task
            },
            onDelete = {
                taskDetails = null
                taskToDelete = task
            },
        )
    }

    taskToReschedule?.let { task ->
        RescheduleDialog(
            initialDate = task.dueAt
                ?.let { java.time.Instant.ofEpochMilli(it).atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate() }
                ?: LocalDate.now(ZoneId.of("America/Sao_Paulo")),
            onDismiss = { taskToReschedule = null },
            onReschedule = { dueAt ->
                viewModel.onRescheduleTask(task.id, dueAt)
                taskToReschedule = null
            },
        )
    }

    taskToDelete?.let { task ->
        DeleteConfirmDialog(
            taskTitle = task.title,
            onDismiss = { taskToDelete = null },
            onConfirm = {
                viewModel.onDeleteTask(task.id)
                taskToDelete = null
            },
        )
    }
}

@Composable
internal fun TaskChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(selected = selected, onClick = onClick, shape = CircleShape,
        color = if (selected) colors.primary else Color.Transparent,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline)) {
        Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
