package com.ego.mobile.domain.usecase

import com.ego.mobile.domain.model.*
import java.time.*
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import com.ego.mobile.domain.repository.*

/** Identity is scoped by category. An execution matches a plan only on the same civil day. */
data class HistoryFact(val category: ActivityType, val id: String, val date: LocalDate, val durationMillis: Long = 0)
data class HistoryFacts(val planned: List<HistoryFact>, val completed: List<HistoryFact>)
data class HistoryCount(val completed: Int, val total: Int) {
    val percent: Double? get() = if (total == 0) null else 100.0 * completed / total
    fun reaches(goal: Int) = total > 0 && completed.toLong() * 100 >= total.toLong() * goal
}
data class HistoryDay(val date: LocalDate, val categories: Map<ActivityType, HistoryCount>) {
    val count get() = HistoryCount(categories.values.sumOf { it.completed }, categories.values.sumOf { it.total })
}
enum class HistoryPeriod { WEEK, MONTH, YEAR, ALL }
data class HistoryWindow(val start: LocalDate, val end: LocalDate)
data class HistoryPoint(val window: HistoryWindow, val percent: Double?)
data class HistoryStreak(val current: Int, val record: Int)
data class HistoryTotals(val daysAtGoal: Int, val validDays: Int, val completed: Int, val workoutMillis: Long, val categories: Map<ActivityType, HistoryCount>)
data class HistoryIndicators(
    val period: HistoryPeriod, val window: HistoryWindow, val points: List<HistoryPoint>,
    val average: Double?, val averageDelta: Double?, val streak: HistoryStreak,
    val totals: HistoryTotals, val previousTotals: HistoryTotals?, val hasAnyData: Boolean,
) {
    val currentPoint: Double? get() = points.lastOrNull()?.percent
    val daysAtGoalDelta: Int? get() = previousTotals?.let { totals.daysAtGoal - it.daysAtGoal }
    val completedDelta: Int? get() = previousTotals?.let { totals.completed - it.completed }
    val workoutMillisDelta: Long? get() = previousTotals?.let { totals.workoutMillis - it.workoutMillis }
}

fun consolidateHistory(facts: HistoryFacts, today: LocalDate): List<HistoryDay> {
    // Group once, keeping plan identity date-scoped and completion identity category-scoped.
    val plansByDay = facts.planned.asSequence().filter { it.date <= today }
        .groupBy { it.date }.mapValues { (_, rows) -> rows.groupBy { it.category }.mapValues { (_, items) -> items.map { it.id }.toSet() } }
    val doneByDay = facts.completed.asSequence().filter { it.date <= today }
        .distinctBy { it.category to it.id }.groupBy { it.date }
        .mapValues { (_, rows) -> rows.groupBy { it.category }.mapValues { (_, items) -> items.map { it.id }.toSet() } }
    return (plansByDay.keys + doneByDay.keys).sorted().map { date ->
        val plans = plansByDay[date].orEmpty()
        val done = doneByDay[date].orEmpty()
        HistoryDay(date, ActivityType.values().associateWith { category ->
            val p = plans[category].orEmpty()
            val c = done[category].orEmpty()
            HistoryCount(c.size, (p + c).size)
        })
    }
}

fun historyStreak(days: List<HistoryDay>, today: LocalDate, goal: Int): HistoryStreak {
    var current = 0; var record = 0
    days.filter { it.date <= today }.sortedBy { it.date }.forEach { day ->
        val count = day.count
        if (count.reaches(goal)) { current++; record = maxOf(record, current) }
        else if (count.total > 0 && day.date < today) current = 0
    }
    return HistoryStreak(current, record)
}

fun historyWindow(period: HistoryPeriod, today: LocalDate, first: LocalDate?): HistoryWindow = HistoryWindow(
    when (period) {
        HistoryPeriod.WEEK -> today.minusDays(6)
        HistoryPeriod.MONTH -> today.minusDays(27)
        HistoryPeriod.YEAR -> today.withDayOfYear(1)
        HistoryPeriod.ALL -> first?.coerceAtMost(today) ?: today
    }, today,
)
fun previousHistoryWindow(period: HistoryPeriod, window: HistoryWindow): HistoryWindow? = when (period) {
    HistoryPeriod.WEEK, HistoryPeriod.MONTH -> {
        val length = ChronoUnit.DAYS.between(window.start, window.end) + 1
        HistoryWindow(window.start.minusDays(length), window.start.minusDays(1))
    }
    HistoryPeriod.YEAR -> HistoryWindow(window.start.minusYears(1), window.end.minusYears(1))
    HistoryPeriod.ALL -> null
}
private fun average(days: List<HistoryDay>): Double? = days.mapNotNull { it.count.percent }.let { if (it.isEmpty()) null else it.average() }
private fun within(days: List<HistoryDay>, w: HistoryWindow) = days.filter { it.date in w.start..w.end }
private fun points(period: HistoryPeriod, window: HistoryWindow, days: List<HistoryDay>): List<HistoryPoint> {
    val result = mutableListOf<HistoryPoint>(); var start = window.start
    while (start <= window.end) {
        val end = when (period) {
            HistoryPeriod.WEEK -> start
            HistoryPeriod.MONTH -> start.plusDays(6)
            else -> start.withDayOfMonth(start.lengthOfMonth())
        }.coerceAtMost(window.end)
        val w = HistoryWindow(start, end); result += HistoryPoint(w, average(within(days, w))); start = end.plusDays(1)
    }
    return result
}
private fun totals(days: List<HistoryDay>, facts: HistoryFacts, window: HistoryWindow, goal: Int): HistoryTotals {
    val selected = within(days, window)
    val categories = ActivityType.values().associateWith { type ->
        HistoryCount(selected.sumOf { it.categories[type]?.completed ?: 0 }, selected.sumOf { it.categories[type]?.total ?: 0 })
    }
    return HistoryTotals(selected.count { it.count.reaches(goal) }, selected.count { it.count.total > 0 },
        selected.sumOf { it.count.completed }, facts.completed.filter { it.category == ActivityType.WORKOUT && it.date in window.start..window.end }
            .distinctBy { it.category to it.id }.sumOf { it.durationMillis }, categories)
}
fun calculateHistoryIndicators(facts: HistoryFacts, period: HistoryPeriod, today: LocalDate, goal: Int): HistoryIndicators {
    require(goal in 0..100)
    val days = consolidateHistory(facts, today)
    val window = historyWindow(period, today, days.firstOrNull()?.date)
    val previous = previousHistoryWindow(period, window)
    val avg = average(within(days, window)); val priorAvg = previous?.let { average(within(days, it)) }
    return HistoryIndicators(period, window, points(period, window, days), avg,
        if (avg != null && priorAvg != null) avg - priorAvg else null, historyStreak(days, today, goal),
        totals(days, facts, window, goal), previous?.let { totals(days, facts, it, goal) }, days.isNotEmpty())
}

/** The task editor stores even date-only deadlines at midnight in this fixed product zone. */
fun historyFacts(calendars: List<HabitCalendar>, tasks: List<Task>, workouts: List<WorkoutSession>, haircare: List<HaircareOccurrence>, today: LocalDate, zone: ZoneId): HistoryFacts {
    val planned = mutableListOf<HistoryFact>(); val completed = mutableListOf<HistoryFact>()
    fun date(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    calendars.forEach { calendar ->
        val start = calendar.firstDate ?: return@forEach
        if (start <= today) calendar.days(start, today).forEach { day ->
            val id = "${calendar.habit.id}:${day.date}"
            if (day.expected && day.weeklyTarget == null) planned += HistoryFact(ActivityType.HABIT, id, day.date)
            if (day.completed) completed += HistoryFact(ActivityType.HABIT, id, day.date)
        }
    }
    tasks.distinctBy { it.id }.forEach { task ->
        val id = task.id.toString()
        task.dueAt?.let { planned += HistoryFact(ActivityType.TASK, id, Instant.ofEpochMilli(it).atZone(habitZone).toLocalDate()) }
        if (task.status == TaskStatus.COMPLETED) task.completedAt?.let { completed += HistoryFact(ActivityType.TASK, id, date(it)) }
    }
    workouts.filter { it.status == WorkoutSessionStatus.COMPLETED }.forEach { workout ->
        workout.endedAt?.let { completed += HistoryFact(ActivityType.WORKOUT, workout.id.toString(), date(it), workout.durationMillis()) }
    }
    haircare.distinctBy { it.id }.forEach { occurrence ->
        val id = occurrence.id.toString()
        val scheduled = LocalDate.parse(occurrence.scheduledDate)
        val replacement = occurrence.supersededAt
        val replacementDate = replacement?.let(::date)
        // An execution before a same-day replacement proves that day's plan was in force.
        val planWasEffective = replacementDate == null || scheduled < replacementDate ||
            (scheduled == replacementDate && occurrence.status == HaircareOccurrenceStatus.COMPLETED &&
                occurrence.executedAt != null && occurrence.executedAt < replacement!!)
        if (planWasEffective) planned += HistoryFact(ActivityType.HAIRCARE, id, scheduled)
        if (occurrence.status == HaircareOccurrenceStatus.COMPLETED) occurrence.executedAt?.let { completed += HistoryFact(ActivityType.HAIRCARE, id, date(it)) }
    }
    return HistoryFacts(planned, completed)
}

/** Supply period, goal and local context flows; changes to any repository recompute the result. */
class GetHistoryIndicatorsUseCase(private val habits: HabitRepository, private val tasks: TaskRepository,
    private val workouts: WorkoutRepository, private val haircare: HaircareRepository) {
    operator fun invoke(period: Flow<HistoryPeriod>, goal: Flow<Int>, context: Flow<HistoryLocalContext>): Flow<HistoryIndicators> {
        val taskFlow = combine(tasks.getOpenTasks(), tasks.getCompletedTasks()) { open, done -> open + done }
        val inputs = combine(habits.observeHabitCalendars(), taskFlow, workouts.getCompletedSessions(), haircare.observeAllOccurrences()) { h, t, w, c -> HistorySources(h, t, w, c) }
        return combine(inputs, period, goal, context) { source, selected, target, local ->
            calculateHistoryIndicators(historyFacts(source.habits, source.tasks, source.workouts, source.haircare, local.today, local.zone), selected, local.today, target)
        }
    }
}
private data class HistorySources(val habits: List<HabitCalendar>, val tasks: List<Task>, val workouts: List<WorkoutSession>, val haircare: List<HaircareOccurrence>)
data class HistoryLocalContext(val today: LocalDate, val zone: ZoneId)
/** Polling also catches timezone changes while resumed; callers may inject a lifecycle-driven flow. */
fun historyLocalContexts(clock: Clock = Clock.systemUTC(), zone: () -> ZoneId = { ZoneId.systemDefault() }): Flow<HistoryLocalContext> = flow {
    while (true) {
        val z = zone(); val now = clock.instant(); val today = now.atZone(z).toLocalDate()
        emit(HistoryLocalContext(today, z))
        val untilMidnight = Duration.between(now, today.plusDays(1).atStartOfDay(z).toInstant()).toMillis()
        delay(untilMidnight.coerceIn(1L, 60_000L))
    }
}.distinctUntilChanged()
