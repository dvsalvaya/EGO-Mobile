package com.ego.mobile.feature.history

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
import com.ego.mobile.domain.repository.HabitRepository
import com.ego.mobile.domain.usecase.GetConsolidatedHistoryUseCase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

class HistoryViewModel(
    getConsolidatedHistoryUseCase: GetConsolidatedHistoryUseCase,
    private val habitRepository: HabitRepository,
    workoutMinutesByEnd: Flow<Map<Long, Long>> = flowOf(emptyMap()),
) : ViewModel() {
    private val selectedFilter = MutableStateFlow<ActivityType?>(null)
    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        combine(getConsolidatedHistoryUseCase(), selectedFilter, workoutMinutesByEnd) { items, filter, durations ->
            HistoryUiState(
                items = items.sortedByDescending { it.occurredAt },
                selectedFilter = filter,
                workoutMinutesByEnd = durations,
                isLoading = false,
            )
        }
            .onStart { _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null) }
            .catch { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = error.message ?: "Não foi possível carregar o histórico.",
                )
            }
            .onEach { _uiState.value = it }
            .launchIn(viewModelScope)
    }

    fun correctOccurrence(habitId: Long, date: LocalDate, completed: Boolean) {
        viewModelScope.launch {
            try {
                habitRepository.correctOccurrence(habitId, date, completed).getOrThrow()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = error.message ?: "Não foi possível corrigir o registro.")
            }
        }
    }

    fun setFilter(type: ActivityType?) {
        selectedFilter.value = type
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

@Composable
fun rememberHistoryViewModel(): HistoryViewModel {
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
        HistoryViewModel(
            habitRepository = habitRepository,
            workoutMinutesByEnd = workoutRepository.getCompletedSessions().map { sessions ->
                // HistoryItem carries the end time but no session ID. Only match unambiguous records.
                sessions.groupBy { it.endedAt }.mapNotNull { (end, matches) ->
                    val session = matches.singleOrNull()
                    if (end == null || session == null) null else end to session.durationMillis() / 60_000
                }.toMap()
            },
            getConsolidatedHistoryUseCase = GetConsolidatedHistoryUseCase(
                habitRepository = habitRepository,
                taskRepository = taskRepository,
                workoutRepository = workoutRepository,
                haircareRepository = haircareRepository,
            ),
        )
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.viewModelScope.cancel() }
    }
    return viewModel
}
