package com.ego.mobile.feature.habits

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ego.mobile.data.local.EgoDatabaseProvider
import com.ego.mobile.data.repository.HabitRepositoryImpl
import com.ego.mobile.domain.model.Habit
import com.ego.mobile.domain.model.HabitFrequency
import com.ego.mobile.domain.model.HabitStatus
import com.ego.mobile.domain.model.HabitProgress
import com.ego.mobile.domain.repository.HabitRepository
import com.ego.mobile.domain.usecase.habitDates
import com.ego.mobile.domain.model.habitZone
import com.ego.mobile.domain.usecase.UpdateHabitFrequencyUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import java.time.LocalDate

class HabitsViewModel(
    private val repository: HabitRepository,
    private val today: () -> LocalDate = { LocalDate.now(habitZone) },
) : ViewModel() {

    private val _uiState = MutableStateFlow(HabitsUiState(isLoading = true))
    val uiState: StateFlow<HabitsUiState> = _uiState.asStateFlow()

    private val updateHabitFrequencyUseCase = UpdateHabitFrequencyUseCase()
    private var observeJob: Job? = null

    init {
        observeHabits()
    }

    fun retryLoading() {
        observeJob?.cancel()
        observeHabits()
    }

    private fun observeHabits() {
        observeJob = repository.observeHabitCalendars().combine(habitDates()) { calendars, _ ->
            val date = today()
            val visible = calendars.filter { it.habit.status != HabitStatus.ARCHIVED }
            val habits = visible.map { it.habit }.sortedByDescending { it.updatedAt }
            HabitsUiState(
                activeHabits = habits.filter { it.status == HabitStatus.ACTIVE },
                pausedHabits = habits.filter { it.status == HabitStatus.PAUSED },
                progressByHabitId = visible.associate { calendar ->
                    calendar.habit.id to HabitProgress.calculate(calendar.habit, calendar.occurrences, date)
                },
                weeksByHabitId = visible.associate { it.habit.id to it.weekThrough(date) },
                isLoading = false,
                errorMessage = null,
                isLoadError = false,
            )
        }
            .onStart { _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, isLoadError = false) }
            .onEach { _uiState.value = it }
            .catch { throwable ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = throwable.message ?: "Não foi possível carregar os hábitos.",
                    isLoadError = true,
                )
            }
            .launchIn(viewModelScope)
    }

    fun onQuickComplete(habitId: Long) {
        onCompleteAt(habitId, today())
    }

    fun onCompleteAt(habitId: Long, date: LocalDate) {
        viewModelScope.launch {
            val result = repository.completeOccurrence(habitId, date.toString(), null)
            if (result.isFailure) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = result.exceptionOrNull()?.message ?: "Não foi possível concluir o hábito.",
                )
            }
        }
    }

    fun onUndoCompletion(habitId: Long) {
        viewModelScope.launch {
            repository.undoOccurrence(habitId, today().toString()).onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "Não foi possível desfazer a conclusão.",
                )
            }
        }
    }

    fun onUpdateHabitDetails(habitId: Long, name: String, description: String?, frequency: HabitFrequency? = null) {
        viewModelScope.launch {
            val existing = repository.getHabitById(habitId) ?: return@launch
            val effectiveFrequency = frequency ?: existing.frequency
            val updatedFrequency = if (effectiveFrequency != existing.frequency) {
                val occurrences = repository.observeOccurrencesForHabit(habitId).first()
                updateHabitFrequencyUseCase.invoke(existing, effectiveFrequency, today(), occurrences).habit.frequency
            } else existing.frequency
            runCatching {
                existing.copy(
                    name = name.trim(),
                    description = description?.trim()?.takeIf(String::isNotEmpty),
                    frequency = updatedFrequency,
                    updatedAt = System.currentTimeMillis(),
                )
            }.onSuccess { updated ->
                runCatching { repository.updateHabit(updated) }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = error.message ?: "Não foi possível atualizar o hábito.",
                    )
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "Verifique os dados do hábito.",
                )
            }
        }
    }

    fun onArchiveHabit(habitId: Long) {
        viewModelScope.launch {
            repository.archiveHabit(habitId).onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "Não foi possível arquivar o hábito.",
                )
            }
        }
    }

    fun onPauseHabit(habitId: Long) {
        viewModelScope.launch {
            val result = repository.pauseHabit(habitId)
            if (result.isFailure) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = result.exceptionOrNull()?.message ?: "Não foi possível pausar o hábito.",
                )
            }
        }
    }

    fun onResumeHabit(habitId: Long) {
        viewModelScope.launch {
            val result = repository.resumeHabit(habitId)
            if (result.isFailure) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = result.exceptionOrNull()?.message ?: "Não foi possível retomar o hábito.",
                )
            }
        }
    }

    fun onCreateHabit(name: String, description: String?, frequency: HabitFrequency) {
        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                Habit(
                    name = name.trim(),
                    description = description?.trim()?.takeIf { it.isNotEmpty() },
                    frequency = frequency,
                    status = HabitStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now,
                )
            }.onSuccess { habit ->
                runCatching { repository.saveHabit(habit) }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(errorMessage = error.message ?: "Não foi possível salvar o hábito.")
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(errorMessage = error.message ?: "Verifique os dados do hábito.")
            }
        }
    }

    fun onUpdateFrequency(habitId: Long, newFrequency: HabitFrequency) {
        viewModelScope.launch {
            val existingHabit = repository.getHabitById(habitId) ?: return@launch
            val occurrences = repository.observeOccurrencesForHabit(habitId).first()
            val result = updateHabitFrequencyUseCase.invoke(
                habit = existingHabit,
                newFrequency = newFrequency,
                effectiveDate = today(),
                existingOccurrences = occurrences,
            )
            runCatching { repository.updateHabit(result.habit) }.onFailure { error ->
                _uiState.value = _uiState.value.copy(errorMessage = error.message ?: "Não foi possível alterar a frequência.")
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

}

@Composable
fun rememberHabitsViewModel(): HabitsViewModel {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val database = EgoDatabaseProvider.getDatabase(context)
        val repository = HabitRepositoryImpl(
            habitDao = database.habitDao(),
            habitOccurrenceDao = database.habitOccurrenceDao(),
        )
        HabitsViewModel(repository)
    }
}
