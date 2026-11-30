package com.ego.mobile.feature.history

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.ego.mobile.core.ui.theme.EgoTheme
import com.ego.mobile.domain.model.ActivityType
import com.ego.mobile.domain.usecase.*
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HistoryDashboardTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val today = LocalDate.of(2026, 11, 28)

    @Test fun periodAndGoalUpdateIndicatorsWhileFilterLeavesThemIntact() {
        var selected by mutableStateOf(HistoryPeriod.WEEK)
        var goal by mutableIntStateOf(80)
        var filter by mutableStateOf<ActivityType?>(null)
        val facts = HistoryFacts(
            listOf(HistoryFact(ActivityType.HABIT, "1", today)),
            listOf(HistoryFact(ActivityType.HABIT, "1", today)),
        )
        rule.setContent {
            val indicators = calculateHistoryIndicators(facts, selected, today, goal)
            EgoTheme {
                HistoryContent(HistoryUiState(isLoading = false, indicators = indicators, selectedPeriod = selected, goalPercent = goal, selectedFilter = filter),
                    {}, {}, { selected = it }, { goal = it }, { filter = it }, { _, _, _ -> })
            }
        }
        rule.onNodeWithText("Mês").performClick()
        rule.runOnIdle { assertEquals(HistoryPeriod.MONTH, selected) }
        rule.onNodeWithContentDescription("Editar meta, 80 por cento").performClick()
        rule.onNodeWithText("Meta diária (%)").performTextClearance()
        rule.onNodeWithText("Meta diária (%)").performTextInput("70")
        rule.onNodeWithText("Salvar").performClick()
        rule.runOnIdle { assertEquals(70, goal) }
        rule.onNodeWithTag("history-list").performScrollToNode(hasText("04 · REGISTRO"))
        rule.onNode(hasText("Tarefas") and hasAnyAncestor(hasTestTag("history-filters"))).performClick()
        rule.runOnIdle { assertEquals(ActivityType.TASK, filter) }
        rule.onNodeWithTag("history-list").performScrollToNode(hasText("Limpar filtro"))
        rule.onNodeWithText("Limpar filtro").performClick()
        rule.runOnIdle { assertEquals(null, filter) }
        rule.onNodeWithTag("history-list").performScrollToNode(hasText("Mês"))
        rule.onNodeWithContentDescription("Editar meta, 70 por cento").assertExists()
    }

    @Test fun globalEmptyOffersHabitsNavigation() {
        var navigated = false
        val indicators = calculateHistoryIndicators(HistoryFacts(emptyList(), emptyList()), HistoryPeriod.WEEK, today, 80)
        rule.setContent { EgoTheme { HistoryContent(HistoryUiState(isLoading = false, indicators = indicators), {}, { navigated = true }, {}, {}, {}, { _, _, _ -> }) } }
        rule.onNodeWithTag("history-list").performScrollToNode(hasText("Ir para hábitos"))
        rule.onNodeWithText("Sua sequência começa com a primeira atividade").assertIsDisplayed()
        rule.onNodeWithText("Ir para hábitos").performClick()
        rule.runOnIdle { assertTrue(navigated) }
    }

    @Test fun recordsAreGroupedOrderedAndFilteredInEveryPeriod() {
        var selected by mutableStateOf(HistoryPeriod.WEEK)
        var filter by mutableStateOf<ActivityType?>(null)
        rule.setContent {
            EgoTheme {
                HistoryContent(historyPreviewState(selected).copy(selectedFilter = filter), {}, {}, { selected = it }, {}, { filter = it }, { _, _, _ -> })
            }
        }
        HistoryPeriod.entries.forEach { period ->
            rule.runOnIdle { selected = period; filter = null }
            rule.onNodeWithTag("history-list").performScrollToNode(hasText("Treino A · Peito e tríceps"))
            rule.onNodeWithText("HOJE, 28 NOV").assertIsDisplayed()
            val workoutY = rule.onNodeWithText("Treino A · Peito e tríceps").fetchSemanticsNode().boundsInRoot.top
            rule.onNodeWithTag("history-list").performScrollToNode(hasText("Ler 20 minutos"))
            val habitY = rule.onNodeWithText("Ler 20 minutos").fetchSemanticsNode().boundsInRoot.top
            assertTrue(workoutY < habitY)
            rule.onNodeWithText("52 min").assertIsDisplayed()
            rule.onNodeWithText("18:40").assertIsDisplayed()
            rule.onNodeWithTag("history-list").performScrollToNode(hasText("Revisar proposta"))
            rule.onNodeWithText("ONTEM, 27 NOV").assertIsDisplayed()
            rule.onNodeWithTag("history-list").performScrollToNode(hasText("Hidratação"))
            rule.onNodeWithText("26 NOV").assertIsDisplayed()
            rule.onNodeWithTag("history-list").performScrollToNode(hasText("04 · REGISTRO"))
            rule.onNode(hasText("Hábitos") and hasAnyAncestor(hasTestTag("history-filters"))).performClick()
            rule.onNodeWithTag("history-list").performScrollToNode(hasText("Ler 20 minutos"))
            rule.onNodeWithText("Ler 20 minutos").assertIsDisplayed()
            rule.onNodeWithText("Revisar proposta").assertDoesNotExist()
        }
    }

    @Test fun recordTimeUsesTheSameLocalZoneAsGrouping() {
        val state = historyPreviewState(HistoryPeriod.WEEK).copy(localZone = ZoneId.of("UTC"))
        rule.setContent { EgoTheme { HistoryContent(state, {}, {}, {}, {}, {}, { _, _, _ -> }) } }
        rule.onNodeWithTag("history-list").performScrollToNode(hasText("Treino A · Peito e tríceps"))
        rule.onNodeWithText("21:40").assertIsDisplayed()
    }

}

