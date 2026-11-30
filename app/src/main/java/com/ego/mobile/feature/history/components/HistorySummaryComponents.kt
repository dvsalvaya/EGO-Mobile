package com.ego.mobile.feature.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ego.mobile.core.ui.theme.EgoColors

/** A display-ready summary value. Formatting and period comparisons belong to the caller. */
data class HistorySummaryMetric(
    val label: String,
    val value: String,
    val comparison: String? = null,
)

/** A display-ready category ratio. A null percentage means there is no denominator. */
data class HistoryCategoryProgress(
    val label: String,
    val percentage: Float?,
    val valueLabel: String = percentage?.let { "${it.toInt()}%" } ?: "—",
)

/**
 * Renders the four summary cards in a two by two grid. Values, units and comparison strings
 * arrive formatted; [empty] selects the compact global-empty presentation.
 */
@Composable
fun HistorySummaryCards(
    metrics: List<HistorySummaryMetric>,
    empty: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (empty) {
        Column(
            modifier = modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(EgoColors.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Resumo", style = MaterialTheme.typography.labelLarge, color = EgoColors.onSurfaceVariant)
            Text(
                "Sua sequência começa com a primeira atividade",
                style = MaterialTheme.typography.bodyMedium,
                color = EgoColors.onSurface,
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        metrics.take(4).chunked(2).forEach { rowMetrics ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                rowMetrics.forEach { metric ->
                    SummaryMetricCard(metric, Modifier.weight(1f).fillMaxHeight())
                }
                if (rowMetrics.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(metric: HistorySummaryMetric, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EgoColors.surface)
            .border(1.dp, EgoColors.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(metric.label, style = MaterialTheme.typography.labelMedium, color = EgoColors.onSurfaceVariant)
        Text(
            metric.value,
            color = EgoColors.onSurface,
            fontSize = 22.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
        )
        if (metric.comparison != null) {
            Text(metric.comparison, style = MaterialTheme.typography.labelSmall, color = EgoColors.primary)
        }
    }
}

/** Four thin category bars; pass percentages in [0, 100], or null for no base. */
@Composable
fun HistoryCategoryBars(
    categories: List<HistoryCategoryProgress>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(EgoColors.surface).border(1.dp, EgoColors.border, RoundedCornerShape(14.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        categories.take(4).chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
              row.forEach { category ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(category.label, style = MaterialTheme.typography.bodyMedium, color = EgoColors.onSurface)
                    Text(
                        category.valueLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = EgoColors.onSurfaceVariant,
                    )
                }
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxWidth().height(4.dp)
                        .clip(RoundedCornerShape(2.dp)).background(EgoColors.surfaceVariant),
                ) {
                    val fraction = category.percentage?.div(100f)?.coerceIn(0f, 1f) ?: 0f
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxWidth(fraction).height(4.dp)
                            .clip(RoundedCornerShape(2.dp)).background(EgoColors.primary),
                    )
                }
            }
              }
              if (row.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}
