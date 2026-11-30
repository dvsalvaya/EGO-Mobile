package com.ego.mobile.feature.history

import androidx.lifecycle.ViewModelStore
import com.ego.mobile.domain.model.ActivityType
import com.ego.mobile.domain.model.Habit
import com.ego.mobile.domain.model.HabitFrequency
import com.ego.mobile.domain.model.HabitCalendar
import com.ego.mobile.domain.model.HabitPlan
import com.ego.mobile.domain.model.HabitStatus
import com.ego.mobile.domain.repository.HabitRepository
import com.ego.mobile.domain.model.HabitOccurrence
import com.ego.mobile.domain.model.HabitOccurrenceStatus
import com.ego.mobile.domain.model.HaircareOccurrence
import com.ego.mobile.domain.model.HaircareOccurrenceStatus
import com.ego.mobile.domain.model.HaircareStepType
import com.ego.mobile.domain.model.Task
import com.ego.mobile.domain.model.TaskStatus
import com.ego.mobile.domain.model.WorkoutSession
import com.ego.mobile.domain.model.WorkoutSessionStatus
import com.ego.mobile.domain.usecase.FakeConsolidationHaircareRepository
import com.ego.mobile.domain.usecase.FakeConsolidationHabitRepository
import com.ego.mobile.domain.usecase.FakeConsolidationTaskRepository
import com.ego.mobile.domain.usecase.FakeConsolidationWorkoutRepository
import com.ego.mobile.domain.usecase.GetConsolidatedHistoryUseCase
import com.ego.mobile.domain.usecase.GetHistoryIndicatorsUseCase
import com.ego.mobile.domain.usecase.HistoryLocalContext
import com.ego.mobile.domain.usecase.HistoryPeriod
import com.ego.mobile.data.local.preferences.HistoryGoalPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import java.time.ZoneId
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var habits: FakeConsolidationHabitRepository
    private lateinit var tasks: FakeConsolidationTaskRepository
    private lateinit var workouts: FakeConsolidationWorkoutRepository
    private lateinit var haircare: FakeConsolidationHaircareRepository
    private lateinit var viewModelStore: ViewModelStore

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        habits = FakeConsolidationHabitRepository()
        tasks = FakeConsolidationTaskRepository()
        workouts = FakeConsolidationWorkoutRepository()
        haircare = FakeConsolidationHaircareRepository()
        viewModelStore = ViewModelStore()
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun `shows consolidated history newest first and filters by activity type`() = runTest(dispatcher) {
        val habit = Habit(
            id = 1L,
            name = "Leitura",
            frequency = HabitFrequency.Daily,
            createdAt = 1L,
            updatedAt = 1L,
        )
        habits.habits.value = listOf(habit)
        habits.setOccurrences(
            habit.id,
            listOf(
                HabitOccurrence(
                    id = 10L,
                    habitId = habit.id,
                    date = LocalDate.of(2026, 11, 13),
                    status = HabitOccurrenceStatus.COMPLETED,
                    completedAt = 400L,
                    createdAt = 1L,
                    updatedAt = 1L,
                ),
            ),
        )
        tasks.completedTasks.value = listOf(
            Task(
                id = 2L,
                title = "Relatório",
                status = TaskStatus.COMPLETED,
                createdAt = 1L,
                updatedAt = 1L,
                completedAt = 200L,
            ),
        )
        workouts.completedSessions.value = listOf(
            WorkoutSession(
                id = 3L,
                title = "Treino",
                startedAt = 1L,
                endedAt = 300L,
                status = WorkoutSessionStatus.COMPLETED,
            ),
        )
        haircare.completedOccurrences.value = listOf(
            HaircareOccurrence(
                id = 4L,
                routineId = 5L,
                stepType = HaircareStepType.NUTRICAO,
                stepTitle = "Nutrição",
                scheduledDate = "2026-11-13",
                executedAt = 100L,
                status = HaircareOccurrenceStatus.COMPLETED,
            ),
        )
        val viewModel = createViewModel()
        runCurrent()

        assertEquals(
            listOf(ActivityType.HABIT, ActivityType.WORKOUT, ActivityType.TASK, ActivityType.HAIRCARE),
            viewModel.uiState.value.items.map { it.type },
        )

        viewModel.setFilter(ActivityType.TASK)
        runCurrent()

        assertEquals(listOf("Relatório"), viewModel.uiState.value.visibleItems.map { it.title })
        assertEquals(ActivityType.TASK, viewModel.uiState.value.selectedFilter)

        viewModel.setFilter(null)
        runCurrent()
        assertEquals(4, viewModel.uiState.value.visibleItems.size)
    }

    @Test
    fun `retains selected filter when consolidated source updates`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        runCurrent()
        viewModel.setFilter(ActivityType.TASK)
        runCurrent()
        tasks.completedTasks.value = listOf(
            Task(
                id = 6L,
                title = "Atualização",
                status = TaskStatus.COMPLETED,
                createdAt = 1L,
                updatedAt = 1L,
                completedAt = 100L,
            ),
        )
        runCurrent()

        assertEquals(ActivityType.TASK, viewModel.uiState.value.selectedFilter)
        assertEquals(listOf("Atualização"), viewModel.uiState.value.visibleItems.map { it.title })
    }

    @Test
    fun `period and chip filter only records while goal and local date recalculate indicators`() = runTest(dispatcher) {
        val zone = ZoneId.of("America/Sao_Paulo")
        var local = HistoryLocalContext(LocalDate.of(2026, 11, 18), zone)
        val contexts = MutableStateFlow(local)
        val preferences = object : HistoryGoalPreferences {
            override val goalPercentage = MutableStateFlow(80)
            override suspend fun setGoalPercentage(percentage: Int) { goalPercentage.value = percentage }
        }
        tasks.completedTasks.value = listOf(
            Task(id = 1, title = "Hoje", status = TaskStatus.COMPLETED, createdAt = 1, updatedAt = 1,
                completedAt = Instant.parse("2026-11-18T15:00:00Z").toEpochMilli()),
            Task(id = 2, title = "Anterior", status = TaskStatus.COMPLETED, createdAt = 1, updatedAt = 1,
                completedAt = Instant.parse("2026-11-01T15:00:00Z").toEpochMilli()),
        )
        val model = HistoryViewModel(
            GetConsolidatedHistoryUseCase(habits, tasks, workouts, haircare), habits,
            indicatorsUseCase = GetHistoryIndicatorsUseCase(habits, tasks, workouts, haircare),
            goalPreferences = preferences, localContexts = contexts, currentLocalContext = { local },
        ).also { viewModelStore.put("integrated", it) }
        assertEquals(true, model.uiState.value.isLoading)
        runCurrent()
        assertEquals(HistoryPeriod.WEEK, model.uiState.value.indicators?.period)
        assertEquals(listOf("Hoje"), model.uiState.value.visibleItems.map { it.title })
        val indicators = model.uiState.value.indicators
        model.setFilter(ActivityType.WORKOUT)
        runCurrent()
        assertEquals(emptyList<String>(), model.uiState.value.visibleItems.map { it.title })
        assertEquals(indicators, model.uiState.value.indicators)
        model.setFilter(null)
        model.setPeriod(HistoryPeriod.MONTH)
        model.setGoal(70)
        runCurrent()
        assertEquals(2, model.uiState.value.visibleItems.size)
        assertEquals(70, model.uiState.value.goalPercent)
        assertEquals(HistoryPeriod.MONTH, model.uiState.value.indicators?.period)
        local = HistoryLocalContext(LocalDate.of(2026, 11, 19), ZoneId.of("Asia/Tokyo"))
        model.refreshLocalDate()
        runCurrent()
        assertEquals(local.today, model.uiState.value.indicators?.window?.end)
        assertEquals(local.zone, model.uiState.value.localZone)
    }

    @Test
    fun `correcting a habit updates the record and indicator totals`() = runTest(dispatcher) {
        val today = LocalDate.of(2026, 11, 18)
        val habit = Habit(id = 8, name = "Leitura", frequency = HabitFrequency.Daily, createdAt = 1, updatedAt = 1)
        val calendars = MutableStateFlow(listOf(HabitCalendar(habit,
            listOf(HabitPlan(today, HabitFrequency.Daily, HabitStatus.ACTIVE)), emptyList())))
        val repository = object : HabitRepository by habits {
            override fun observeHabitCalendars() = calendars
            override suspend fun correctOccurrence(habitId: Long, date: LocalDate, completed: Boolean): Result<Unit> {
                assertEquals(habit.id, habitId)
                val occurrence = HabitOccurrence(habitId = habitId, date = date,
                    status = if (completed) HabitOccurrenceStatus.COMPLETED else HabitOccurrenceStatus.SKIPPED,
                    completedAt = if (completed) Instant.parse("2026-11-18T15:00:00Z").toEpochMilli() else null,
                    createdAt = 1, updatedAt = 1)
                calendars.value = listOf(calendars.value.single().copy(occurrences = listOf(occurrence)))
                return Result.success(Unit)
            }
        }
        val model = createIntegratedModel(repository)
        runCurrent()
        assertTrue(model.uiState.value.visibleItems.isEmpty())
        assertEquals(0, model.uiState.value.indicators!!.totals.completed)
        assertEquals(1, model.uiState.value.indicators!!.totals.categories.getValue(ActivityType.HABIT).total)
        model.correctOccurrence(habit.id, today, true)
        runCurrent()
        assertEquals(listOf("Leitura"), model.uiState.value.visibleItems.map { it.title })
        assertEquals("COMPLETED", model.uiState.value.visibleItems.single().status)
        assertEquals(1, model.uiState.value.indicators!!.totals.completed)
        assertEquals(1, model.uiState.value.indicators!!.totals.categories.getValue(ActivityType.HABIT).completed)
        model.correctOccurrence(habit.id, today, false)
        runCurrent()
        assertEquals("Não fiz", model.uiState.value.visibleItems.single().status)
        assertEquals(0, model.uiState.value.indicators!!.totals.completed)
    }

    @Test
    fun `global empty interval empty and chip empty are distinguishable`() = runTest(dispatcher) {
        val model = createIntegratedModel()
        assertTrue(model.uiState.value.isLoading)
        runCurrent()
        assertFalse(model.uiState.value.isLoading)
        assertNull(model.uiState.value.errorMessage)
        assertFalse(model.uiState.value.indicators!!.hasAnyData)
        assertTrue(model.uiState.value.visibleItems.isEmpty())
        tasks.completedTasks.value = listOf(Task(id = 3, title = "Anterior", status = TaskStatus.COMPLETED,
            createdAt = 1, updatedAt = 1, completedAt = Instant.parse("2026-11-01T15:00:00Z").toEpochMilli()))
        runCurrent()
        assertTrue(model.uiState.value.indicators!!.hasAnyData)
        assertTrue(model.uiState.value.visibleItems.isEmpty())
        assertEquals(0, model.uiState.value.indicators!!.totals.validDays)
        model.setPeriod(HistoryPeriod.MONTH)
        runCurrent()
        assertEquals(1, model.uiState.value.visibleItems.size)
        val indicators = model.uiState.value.indicators
        model.setFilter(ActivityType.HABIT)
        runCurrent()
        assertTrue(model.uiState.value.visibleItems.isEmpty())
        assertEquals(ActivityType.HABIT, model.uiState.value.selectedFilter)
        assertEquals(indicators, model.uiState.value.indicators)
        model.setFilter(null)
        runCurrent()
        assertEquals(1, model.uiState.value.visibleItems.size)
    }

    @Test
    fun `source failure ends loading with error rather than empty indicators`() = runTest(dispatcher) {
        val failure = object : HabitRepository by habits {
            override fun observeHabitCalendars() = flow<List<HabitCalendar>> { throw IllegalStateException("Falha de leitura") }
        }
        val model = createIntegratedModel(failure)
        runCurrent()
        assertFalse(model.uiState.value.isLoading)
        assertEquals("Falha de leitura", model.uiState.value.errorMessage)
        assertNull(model.uiState.value.indicators)
    }

    @Test
    fun `correction and preference errors are displayed and can be cleared`() = runTest(dispatcher) {
        val failure = object : HabitRepository by habits {
            override suspend fun correctOccurrence(habitId: Long, date: LocalDate, completed: Boolean) =
                Result.failure<Unit>(IllegalStateException("Falha de correção"))
        }
        val preferences = object : HistoryGoalPreferences {
            override val goalPercentage = flowOf(80)
            override suspend fun setGoalPercentage(percentage: Int) { error("Falha ao salvar") }
        }
        val model = createIntegratedModel(failure, preferences)
        runCurrent()
        model.correctOccurrence(1, LocalDate.of(2026, 11, 18), true)
        runCurrent()
        assertEquals("Falha de correção", model.uiState.value.errorMessage)
        assertNotNull(model.uiState.value.indicators)
        model.clearError()
        assertNull(model.uiState.value.errorMessage)
        model.setGoal(70)
        runCurrent()
        assertEquals("Falha ao salvar", model.uiState.value.errorMessage)
        assertEquals(80, model.uiState.value.goalPercent)
    }

    private fun createIntegratedModel(repository: HabitRepository = habits, preferences: HistoryGoalPreferences? = null): HistoryViewModel {
        val local = HistoryLocalContext(LocalDate.of(2026, 11, 18), ZoneId.of("America/Sao_Paulo"))
        return HistoryViewModel(GetConsolidatedHistoryUseCase(repository, tasks, workouts, haircare), repository,
            indicatorsUseCase = GetHistoryIndicatorsUseCase(repository, tasks, workouts, haircare),
            goalPreferences = preferences, localContexts = flowOf(local), currentLocalContext = { local },
        ).also { viewModelStore.put("integrated", it) }
    }

    private fun createViewModel() = HistoryViewModel(
        habitRepository = habits,
        getConsolidatedHistoryUseCase = GetConsolidatedHistoryUseCase(
            habitRepository = habits,
            taskRepository = tasks,
            workoutRepository = workouts,
            haircareRepository = haircare,
            dates = kotlinx.coroutines.flow.flowOf(LocalDate.of(2026, 11, 18)),
        ),
    ).also { viewModelStore.put("history", it) }
}
