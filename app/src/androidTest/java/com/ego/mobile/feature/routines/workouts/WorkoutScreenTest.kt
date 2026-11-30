package com.ego.mobile.feature.routines.workouts

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.room.Room
import com.ego.mobile.MainActivity
import com.ego.mobile.data.local.EgoDatabase
import com.ego.mobile.data.local.entity.WorkoutExerciseEntity
import com.ego.mobile.data.local.entity.WorkoutSessionEntity
import com.ego.mobile.data.repository.WorkoutRepositoryImpl
import com.ego.mobile.data.repository.WorkoutTemplateRepositoryImpl
import com.ego.mobile.domain.model.SetChange
import com.ego.mobile.domain.model.WorkoutSessionStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class WorkoutScreenTest {
    @get:Rule val composeRule = createAndroidComposeRule<MainActivity>()
    private lateinit var database: EgoDatabase

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, EgoDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After fun tearDown() = database.close()

    @Test fun pausedOutOfOrderExecutionRestoresAndProjectsHistory() = runBlocking {
        val repo = WorkoutRepositoryImpl(database.workoutDao())
        val session = repo.startSession("Treino A", 1000).getOrThrow()
        fun exercise(name: String, order: Int, goal: String) = com.ego.mobile.domain.model.WorkoutExercise(
            sessionId = session.id, name = name, orderIndex = order, setsCount = 3, reps = goal, weightKg = 40.0)
        val pressId = repo.addExercise(exercise("Supino", 0, "10")).getOrThrow()
        repo.addExercise(exercise("Remada", 1, "8–12")).getOrThrow()
        val active = repo.getActiveSessionSync()!!
        val (press, row) = active.exercises
        assertEquals(listOf(10,10,10), press.sets.map { it.reps })
        assertTrue(row.sets.all { it.reps == null })
        assertTrue(repo.completeSession(session.id).isFailure)
        repo.pauseSession(session.id).getOrThrow()
        val paused = repo.getActiveSessionSync()!!
        assertEquals(paused.durationMillis(now = 5000), paused.durationMillis(now = 9000))
        suspend fun change(id: Long, change: SetChange) = repo.changeSet(id, change).getOrThrow()
        val rowId = row.sets.last().id
        change(rowId, SetChange.Repetitions(14))
        change(rowId, SetChange.Check(true))
        change(rowId, SetChange.Repetitions(8))
        assertTrue(repo.getActiveSessionSync()!!.exercises.last().sets.last().completed)
        change(rowId, SetChange.Check(true))
        assertTrue(repo.getActiveSessionSync()!!.exercises.last().sets.last().completed)
        change(rowId, SetChange.Repetitions(0))
        assertTrue(repo.changeSet(rowId, SetChange.Check(true)).isFailure)
        change(rowId, SetChange.Weight(null))
        change(rowId, SetChange.Repetitions(12))
        change(rowId, SetChange.Check(true))
        change(rowId, SetChange.Check(false))
        assertTrue(repo.changeSet(rowId, SetChange.Weight(-1.0)).isFailure)
        assertTrue(repo.changeSet(rowId, SetChange.Weight(Double.NaN)).isFailure)
        assertTrue(repo.changeSet(rowId, SetChange.Weight(Double.POSITIVE_INFINITY)).isFailure)
        val original = press.sets.first().id
        change(original, SetChange.Check(true))
        change(press.sets.last().id, SetChange.Weight(42.5))
        change(press.sets.last().id, SetChange.Repetitions(8))
        repo.appendSet(pressId).getOrThrow()
        val fourth = repo.getActiveSessionSync()!!.exercises.first().sets.last()
        assertEquals(42.5, fourth.weightKg!!, 0.0)
        assertEquals(8, fourth.reps)
        assertTrue(!fourth.completed)
        change(fourth.id, SetChange.Check(true))
        change(press.sets.last().id, SetChange.Weight(60.0))
        change(press.sets[1].id, SetChange.Remove)
        assertEquals(listOf(original, press.sets.last().id, fourth.id),
            repo.getActiveSessionSync()!!.exercises.first().sets.map { it.id })
        repo.completeSession(session.id).getOrThrow()
        val endedAt = repo.getCompletedSessions().first().single().endedAt
        repo.completeSession(session.id).getOrThrow()
        assertEquals(endedAt, repo.getCompletedSessions().first().single().endedAt)
        assertTrue(repo.changeSet(original, SetChange.Check(false)).isFailure)
        val done = repo.getCompletedSessions().first().single().exercises.single()
        assertEquals("Supino", done.name)
        assertEquals(listOf(40.0, 42.5), done.sets.map { it.weightKg })
        val stats = com.ego.mobile.domain.usecase.GetWorkoutStatisticsUseCase(repo)()
        assertEquals(42.5, stats.exerciseLoads.single().maxLoadKg!!, 0.0)
    }

    @Test fun concurrentStartsRollbackAndResumeExistingEmptyWorkout() = runBlocking {
        val repo = WorkoutRepositoryImpl(database.workoutDao())
        val models = WorkoutTemplateRepositoryImpl(database.trainingModelDao(), database.trainingModelExerciseDao(), repo)
        val model = com.ego.mobile.domain.model.WorkoutTemplate(name = "Modelo", exercises = listOf(
            com.ego.mobile.domain.model.WorkoutTemplateExercise(name = "Supino", orderIndex = 0, setsCount = 3, reps = "10"),
            com.ego.mobile.domain.model.WorkoutTemplateExercise(name = "Remada", orderIndex = 1, setsCount = 3, reps = "8–12")))
        val modelId = models.saveTemplate(model).getOrThrow()
        val sql = database.openHelper.writableDatabase
        sql.execSQL("CREATE TRIGGER fail_second BEFORE INSERT ON workout_exercises WHEN NEW.orderIndex=1 BEGIN SELECT RAISE(ABORT,'test'); END")
        assertTrue(models.applyTemplate(modelId, 1000).isFailure)
        assertEquals(null, repo.getActiveSessionSync())
        sql.execSQL("DROP TRIGGER fail_second")
        val starts = (1..3).map { async { models.applyTemplate(modelId, 1000).getOrThrow() } }.awaitAll()
        assertEquals(1, starts.map { it.id }.distinct().size)
        assertTrue(starts.all { it.exercises.map { ex -> ex.sets.size } == listOf(3,3) })
        repo.changeSet(starts.first().exercises.last().sets.first().id, SetChange.Repetitions(14)).getOrThrow()
        assertEquals("8–12", models.getTemplate(modelId)!!.exercises.last().reps)
        repo.deleteSession(starts.first().id).getOrThrow()
        val free = repo.startSession("Livre", 2000).getOrThrow()
        assertEquals(free, models.applyTemplate(modelId, 3000).getOrThrow())
    }

    @Test fun addExerciseRollsBackWhenSetInsertFails() = runBlocking {
        val repo = WorkoutRepositoryImpl(database.workoutDao())
        val session = repo.startSession("Rollback séries", 1000).getOrThrow()
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_set_insert BEFORE INSERT ON workout_sets " +
                "BEGIN SELECT RAISE(ABORT, 'forced set failure'); END",
        )

        val result = repo.addExercise(com.ego.mobile.domain.model.WorkoutExercise(
            sessionId = session.id, name = "Supino", setsCount = 3, reps = "10", weightKg = 40.0,
        ))

        assertTrue(result.isFailure)
        assertTrue(repo.getActiveSessionSync()!!.exercises.isEmpty())
    }

    @Test fun editingExerciseMetadataDoesNotRewriteRecordedSets() = runBlocking {
        val repo = WorkoutRepositoryImpl(database.workoutDao())
        val session = repo.startSession("Metadados", 1000).getOrThrow()
        val exerciseId = repo.addExercise(com.ego.mobile.domain.model.WorkoutExercise(
            sessionId = session.id, name = "Supino", setsCount = 2, reps = "10", weightKg = 40.0,
        )).getOrThrow()
        val original = repo.getActiveSessionSync()!!.exercises.single().sets
        repo.changeSet(original.first().id, SetChange.Repetitions(8)).getOrThrow()
        repo.changeSet(original.first().id, SetChange.Check(true)).getOrThrow()
        val before = repo.getActiveSessionSync()!!.exercises.single().sets

        repo.updateExercise(repo.getActiveSessionSync()!!.exercises.single().copy(
            name = "Supino inclinado", notes = "Pegada neutra", setsCount = 1, reps = "15", weightKg = 90.0,
        )).getOrThrow()

        val after = repo.getActiveSessionSync()!!.exercises.single()
        assertEquals(exerciseId, after.id)
        assertEquals("Supino inclinado", after.name)
        assertEquals("Pegada neutra", after.notes)
        assertEquals(before, after.sets)
    }

    @Test fun editCheckRemoveAndFinishThroughWorkoutScreen() {
        val repo = WorkoutRepositoryImpl(database.workoutDao())
        runBlocking {
            val session = repo.startSession("Treino A", 1000).getOrThrow()
            repo.addExercise(com.ego.mobile.domain.model.WorkoutExercise(sessionId = session.id,
                name = "Supino reto", setsCount = 3, reps = "10", weightKg = 40.0)).getOrThrow()
        }
        val vm = WorkoutViewModel(repo)
        composeRule.activity.runOnUiThread { composeRule.activity.setContent { MaterialTheme { WorkoutScreen(vm) } } }
        val first = "Supino reto, série 1, "
        val last = "Supino reto, série 3, "
        fun tap(label: String) = composeRule.onNodeWithText(label).performClick()
        fun waitFor(count: Int) = composeRule.waitUntil(5000) {
            vm.uiState.value.activeSession?.exercises?.single()?.sets?.count { it.completed } == count
        }
        tap("Finalizar treino")
        tap("Continuar")
        composeRule.onNodeWithContentDescription(first + "carga em kg").performTextReplacement("")
        composeRule.onNodeWithContentDescription(first + "repetições").performTextReplacement("12.5")
        assertEquals(10, vm.uiState.value.activeSession?.exercises?.single()?.sets?.first()?.reps)
        composeRule.onNodeWithContentDescription(first + "repetições").performTextReplacement("12")
        composeRule.onNodeWithContentDescription(first + "concluída").performClick()
        waitFor(1)
        composeRule.onNodeWithContentDescription(last + "carga em kg").performTextReplacement("12,5")
        composeRule.onNodeWithContentDescription(last + "repetições").performTextReplacement("8")
        composeRule.onNodeWithContentDescription(last + "concluída").performClick()
        waitFor(2)
        tap("Finalizar treino")
        composeRule.onNodeWithText("2 de 3 séries concluídas.").assertIsDisplayed()
        tap("Cancelar")
        composeRule.onNodeWithContentDescription("Opções do exercício").performClick()
        tap("Remover série 1")
        tap("Cancelar")
        composeRule.onNodeWithContentDescription(first + "concluída").assertIsOn()
        composeRule.onNodeWithContentDescription("Opções do exercício").performClick()
        tap("Remover série 1")
        tap("Remover")
        waitFor(1)
        composeRule.onNodeWithContentDescription("Opções do exercício").performClick()
        tap("Adicionar série")
        composeRule.waitUntil(5000) { vm.uiState.value.activeSession?.exercises?.single()?.sets?.size == 3 }
        waitFor(1)
        composeRule.onNodeWithContentDescription(last + "concluída").assertIsOff()
        tap("Finalizar treino")
        tap("Sim, Finalizar")
        composeRule.waitUntil(5000) { vm.uiState.value.completedSessions.size == 1 }
        val result = vm.uiState.value.completedSessions.single().exercises.single().sets.single()
        assertEquals(12.5, result.weightKg!!, 0.0)
        assertEquals(8, result.reps)
    }

    @Test fun zeroOfZeroCanContinueOrDiscardWithoutHistory() {
        val repo = WorkoutRepositoryImpl(database.workoutDao())
        val vm = WorkoutViewModel(repo)
        composeRule.activity.runOnUiThread { composeRule.activity.setContent { MaterialTheme { WorkoutScreen(vm) } } }

        runBlocking { repo.startSession("Livre sem linhas", System.currentTimeMillis()).getOrThrow() }
        composeRule.waitUntil(5_000) { vm.uiState.value.activeSession?.title == "Livre sem linhas" }
        composeRule.onNodeWithText("Finalizar treino").performClick()
        composeRule.onNodeWithText("0 de 0 séries concluídas.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Continuar").performClick()
        assertEquals("Livre sem linhas", vm.uiState.value.activeSession?.title)
        composeRule.onNodeWithText("Pausar").performClick()
        composeRule.waitUntil(5_000) {
            vm.uiState.value.activeSession?.status == WorkoutSessionStatus.PAUSED
        }
        composeRule.onNodeWithText("Retomar").performClick()
        composeRule.waitUntil(5_000) {
            vm.uiState.value.activeSession?.status == WorkoutSessionStatus.IN_PROGRESS
        }
        composeRule.onNodeWithText("Pausar").assertIsDisplayed()

        composeRule.onNodeWithText("Finalizar treino").performClick()
        composeRule.onNodeWithText("Descartar treino").performClick()
        composeRule.onNodeWithText("Descartar").performClick()
        composeRule.waitUntil(5_000) {
            vm.uiState.value.activeSession == null && vm.uiState.value.completedSessions.isEmpty()
        }
        assertTrue(vm.uiState.value.completedSessions.isEmpty())
        composeRule.onNode(hasText("Iniciar treino") and hasClickAction()).performClick()
        composeRule.onNodeWithText("Novo treino").assertIsDisplayed()

    }

    @Test fun zeroOfThreeCanContinueOrDiscardWithoutHistory() {
        val repo = WorkoutRepositoryImpl(database.workoutDao())
        val vm = WorkoutViewModel(repo)
        composeRule.activity.runOnUiThread { composeRule.activity.setContent { MaterialTheme { WorkoutScreen(vm) } } }
        runBlocking {
            val session = repo.startSession("Livre três séries", System.currentTimeMillis()).getOrThrow()
            repo.addExercise(com.ego.mobile.domain.model.WorkoutExercise(
                sessionId = session.id, name = "Supino", setsCount = 3, reps = null,
            )).getOrThrow()
        }
        composeRule.waitUntil(5_000) {
            vm.uiState.value.activeSession?.let { it.title == "Livre três séries" && it.exercises.singleOrNull()?.sets?.size == 3 } == true
        }
        composeRule.onNodeWithText("Finalizar treino").performClick()
        composeRule.onNodeWithText("0 de 3 séries concluídas.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Continuar").performClick()
        assertEquals(3, vm.uiState.value.activeSession?.exercises?.single()?.sets?.size)

        composeRule.onNodeWithText("Finalizar treino").performClick()
        composeRule.onNodeWithText("Descartar treino").performClick()
        composeRule.onNodeWithText("Descartar").performClick()
        composeRule.waitUntil(5_000) { vm.uiState.value.activeSession == null }
        assertTrue(vm.uiState.value.completedSessions.isEmpty())
    }

    @Test fun templateAndLoadEvolutionAreShownAlongsideHistory() {
        runBlocking {
            val dao = database.trainingModelDao()
            val templateRepository = WorkoutTemplateRepositoryImpl(
                dao, database.trainingModelExerciseDao(), WorkoutRepositoryImpl(database.workoutDao()),
            )
            templateRepository.saveTemplate(com.ego.mobile.domain.model.WorkoutTemplate(
                name = "Força A",
                exercises = listOf(com.ego.mobile.domain.model.WorkoutTemplateExercise(
                    name = "Supino", orderIndex = 0, setsCount = 3, reps = "8-10", weightKg = 40.0,
                )),
            )).getOrThrow()
            val id = database.workoutDao().insertSession(WorkoutSessionEntity(
                title = "Treino concluído", startedAt = 1_700_000_000_000L,
                endedAt = 1_700_000_600_000L, status = "COMPLETED",
            ))
            val exerciseId = database.workoutDao().insertExercise(WorkoutExerciseEntity(
                sessionId = id, name = "Supino", orderIndex = 0, setsCount = 3, weightKg = 50.0,
            ))
            database.workoutDao().insertSets(listOf(com.ego.mobile.data.local.entity.WorkoutSetEntity(
                exerciseId = exerciseId, position = 0, weightKg = 50.0, reps = 8, completed = true)))
        }
        val workoutRepository = WorkoutRepositoryImpl(database.workoutDao())
        val viewModel = WorkoutViewModel(workoutRepository, templateRepository = WorkoutTemplateRepositoryImpl(
            database.trainingModelDao(), database.trainingModelExerciseDao(), workoutRepository,
        ))
        composeRule.activity.runOnUiThread {
            composeRule.activity.setContent { MaterialTheme { WorkoutScreen(viewModel) } }
        }
        composeRule.waitUntil(5_000) { !viewModel.uiState.value.isLoading }
        listOf("Modelos de treino", "Força A", "Estatísticas", "1 treino concluído", "Maior carga por treino", "Histórico").forEach {
            composeRule.onNodeWithTag("workout_overview").performScrollToNode(hasText(it))
            composeRule.onNodeWithText(it).assertIsDisplayed()
        }
        composeRule.onNodeWithTag("workout_overview").performScrollToNode(hasText("Modelos de treino"))
        composeRule.onNodeWithText("Criar modelo").assertIsDisplayed()
        composeRule.onNodeWithText("Criar modelo").performClick()
        composeRule.onNodeWithText("Nome do modelo").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithTag("workout_overview").performScrollToNode(hasText("Força A"))
        val actions = listOf("Iniciar", "Editar", "Excluir").map { label ->
            composeRule.onNodeWithText(label, substring = false).fetchSemanticsNode().boundsInRoot
        }
        val minimumTargetPx = 48f * composeRule.activity.resources.displayMetrics.density
        actions.forEach { bounds ->
            assertTrue("Action target must be at least 48dp wide: $bounds", bounds.width >= minimumTargetPx)
            assertTrue("Action target must be at least 48dp high: $bounds", bounds.height >= minimumTargetPx)
        }
        actions.zipWithNext().forEach { (first, second) ->
            val overlaps = first.left < second.right && first.right > second.left &&
                first.top < second.bottom && first.bottom > second.top
            assertTrue("Template actions must not overlap: $first / $second", !overlaps)
        }
        composeRule.onNodeWithText("50 kg").assertExists()
        composeRule.onNodeWithTag("workout_overview").performScrollToNode(hasText("Força A"))
        composeRule.onNodeWithText("Iniciar", substring = false).performClick()
        composeRule.waitUntil(5_000) { viewModel.uiState.value.activeSession?.exercises?.size == 1 }
        assertEquals("Força A", viewModel.uiState.value.activeSession?.title)
        assertEquals("Supino", viewModel.uiState.value.activeSession?.exercises?.single()?.name)
        runBlocking {
            val saved = WorkoutTemplateRepositoryImpl(
                database.trainingModelDao(), database.trainingModelExerciseDao(), WorkoutRepositoryImpl(database.workoutDao()),
            ).observeTemplates().first()
            assertEquals(40.0, saved.single().exercises.single().weightKg!!, 0.0)
            assertEquals("Força A", database.workoutDao().getActiveSessionSync()?.session?.title)
        }
    }
}
