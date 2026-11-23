package com.ego.mobile.feature.routines.workouts

import android.content.Context
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ego.mobile.MainActivity
import com.ego.mobile.data.local.EgoDatabase
import com.ego.mobile.data.local.entity.WorkoutExerciseEntity
import com.ego.mobile.data.local.entity.WorkoutSessionEntity
import com.ego.mobile.data.repository.WorkoutRepositoryImpl
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class WorkoutRegressionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var database: EgoDatabase

    @Before
    fun createInMemoryDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, EgoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeInMemoryDatabase() {
        database.close()
    }

    @Test
    fun selectedDestinationSurvivesActivityRecreation() {
        listOf("Início", "Hábitos", "Tarefas", "Treinos", "Cabelo").forEach { destination ->
            val tab = hasContentDescription(destination) and hasClickAction()
            composeRule.onNode(tab).performClick()
            composeRule.activityRule.scenario.recreate()
            composeRule.onNode(tab).assertIsSelected()
        }
    }

    @Test
    fun workoutHistoryRendersSeveralCompletedRecordsInsideWorkoutScreen() {
        val sessionIds = runBlocking {
            (0 until 3).map { index ->
                val sessionId = database.workoutDao().insertSession(
                    WorkoutSessionEntity(
                        title = "Treino de regressão ${index + 1}",
                        startedAt = 1_700_000_000_000L + index * 10_000L,
                        endedAt = 1_700_000_060_000L + index * 10_000L,
                        status = "COMPLETED",
                    ),
                )
                val exerciseId = database.workoutDao().insertExercise(
                    WorkoutExerciseEntity(
                        sessionId = sessionId,
                        name = "Exercício ${index + 1}",
                        orderIndex = 0,
                        setsCount = 3,
                    ),
                )
                database.workoutDao().insertSets(listOf(com.ego.mobile.data.local.entity.WorkoutSetEntity(
                    exerciseId = exerciseId, position = 0, weightKg = 50.0, reps = 8, completed = true)))
                sessionId
            }
        }
        val viewModel = WorkoutViewModel(WorkoutRepositoryImpl(database.workoutDao()))

        composeRule.activity.runOnUiThread {
            composeRule.activity.setContent {
                MaterialTheme {
                    WorkoutScreen(viewModel = viewModel)
                }
            }
        }

        composeRule.waitUntil(5_000) { !viewModel.uiState.value.isLoading }
        composeRule.onNodeWithTag("workout_overview").performScrollToNode(hasText("Histórico"))
        composeRule.onNodeWithText("Histórico").assertIsDisplayed()
        repeat(3) { index ->
            val sessionTag = hasTestTag("workout_history_session_${sessionIds[index]}")
            composeRule.onNodeWithTag("workout_overview")
                .performScrollToNode(hasText("Treino de regressão ${index + 1}"))
            composeRule.onNodeWithText("Treino de regressão ${index + 1}").assertIsDisplayed()
            composeRule.onNodeWithTag("workout_overview")
                .performScrollToNode(hasText("Exercício ${index + 1}") and hasAnyAncestor(sessionTag))
            composeRule.onNode(
                hasText("Exercício ${index + 1}") and
                    hasAnyAncestor(sessionTag),
            ).assertIsDisplayed()
        }
    }
}
