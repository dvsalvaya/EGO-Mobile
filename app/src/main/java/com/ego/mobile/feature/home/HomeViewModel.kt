package com.ego.mobile.feature.home

import android.database.SQLException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ego.mobile.data.local.EgoDatabaseProvider
import com.ego.mobile.data.repository.HabitRepositoryImpl
import com.ego.mobile.data.repository.HaircareRepositoryImpl
import com.ego.mobile.data.repository.TaskRepositoryImpl
import com.ego.mobile.data.repository.WorkoutRepositoryImpl
import com.ego.mobile.domain.model.ActivityType
import com.ego.mobile.domain.model.Habit
import com.ego.mobile.domain.model.HabitFrequency
import com.ego.mobile.domain.model.HabitOccurrenceStatus
import com.ego.mobile.domain.model.HabitStatus
import com.ego.mobile.domain.model.HaircareOccurrenceStatus
import com.ego.mobile.domain.model.Task
import com.ego.mobile.domain.repository.HabitRepository
import com.ego.mobile.domain.repository.HaircareRepository
import com.ego.mobile.domain.repository.TaskRepository
import com.ego.mobile.domain.repository.WorkoutRepository
import com.ego.mobile.domain.usecase.GetHabitDayGridUseCase
import com.ego.mobile.domain.usecase.GetHomeSummaryUseCase
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val getHomeSummaryUseCase: GetHomeSummaryUseCase,
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository,
    private val getHabitDayGridUseCase: GetHabitDayGridUseCase,
    private val clock: () -> Long = System::currentTimeMillis,
    private val today: () -> LocalDate = { LocalDate.now(ZoneId.of("America/Sao_Paulo")) },
    private val workoutRepository: WorkoutRepository? = null,
    private val haircareRepository: HaircareRepository? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<HomeEvent>(Channel.BUFFERED)
    val events: Flow<HomeEvent> = eventChannel.receiveAsFlow()

    init {
        getHabitDayGridUseCase().distinctUntilChanged().flatMapLatest { grid ->
            val date = grid.days.last().date
            val completions = combine(
                habitRepository.observeHabitCalendars(),
                taskRepository.getCompletedTasks(),
                workoutRepository?.getCompletedSessions() ?: flowOf(emptyList()),
                haircareRepository?.observeCompletedOccurrences() ?: flowOf(emptyList()),
            ) { calendars, tasks, workouts, steps ->
                buildList {
                    calendars.forEach { calendar ->
                        if (calendar.occurrences.any { it.date == date && it.status == HabitOccurrenceStatus.COMPLETED }) {
                            add(HomeCompletion(calendar.habit.id, ActivityType.HABIT, calendar.habit.name))
                        }
                    }
                    tasks.filter { it.completedAt?.civilDate() == date }.forEach {
                        add(HomeCompletion(it.id, ActivityType.TASK, it.title))
                    }
                    workouts.filter { it.endedAt?.civilDate() == date }.forEach {
                        add(HomeCompletion(it.id, ActivityType.WORKOUT, it.title))
                    }
                    steps.filter { it.executedAt?.civilDate() == date }.forEach {
                        add(HomeCompletion(it.id, ActivityType.HAIRCARE, it.stepTitle))
                    }
                }
            }
            val pendingSteps = haircareRepository?.observeDueSteps(date) ?: flowOf(null)
            combine(getHomeSummaryUseCase(), completions, pendingSteps) { summary, done, steps ->
                HomeUiState.Content(summary, grid, completions = done, pendingHaircareSteps = steps)
            }
        }
            .onStart { _uiState.value = HomeUiState.Loading }
            .onEach { _uiState.value = it }
            .catch { error ->
                _uiState.value = HomeUiState.Error(
                    error.message ?: "Não foi possível carregar o resumo.",
                )
            }
            .launchIn(viewModelScope)
    }

    fun onCompleteHabit(habitId: Long) {
        viewModelScope.launch {
            try {
                habitRepository.completeOccurrence(habitId, today().toString())
                    .onSuccess { eventChannel.send(HomeEvent.HabitCompleted(habitId)) }
                    .onFailure { error ->
                        setError(error.message ?: "Não foi possível concluir o hábito.")
                    }
            } catch (error: SQLException) {
                setError(error.message ?: "Não foi possível concluir o hábito.")
            }
        }
    }

    fun onUndoHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.undoOccurrence(habitId, today().toString()).onFailure { error ->
                setError(error.message ?: "Não foi possível desfazer a conclusão.")
            }
        }
    }

    fun onCompleteTask(taskId: Long) {
        viewModelScope.launch {
            try {
                taskRepository.completeTask(taskId, clock())
                    .onFailure { error ->
                        setError(error.message ?: "Não foi possível concluir a tarefa.")
                    }
            } catch (error: SQLException) {
                setError(error.message ?: "Não foi possível concluir a tarefa.")
            }
        }
    }

    fun onCreateHabit(name: String, description: String?, frequency: HabitFrequency) {
        viewModelScope.launch {
            val now = clock()
            val habit = try {
                Habit(
                    name = name.trim(),
                    description = description?.trim()?.takeIf(String::isNotEmpty),
                    frequency = frequency,
                    status = HabitStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now,
                )
            } catch (error: IllegalArgumentException) {
                setError(error.message ?: "Verifique os dados do hábito.")
                return@launch
            }
            try {
                habitRepository.saveHabit(habit)
            } catch (error: SQLException) {
                setError(error.message ?: "Não foi possível salvar o hábito.")
            }
        }
    }

    fun onCreateTask(title: String, description: String?, dueAt: Long?) {
        viewModelScope.launch {
            val now = clock()
            val task = try {
                Task(
                    title = title.trim(),
                    description = description?.trim()?.takeIf(String::isNotEmpty),
                    dueAt = dueAt,
                    createdAt = now,
                    updatedAt = now,
                )
            } catch (error: IllegalArgumentException) {
                setError(error.message ?: "Verifique os dados da tarefa.")
                return@launch
            }
            try {
                taskRepository.createTask(task)
            } catch (error: SQLException) {
                setError(error.message ?: "Não foi possível salvar a tarefa.")
            }
        }
    }

    fun onCreateHabitRequested() {
        viewModelScope.launch { eventChannel.send(HomeEvent.OpenHabitCreation) }
    }

    fun onCreateTaskRequested() {
        viewModelScope.launch { eventChannel.send(HomeEvent.OpenTaskCreation) }
    }

    fun clearError() {
        val state = _uiState.value
        if (state is HomeUiState.Content) {
            _uiState.value = state.copy(errorMessage = null)
        }
    }

    private fun setError(message: String) {
        _uiState.value = when (val state = _uiState.value) {
            is HomeUiState.Content -> state.copy(errorMessage = message)
            HomeUiState.Loading,
            is HomeUiState.Error -> HomeUiState.Error(message)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun HaircareRepository.observeDueSteps(date: LocalDate): Flow<Int> =
    observeActiveRoutine().flatMapLatest { routine ->
        if (routine == null) flowOf(0) else observeOccurrencesForRoutine(routine.id).map { steps ->
            steps.count { step ->
                step.scheduledDate <= date.toString() && (step.status == HaircareOccurrenceStatus.PENDING ||
                    step.status == HaircareOccurrenceStatus.RESCHEDULED)
            }
        }
    }

sealed interface HomeEvent {
    data object OpenHabitCreation : HomeEvent
    data object OpenTaskCreation : HomeEvent
    data class HabitCompleted(val habitId: Long) : HomeEvent
}

@Composable
fun rememberHomeViewModel(): HomeViewModel {
    val context = LocalContext.current.applicationContext
    val viewModel = remember(context) {
        val database = EgoDatabaseProvider.getDatabase(context)
        val habitRepository = HabitRepositoryImpl(
            habitDao = database.habitDao(),
            habitOccurrenceDao = database.habitOccurrenceDao(),
        )
        val taskRepository = TaskRepositoryImpl(database.taskDao())
        val workoutRepository = WorkoutRepositoryImpl(database.workoutDao())
        val haircareRepository = HaircareRepositoryImpl(database.haircareDao())
        HomeViewModel(
            getHomeSummaryUseCase = GetHomeSummaryUseCase(
                habitRepository = habitRepository,
                taskRepository = taskRepository,
                workoutRepository = workoutRepository,
                haircareRepository = haircareRepository,
            ),
            getHabitDayGridUseCase = GetHabitDayGridUseCase(habitRepository),
            workoutRepository = workoutRepository,
            haircareRepository = haircareRepository,
            habitRepository = habitRepository,
            taskRepository = taskRepository,
        )
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.viewModelScope.cancel() }
    }
    return viewModel
}
