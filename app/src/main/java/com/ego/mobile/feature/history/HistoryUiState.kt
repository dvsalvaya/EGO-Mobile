package com.ego.mobile.feature.history

import com.ego.mobile.domain.model.ActivityType
import com.ego.mobile.domain.model.HistoryItem
import com.ego.mobile.domain.usecase.HistoryIndicators
import com.ego.mobile.domain.usecase.HistoryPeriod
import java.time.Instant
import java.time.ZoneId

data class HistoryUiState(
    val items: List<HistoryItem> = emptyList(),
    val selectedFilter: ActivityType? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val indicators: HistoryIndicators? = null,
    val goalPercent: Int = 80,
    val selectedPeriod: HistoryPeriod = HistoryPeriod.WEEK,
    val localZone: ZoneId = ZoneId.systemDefault(),
    val workoutMinutesByEnd: Map<Long, Long> = emptyMap(),
) {
    val visibleItems: List<HistoryItem>
        get() = items.filter { item ->
            val day = item.habitPeriod?.let { period ->
                if (period.weeklyTarget == null) period.start else period.days.lastOrNull()?.date ?: period.start
            } ?: Instant.ofEpochMilli(item.occurredAt).atZone(localZone).toLocalDate()
            (selectedFilter == null || item.type == selectedFilter) &&
                (indicators == null || day in indicators.window.start..indicators.window.end)
        }
}
