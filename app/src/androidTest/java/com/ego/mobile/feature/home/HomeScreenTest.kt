package com.ego.mobile.feature.home

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ego.mobile.data.local.EgoDatabase
import com.ego.mobile.data.repository.HabitRepositoryImpl
import com.ego.mobile.data.repository.HaircareRepositoryImpl
import com.ego.mobile.data.repository.TaskRepositoryImpl
import com.ego.mobile.data.repository.WorkoutRepositoryImpl
import com.ego.mobile.domain.model.Task
import com.ego.mobile.domain.model.habitZone
import com.ego.mobile.domain.usecase.GetHabitDayGridUseCase
import com.ego.mobile.domain.usecase.GetHomeSummaryUseCase
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var database: EgoDatabase
    private lateinit var viewModel: HomeViewModel
    private lateinit var habitRepository: HabitRepositoryImpl
    private lateinit var taskRepository: TaskRepositoryImpl
    private lateinit var workoutRepository: WorkoutRepositoryImpl
    private val today = LocalDate.of(2026, 11, 13)
    private var continuedRoutine = false

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, EgoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        habitRepository = HabitRepositoryImpl(database.habitDao(), habitOccurrenceDao = database.habitOccurrenceDao())
        taskRepository = TaskRepositoryImpl(database.taskDao())
        workoutRepository = WorkoutRepositoryImpl(database.workoutDao())
        val haircareRepository = HaircareRepositoryImpl(database.haircareDao())
        viewModel = HomeViewModel(
            getHomeSummaryUseCase = GetHomeSummaryUseCase(
                habitRepository,
                taskRepository,
                workoutRepository,
                haircareRepository,
                today = { today },
            ),
            habitRepository = habitRepository,
            taskRepository = taskRepository,
            workoutRepository = workoutRepository,
            haircareRepository = haircareRepository,
            getHabitDayGridUseCase = GetHabitDayGridUseCase(habitRepository, today = { today }),
            clock = { 1_000L },
            today = { today },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun showsQuickActionsAndTodaySummarySections() {
        composeRule.setContent {
            MaterialTheme {
                HomeScreen(viewModel = viewModel)
            }
        }

        composeRule.waitUntil(5_000) {
            viewModel.uiState.value is HomeUiState.Content
        }
        composeRule.onNodeWithContentDescription("Ver histórico").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Criar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Sua semana"))
        composeRule.onNodeWithText("Sua semana").assertIsDisplayed()
        composeRule.onNodeWithText("Ver histórico").assertIsDisplayed()
    }

    @Test
    fun emptySummaryLinksToHabitAndTaskLists() {
        var habitsOpened = false
        var tasksOpened = false
        composeRule.setContent {
            MaterialTheme {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenHabits = { habitsOpened = true },
                    onOpenTasks = { tasksOpened = true },
                )
            }
        }
        composeRule.waitUntil(5_000) { viewModel.uiState.value is HomeUiState.Content }
        composeRule.onNodeWithText("Adicionar tarefa").performClick()
        composeRule.onNodeWithText("Título").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithText("Adicionar hábito").performClick()
        composeRule.onNodeWithText("Nome").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithText("Nenhuma atividade para hoje.").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Ver hábitos"))
        composeRule.onNodeWithText("Ver hábitos").performClick()
        composeRule.onNodeWithText("Ver tarefas").performClick()
        composeRule.runOnIdle { assertTrue(habitsOpened && tasksOpened) }
    }

    @Test
    fun habitGridExposesSevenDatedAccessibleDaysAndCreateHasLargeTouchTarget() {
        composeRule.setContent { MaterialTheme { HomeScreen(viewModel = viewModel) } }
        composeRule.waitUntil(5_000) { viewModel.uiState.value is HomeUiState.Content }
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Sua semana"))

        composeRule.onAllNodes(hasContentDescription("hábitos concluídos", substring = true), useUnmergedTree = true)
            .assertCountEquals(5)
        composeRule.onAllNodes(hasContentDescription("dia futuro", substring = true), useUnmergedTree = true)
            .assertCountEquals(2)
        val createButton = composeRule.onNodeWithContentDescription("Criar")
        val minimumPx = with(composeRule.density) { 48.dp.toPx() }
        val bounds = createButton.fetchSemanticsNode().boundsInRoot
        assertTrue("Create target height should be at least 48dp", bounds.height >= minimumPx)
        assertTrue("Create target width should be at least 48dp", bounds.width >= minimumPx)
    }

    @Test
    fun dailyProgressIncludesAllDueTasksAndOnlyTodaysCompletions() {
        val noon = today.atTime(12, 0).atZone(habitZone).toInstant().toEpochMilli()
        runBlocking {
            repeat(5) { index ->
                val id = taskRepository.createTask(Task(title = "Entrega $index", dueAt = noon, createdAt = noon, updatedAt = noon))
                if (index == 0) taskRepository.completeTask(id, noon).getOrThrow()
            }
            val yesterday = today.minusDays(1).atStartOfDay(habitZone).toInstant().toEpochMilli()
            val old = taskRepository.createTask(Task(title = "Entrega anterior", createdAt = yesterday, updatedAt = yesterday))
            taskRepository.completeTask(old, yesterday).getOrThrow()
        }
        composeRule.setContent { MaterialTheme { HomeScreen(viewModel = viewModel) } }
        composeRule.waitUntil(5_000) {
            val state = viewModel.uiState.value as? HomeUiState.Content
            state?.summary?.priorityTasksTotal == 4 && state.completions.size == 1
        }
        composeRule.onNodeWithText("1 de 5 feitos hoje").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Entrega 0"))
        composeRule.onNodeWithText("Entrega 0").assertIsDisplayed()
    }

    @Test
    fun quickActionsOpenTheirCreationForms() {
        composeRule.setContent {
            MaterialTheme {
                HomeScreen(viewModel = viewModel)
            }
        }
        composeRule.waitUntil(5_000) {
            viewModel.uiState.value is HomeUiState.Content
        }

        openCreate("Novo hábito")
        composeRule.onNodeWithText("Frequência").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
        openCreate("Nova tarefa")
        composeRule.onNodeWithText("Título").assertIsDisplayed()
    }

    @Test
    fun createsHabitAndTaskFromTheHomeShortcuts() {
        composeRule.setContent {
            MaterialTheme {
                HomeScreen(viewModel = viewModel)
            }
        }
        composeRule.waitUntil(5_000) {
            viewModel.uiState.value is HomeUiState.Content
        }

        openCreate("Novo hábito")
        composeRule.onNodeWithText("Nome").performTextInput("Meditar")
        composeRule.onNodeWithText("Salvar hábito").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            runBlocking { habitRepository.observeAllHabits().first().any { it.name == "Meditar" } }
        }

        composeRule.waitUntil(5_000) {
            (viewModel.uiState.value as? HomeUiState.Content)
                ?.summary?.todayHabits?.any { it.title == "Meditar" } == true
        }

        val habitId = (viewModel.uiState.value as HomeUiState.Content).summary.todayHabits
            .first { it.title == "Meditar" }.habitId
        composeRule.onNodeWithText("0 de 1 feitos hoje").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_habit_complete_$habitId"))
        composeRule.onNodeWithTag("home_habit_complete_$habitId").performClick()
        composeRule.waitUntil(5_000) {
            (viewModel.uiState.value as? HomeUiState.Content)
                ?.summary?.todayHabits?.none { it.habitId == habitId } == true
        }
        composeRule.onNodeWithText("Hábito concluído").assertIsDisplayed()
        composeRule.onNodeWithText("Desfazer").performClick()
        composeRule.waitUntil(5_000) {
            (viewModel.uiState.value as? HomeUiState.Content)
                ?.summary?.todayHabits?.any { it.habitId == habitId } == true
        }

        openCreate("Nova tarefa")
        composeRule.onNodeWithText("Título").performTextInput("Revisar proposta")
        composeRule.onNodeWithText("Salvar tarefa").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            runBlocking { taskRepository.getOpenTasks().first().any { it.title == "Revisar proposta" } }
        }
    }

    @Test
    fun habitFormKeepsDialogOpenAndShowsInlineErrorsForInvalidInput() {
        composeRule.setContent {
            MaterialTheme { HomeScreen(viewModel = viewModel) }
        }
        composeRule.waitUntil(5_000) { viewModel.uiState.value is HomeUiState.Content }
        openCreate("Novo hábito")
        composeRule.onNodeWithText("Salvar hábito").performScrollTo().performClick()
        composeRule.onNodeWithText("Informe um nome.").assertIsDisplayed()
        composeRule.onNodeWithText("Frequência").assertIsDisplayed()

        composeRule.onNodeWithText("Nome").performTextInput("M".repeat(81))
        composeRule.onNodeWithText("Salvar hábito").performScrollTo().performClick()
        composeRule.onNodeWithText("Use no máximo 80 caracteres.").performScrollTo()
        composeRule.onNodeWithText("Use no máximo 80 caracteres.").assertIsDisplayed()
        composeRule.onNodeWithText("Frequência").assertIsDisplayed()
    }

    private fun openCreate(label: String) {
        composeRule.onNodeWithContentDescription("Criar").performClick()
        composeRule.onNodeWithText(label).performClick()
    }

    @Test
    fun overdueTaskAndActiveWorkoutAreClearlyActionable() {
        runBlocking {
            taskRepository.createTask(
                com.ego.mobile.domain.model.Task(
                    title = "Enviar proposta",
                    dueAt = 1L,
                    createdAt = 1L,
                    updatedAt = 1L,
                ),
            )
            assertTrue(workoutRepository.startSession("Treino de força", startedAt = 1L).isSuccess)
        }
        composeRule.setContent {
            MaterialTheme {
                HomeScreen(
                    viewModel = viewModel,
                    onContinueRoutine = { continuedRoutine = true },
                )
            }
        }
        composeRule.waitUntil(5_000) {
            viewModel.uiState.value is HomeUiState.Content &&
                (viewModel.uiState.value as HomeUiState.Content).summary.priorityTasks.isNotEmpty()
        }

        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Atrasada"))
        composeRule.onNodeWithText("Atrasada").assertIsDisplayed()
        composeRule.onNodeWithText("Enviar proposta").assertIsDisplayed()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasText("Continuar treino"))
        composeRule.onNodeWithText("Continuar treino").assertIsDisplayed()
        composeRule.onNodeWithText("Continuar treino").performClick()
        composeRule.runOnIdle { assertTrue(continuedRoutine) }
    }
}
