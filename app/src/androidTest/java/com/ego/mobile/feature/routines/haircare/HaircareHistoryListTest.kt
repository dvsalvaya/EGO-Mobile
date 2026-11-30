package com.ego.mobile.feature.routines.haircare

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.ego.mobile.domain.model.*
import com.ego.mobile.domain.repository.HaircareRepository
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HaircareHistoryListTest {
    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()
    private val today = LocalDate.of(2026, 11, 30)
    private val timestamp = Instant.parse("2026-11-30T10:00:00Z").toEpochMilli()

    private fun launch(repository: HistoryHaircareRepository): HaircareViewModel {
        val viewModel = HaircareViewModel(repository, clock = { timestamp }, today = { today })
        composeRule.setContent { MaterialTheme { HaircareScreen(viewModel) } }
        composeRule.waitUntil(5_000) { viewModel.uiState.value is HaircareUiState.ActiveRoutine }
        return viewModel
    }

    @Test fun historyShowsActualCompletionTimeAndNotesInNewestFirstOrder() {
        launch(HistoryHaircareRepository())
        composeRule.onNodeWithTag("haircare_active_screen").performScrollToNode(hasText("Histórico de cuidados"))
        composeRule.onNodeWithText("Histórico de cuidados").assertIsDisplayed()
        composeRule.onNodeWithTag("haircare_active_screen").performScrollToNode(hasText("Reconstrução concluída"))
        composeRule.onNodeWithText("Reconstrução concluída").assertIsDisplayed()
        composeRule.onNodeWithText("Notas: Máscara nutritiva").assertIsDisplayed()
        composeRule.onNodeWithText("Executada em 13/11/2026 às 07:00").assertIsDisplayed()
        val newer = composeRule.onNodeWithText("Reconstrução concluída").fetchSemanticsNode().boundsInRoot.top
        val older = composeRule.onNodeWithText("Nutrição concluída").fetchSemanticsNode().boundsInRoot.top
        assertTrue(newer < older)
    }

    @Test fun weekAndMonthCrossBoundaryAndEmptyDayHasDetails() {
        launch(HistoryHaircareRepository())
        composeRule.onNodeWithTag("haircare_active_screen").performScrollToNode(hasContentDescription("Próxima semana"))
        composeRule.onNodeWithContentDescription("Próxima semana").performClick()
        composeRule.onNodeWithText("Semana de 7/12").assertIsDisplayed()
        composeRule.onNodeWithText("Ver mês").performClick()
        composeRule.onNodeWithText("Dezembro 2026").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("8 de Dezembro de 2026").performClick()
        composeRule.onNodeWithText("Etapas de 08/12/2026").assertIsDisplayed()
        composeRule.onNodeWithText("Nenhuma etapa neste dia.").assertIsDisplayed()
        composeRule.onNodeWithText("Fechar").performClick()
        val selected = composeRule.onNodeWithContentDescription("8 de Dezembro de 2026")
        selected.assertIsSelected()
        val bounds = selected.fetchSemanticsNode().boundsInRoot
        val minimumTargetPx = 48f * composeRule.activity.resources.displayMetrics.density
        assertTrue("Calendar day must be at least 48dp wide", bounds.width >= minimumTargetPx)
        assertTrue("Calendar day must be at least 48dp high", bounds.height >= minimumTargetPx)
        composeRule.onNodeWithContentDescription("Mês anterior").performClick()
        composeRule.onNodeWithText("Novembro 2026").assertIsDisplayed()
    }

    @Test fun recordingUpdatesRepositoryAndHistory() {
        val repository = HistoryHaircareRepository()
        val viewModel = launch(repository)
        composeRule.onNodeWithText("Concluir etapa").performClick()
        composeRule.waitUntil(5_000) { repository.recordedId == 3L }
        assertEquals(timestamp, repository.recordedAt)
        composeRule.waitUntil(5_000) {
            (viewModel.uiState.value as? HaircareUiState.ActiveRoutine)?.history?.any { it.id == 3L } == true
        }
        composeRule.onNodeWithTag("haircare_active_screen").performScrollToNode(hasText("Hidratação pendente"))
        composeRule.onNodeWithText("Executada em 30/11/2026 às 07:00").assertIsDisplayed()
    }

    @Test fun pendingStepDetailsOfferRescheduling() {
        launch(HistoryHaircareRepository())
        composeRule.onNodeWithText("Hidratação pendente").performClick()
        composeRule.onNodeWithText("Hidratação · 2026-12-01").assertIsDisplayed()
        composeRule.onNodeWithText("Reagendar").performClick()
        composeRule.onNodeWithText("Salvar").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()
    }

    @Test fun routineDetailsShowItsName() {
        launch(HistoryHaircareRepository())
        composeRule.onNodeWithText("Detalhes").performClick()
        composeRule.onNodeWithText("Fechar").assertIsDisplayed()
        composeRule.onNode(hasText("Cronograma de teste") and hasAnyAncestor(isDialog())).assertIsDisplayed()
    }
}

private class HistoryHaircareRepository : HaircareRepository {
    private val routine = HaircareRoutine(id = 1L, name = "Cronograma de teste", source = HaircareRoutineSource.CUSTOM, createdAt = 1L, updatedAt = 1L)
    private val steps = MutableStateFlow(listOf(
        HaircareOccurrence(id = 3L, routineId = 1L, stepType = HaircareStepType.HIDRATACAO, stepTitle = "Hidratação pendente", scheduledDate = "2026-12-01"),
        HaircareOccurrence(id = 1L, routineId = 1L, stepType = HaircareStepType.NUTRICAO, stepTitle = "Nutrição concluída", scheduledDate = "2026-11-12", executedAt = Instant.parse("2026-11-12T10:00:00Z").toEpochMilli(), status = HaircareOccurrenceStatus.COMPLETED, notes = "Máscara nutritiva"),
        HaircareOccurrence(id = 2L, routineId = 1L, stepType = HaircareStepType.RECONSTRUCAO, stepTitle = "Reconstrução concluída", scheduledDate = "2026-11-13", executedAt = Instant.parse("2026-11-13T10:00:00Z").toEpochMilli(), status = HaircareOccurrenceStatus.COMPLETED),
    ))
    @Volatile var recordedId: Long? = null
    @Volatile var recordedAt: Long? = null
    override fun observeActiveRoutine(): Flow<HaircareRoutine?> = kotlinx.coroutines.flow.flowOf(routine)
    override fun observeOccurrencesForRoutine(routineId: Long): Flow<List<HaircareOccurrence>> = steps
    override fun observeNextPendingOccurrence(routineId: Long): Flow<HaircareOccurrence?> = steps.map { list -> list.firstOrNull { it.status == HaircareOccurrenceStatus.PENDING } }
    override fun observeCompletedOccurrences(): Flow<List<HaircareOccurrence>> = steps.map { list -> list.filter { it.status == HaircareOccurrenceStatus.COMPLETED } }
    override suspend fun createRoutine(routine: HaircareRoutine, occurrences: List<HaircareOccurrence>): Result<Long> = Result.failure(UnsupportedOperationException())
    override suspend fun recordExecution(occurrenceId: Long, timestamp: Long, notes: String?): Result<Unit> {
        steps.value = steps.value.map { if (it.id == occurrenceId) it.copy(status = HaircareOccurrenceStatus.COMPLETED, executedAt = timestamp, notes = notes) else it }
        recordedAt = timestamp
        recordedId = occurrenceId
        return Result.success(Unit)
    }
    override suspend fun rescheduleStep(occurrenceId: Long, newDateCivil: String): Result<Unit> = Result.failure(UnsupportedOperationException())
}
