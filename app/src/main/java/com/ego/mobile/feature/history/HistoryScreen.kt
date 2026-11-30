package com.ego.mobile.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ego.mobile.R
import com.ego.mobile.core.ui.theme.EgoColors
import com.ego.mobile.core.ui.theme.EgoTheme
import com.ego.mobile.domain.model.ActivityType
import com.ego.mobile.domain.model.HabitPeriod
import com.ego.mobile.domain.model.HabitDay
import com.ego.mobile.domain.model.HabitOccurrence
import com.ego.mobile.domain.model.HabitOccurrenceStatus
import com.ego.mobile.domain.model.HistoryItem
import com.ego.mobile.domain.model.habitZone
import com.ego.mobile.domain.usecase.*
import com.ego.mobile.feature.common.EmptyState
import com.ego.mobile.feature.history.components.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = rememberHistoryViewModel(),
    onBack: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshLocalDate()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    HistoryContent(uiState, onBack, onOpenHabits, viewModel::setPeriod, viewModel::setGoal,
        viewModel::setFilter, viewModel::correctOccurrence)
}

@Composable
internal fun HistoryContent(
    state: HistoryUiState,
    onBack: () -> Unit,
    onOpenHabits: () -> Unit,
    onPeriod: (HistoryPeriod) -> Unit,
    onGoal: (Int) -> Unit,
    onFilter: (ActivityType?) -> Unit,
    onCorrect: (Long, LocalDate, Boolean) -> Unit,
) {
    var selectedRecord by rememberSaveable { mutableStateOf<String?>(null) }
    val indicators = state.indicators
    val period = state.selectedPeriod
    val groups = state.visibleItems.groupBy { item ->
        item.habitPeriod?.let { if (it.weeklyTarget == null) it.start else it.days.lastOrNull()?.date ?: it.start }
            ?: java.time.Instant.ofEpochMilli(item.occurredAt).atZone(state.localZone).toLocalDate()
    }.toSortedMap(reverseOrder())
    val globalEmpty = indicators?.hasAnyData == false
    val today = indicators?.window?.end ?: LocalDate.now()
    Scaffold(containerColor = EgoColors.background) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("history-list"), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Row(Modifier.padding(start = 16.dp, end = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Box(Modifier.size(44.dp).background(EgoColors.surfaceContainer, CircleShape).border(1.dp, EgoColors.border, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_chevron_left), "Voltar", Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text("Seu registro", style = MaterialTheme.typography.bodySmall, color = EgoColors.onSurfaceVariant)
                        Text("Histórico", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold))
                    }
                }
                PeriodSelector(period, onPeriod, Modifier.padding(16.dp))
            }
            if (state.isLoading && indicators == null) {
                item { Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            } else if (indicators == null) {
                item { Text(state.errorMessage ?: "Não foi possível carregar o histórico.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
            } else {
                item {
                    HistoryEvolutionChart(period.title, (if (globalEmpty) emptyList() else indicators.points).mapIndexed { index, point ->
                        HistoryChartPoint(pointLabel(period, point, index == indicators.points.lastIndex), point.percent?.toFloat(), index == indicators.points.lastIndex)
                    }, indicators.average?.toFloat(), state.goalPercent, if (globalEmpty) "Sem dados ainda" else comparison(indicators), onGoal)
                }
                item {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle("02 · RESUMO")
                        HistorySummaryCards(summary(indicators).let { if (globalEmpty) it.take(2) else it })
                        if (globalEmpty) {
                            Text("Sua sequência começa com a primeira atividade", modifier = Modifier.fillMaxWidth().padding(top = 18.dp), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                            Text("Conclua um hábito, uma tarefa ou um treino e a sua evolução aparece aqui.", modifier = Modifier.fillMaxWidth(), color = EgoColors.onSurfaceVariant, textAlign = TextAlign.Center)
                            Button(onClick = onOpenHabits, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Ir para hábitos") }
                        }
                    }
                }
                if (!globalEmpty) {
                    item {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionTitle("03 · CATEGORIAS")
                            HistoryCategoryBars(categories(indicators))
                        }
                    }
                    item {
                        Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionTitle("04 · REGISTRO", Modifier.padding(horizontal = 16.dp))
                            HistoryFilterChips(state.selectedFilter, onFilter, Modifier.padding(horizontal = 16.dp).testTag("history-filters"))
                            state.errorMessage?.let { Text(it, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error) }
                            if (groups.isEmpty()) {
                                val filtered = state.selectedFilter != null
                                EmptyState(
                                    title = if (filtered) "Nenhuma atividade encontrada" else "Nenhuma atividade neste período",
                                    message = if (filtered) null else "Não há registros para o período selecionado.",
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    actionLabel = if (filtered) "Limpar filtro" else null,
                                    onActionClick = { onFilter(null) },
                                )
                            }
                        }
                    }
                    groups.forEach { (date, entries) ->
                        item(key = "day-$date") { Text(sectionLabel(date, today), Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp), style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = 1.sp), color = EgoColors.onSurfaceVariant) }
                        items(entries) { item ->
                            Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                HistoryTimelineItem(item, state.workoutMinutesByEnd[item.occurredAt], state.localZone) { selectedRecord = it.recordKey }
                            }
                        }
                    }
                }
            }
        }
    }
    val selected = selectedRecord?.let { key -> state.items.find { it.habitPeriod?.recordKey == key } }
    selected?.habitPeriod?.let { periodValue ->
        HabitRecordDialog(selected.title, periodValue, onCorrect) { selectedRecord = null }
    }
}

private val HistoryPeriod.title get() = when (this) { HistoryPeriod.WEEK -> "Semana"; HistoryPeriod.MONTH -> "Mês"; HistoryPeriod.YEAR -> "Ano"; HistoryPeriod.ALL -> "Tudo" }
@Composable
private fun PeriodSelector(selected: HistoryPeriod, onSelect: (HistoryPeriod) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().background(EgoColors.surface, RoundedCornerShape(14.dp)).border(1.dp, EgoColors.border, RoundedCornerShape(14.dp)).padding(4.dp).selectableGroup()) {
        HistoryPeriod.entries.forEach { period ->
            Box(Modifier.weight(1f).heightIn(min = 44.dp).background(if (period == selected) EgoColors.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(10.dp))
                .selectable(selected = period == selected, role = Role.Tab, onClick = { onSelect(period) }), contentAlignment = Alignment.Center) {
                Text(period.title, color = if (period == selected) EgoColors.onSurface else EgoColors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
@Composable private fun SectionTitle(text: String, modifier: Modifier = Modifier) { Text(text, modifier, color = EgoColors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace)) }
private fun pointLabel(period: HistoryPeriod, point: HistoryPoint, current: Boolean): String = when (period) {
    HistoryPeriod.WEEK -> if (current) "hoje" else point.window.start.format(DateTimeFormatter.ofPattern("EEE", locale)).replace(".", "")
    HistoryPeriod.MONTH -> point.window.start.format(DateTimeFormatter.ofPattern("d MMM", locale)).replace(".", "")
    HistoryPeriod.YEAR, HistoryPeriod.ALL -> point.window.start.format(DateTimeFormatter.ofPattern(if (period == HistoryPeriod.ALL && point.window.start.year != LocalDate.now().year) "MMM/yy" else "MMM", locale)).replace(".", "")
}
private fun comparison(value: HistoryIndicators): String? = if (value.period == HistoryPeriod.ALL) null else value.averageDelta?.let { "${signed(it.roundToInt())} pts vs. anterior" } ?: "— vs. anterior"
private fun signed(value: Int) = if (value > 0) "+$value" else value.toString()
private fun duration(ms: Long): String { val minutes = ms.coerceAtLeast(0) / 60_000; return if (minutes >= 60) "${minutes / 60}h${(minutes % 60).toString().padStart(2, '0')}" else "${minutes}min" }
private fun summary(i: HistoryIndicators): List<HistorySummaryMetric> = listOf(
    HistorySummaryMetric("Sequência", "${i.streak.current} dias", "recorde ${i.streak.record}"),
    HistorySummaryMetric("Dias na meta", "${i.totals.daysAtGoal} de ${i.totals.validDays}", if (i.period == HistoryPeriod.ALL) null else i.daysAtGoalDelta?.let { "${signed(it)} vs. anterior" }),
    HistorySummaryMetric("Concluídas", i.totals.completed.toString(), if (i.period == HistoryPeriod.ALL) null else i.completedDelta?.let { "${signed(it)} vs. anterior" }),
    HistorySummaryMetric("Treino", duration(i.totals.workoutMillis), if (i.period == HistoryPeriod.ALL) null else i.workoutMillisDelta?.let { "${if (it > 0) "+" else if (it < 0) "−" else ""}${duration(abs(it))} vs. anterior" }),
)
private fun categories(i: HistoryIndicators) = listOf(ActivityType.HABIT to "Hábitos", ActivityType.TASK to "Tarefas", ActivityType.WORKOUT to "Treinos", ActivityType.HAIRCARE to "Cabelo").map { (type, label) ->
    val p = i.totals.categories[type]?.percent
    HistoryCategoryProgress(label, p?.toFloat(), p?.let { "${it.roundToInt()}%" } ?: "—")
}
private val HabitPeriod.recordKey get() = "$habitId/$start/$weeklyTarget"
private val locale = Locale.forLanguageTag("pt-BR")
private val monthDay = DateTimeFormatter.ofPattern("d MMM", locale)
private val fullDate = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
private fun sectionLabel(date: LocalDate, today: LocalDate): String {
    val prefix = when (date) { today -> "Hoje, "; today.minusDays(1) -> "Ontem, "; else -> "" }
    return (prefix + date.format(if (date.year == today.year) monthDay else fullDate).replace(".", "")).uppercase(locale)
}

internal fun historyPreviewState(period: HistoryPeriod, empty: Boolean = false): HistoryUiState {
    val today = LocalDate.of(2026, 11, 28)
    fun time(date: LocalDate, hour: Int, minute: Int = 0) = date.atTime(hour, minute).atZone(habitZone).toInstant().toEpochMilli()
    val workoutTime = time(today, 18, 40)
    val habitTime = time(today, 7, 15)
    val occurrence = HabitOccurrence(habitId = 1, date = today, status = HabitOccurrenceStatus.COMPLETED,
        completedAt = habitTime, createdAt = habitTime, updatedAt = habitTime)
    val habitPeriod = HabitPeriod(1, today, null, listOf(HabitDay(today, true, occurrence, null)), today)
    val items = if (empty) emptyList() else listOf(
        HistoryItem(workoutTime, ActivityType.WORKOUT, "Treino A · Peito e tríceps", "52 min", "COMPLETED"),
        HistoryItem(habitTime, ActivityType.HABIT, "Ler 20 minutos", null, "COMPLETED", habitPeriod),
        HistoryItem(time(today.minusDays(1), 16, 30), ActivityType.TASK, "Revisar proposta", "Entrega do projeto", "COMPLETED"),
        HistoryItem(time(today.minusDays(2), 9), ActivityType.HAIRCARE, "Hidratação", "Cuidado capilar", "COMPLETED"),
    )
    val planned = (0..30).map { HistoryFact(ActivityType.HABIT, "h$it", today.minusDays(it.toLong())) }
    val completed = (0..30).filter { it == 0 || it % 4 != 0 }.map { HistoryFact(ActivityType.HABIT, "h$it", today.minusDays(it.toLong())) } +
        listOf(HistoryFact(ActivityType.WORKOUT, "w1", today, 52 * 60_000L), HistoryFact(ActivityType.TASK, "t1", today.minusDays(1)), HistoryFact(ActivityType.HAIRCARE, "c1", today.minusDays(2)))
    val facts = if (empty) HistoryFacts(emptyList(), emptyList()) else HistoryFacts(planned, completed)
    return HistoryUiState(items = items, isLoading = false, indicators = calculateHistoryIndicators(facts, period, today, 80),
        selectedPeriod = period, localZone = habitZone, workoutMinutesByEnd = mapOf(workoutTime to 52L))
}
@Composable private fun PreviewHistory(period: HistoryPeriod, empty: Boolean = false) {
    EgoTheme { HistoryContent(historyPreviewState(period, empty), {}, {}, {}, {}, {}, { _, _, _ -> }) }
}
@Preview(widthDp = 390, heightDp = 1240) @Composable private fun WeekPreview() = PreviewHistory(HistoryPeriod.WEEK)
@Preview(widthDp = 390, heightDp = 1240) @Composable private fun MonthPreview() = PreviewHistory(HistoryPeriod.MONTH)
@Preview(widthDp = 390, heightDp = 1240) @Composable private fun YearPreview() = PreviewHistory(HistoryPeriod.YEAR)
@Preview(widthDp = 390, heightDp = 1240) @Composable private fun AllPreview() = PreviewHistory(HistoryPeriod.ALL)
@Preview(widthDp = 390, heightDp = 844) @Composable private fun EmptyPreview() = PreviewHistory(HistoryPeriod.WEEK, true)
