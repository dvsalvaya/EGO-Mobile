package com.ego.mobile.feature.history

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ego.mobile.data.local.EgoDatabase
import com.ego.mobile.data.repository.HabitRepositoryImpl
import com.ego.mobile.data.repository.HaircareRepositoryImpl
import com.ego.mobile.data.repository.TaskRepositoryImpl
import com.ego.mobile.data.repository.WorkoutRepositoryImpl
import com.ego.mobile.domain.model.Habit
import com.ego.mobile.domain.model.HabitFrequency
import com.ego.mobile.domain.model.Task
import com.ego.mobile.domain.usecase.GetConsolidatedHistoryUseCase
import com.ego.mobile.domain.usecase.GetHistoryIndicatorsUseCase
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HistoryScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var database: EgoDatabase
    private lateinit var viewModel: HistoryViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, EgoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val habitRepository = HabitRepositoryImpl(
            habitDao = database.habitDao(),
            habitOccurrenceDao = database.habitOccurrenceDao(),
        )
        val taskRepository = TaskRepositoryImpl(database.taskDao())
        val workoutRepository = WorkoutRepositoryImpl(database.workoutDao())
        val haircareRepository = HaircareRepositoryImpl(database.haircareDao())
        viewModel = HistoryViewModel(
            GetConsolidatedHistoryUseCase(
                habitRepository,
                taskRepository,
                workoutRepository,
                haircareRepository,
            ),
            habitRepository,
            indicatorsUseCase = GetHistoryIndicatorsUseCase(habitRepository, taskRepository, workoutRepository, haircareRepository),
        )
        runBlocking {
            val now = System.currentTimeMillis()
            val habitId = habitRepository.saveHabit(
                Habit(
                    name = "Meditar",
                    frequency = HabitFrequency.Daily,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            habitRepository.completeOccurrence(
                habitId = habitId,
                dateCivil = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString(),
            ).getOrThrow()

            val taskId = taskRepository.createTask(
                Task(
                    title = "Revisar proposta",
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            taskRepository.completeTask(taskId, now + 1_000L).getOrThrow()
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun correctsTheDisplayedDayInBothDirections() {
        composeRule.setContent { MaterialTheme { HistoryScreen(viewModel) } }
        composeRule.waitUntil(5_000) { viewModel.uiState.value.items.any { it.title == "Meditar" } }
        scrollTo("04 · REGISTRO")
        filter("Hábitos")
        scrollTo("Meditar")
        composeRule.onNodeWithText("Meditar").performClick()
        composeRule.onNodeWithText("Não fiz").performClick()
        composeRule.waitUntil(5_000) { viewModel.uiState.value.visibleItems.singleOrNull()?.status == "Não fiz" }
        composeRule.onNodeWithText("Fiz nesse dia").performClick()
        composeRule.waitUntil(5_000) { viewModel.uiState.value.visibleItems.singleOrNull()?.status == "COMPLETED" }
        composeRule.onNodeWithText("Fechar").performClick()
        composeRule.onNodeWithText("Meditar").assertIsDisplayed()
    }

    @Test
    fun showsTimelineAndFiltersByActivityType() {
        var navigatedBack = false
        composeRule.setContent {
            MaterialTheme {
                HistoryScreen(viewModel = viewModel, onBack = { navigatedBack = true })
            }
        }
        composeRule.waitUntil(5_000) {
            !viewModel.uiState.value.isLoading
        }

        composeRule.onNodeWithText("Histórico").assertIsDisplayed()
        scrollTo("Revisar proposta")
        composeRule.onNodeWithText("HOJE,", substring = true).assertExists()
        composeRule.onNodeWithText("Revisar proposta").assertIsDisplayed()
        composeRule.onNodeWithText("Meditar").assertIsDisplayed()

        scrollTo("04 · REGISTRO")
        filter("Hábitos")
        scrollTo("Meditar")
        composeRule.onNodeWithText("Meditar").assertIsDisplayed()
        composeRule.onAllNodesWithText("Revisar proposta").assertCountEquals(0)

        scrollTo("04 · REGISTRO")
        filter("Tarefas")
        scrollTo("Revisar proposta")
        composeRule.onNodeWithText("Revisar proposta").assertIsDisplayed()
        composeRule.onAllNodesWithText("Meditar").assertCountEquals(0)

        scrollTo("04 · REGISTRO")
        filter("Treinos")
        scrollTo("Limpar filtro")
        composeRule.onNodeWithText("Limpar filtro").performClick()
        composeRule.onNodeWithText("Meditar").assertIsDisplayed()
        composeRule.onNodeWithText("Revisar proposta").assertIsDisplayed()
        scrollTo("Histórico")
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        composeRule.runOnIdle { assertTrue(navigatedBack) }
    }

    private fun scrollTo(text: String) {
        composeRule.onNodeWithTag("history-list").performScrollToNode(hasText(text))
    }

    private fun filter(text: String) {
        composeRule.onNode(hasText(text) and hasAnyAncestor(hasTestTag("history-filters"))).performClick()
    }
}
