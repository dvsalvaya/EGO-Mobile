package com.ego.mobile.feature.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.ActivityType

private val filters = listOf(
    null to "Tudo",
    ActivityType.HABIT to "Hábitos",
    ActivityType.TASK to "Tarefas",
    ActivityType.WORKOUT to "Treinos",
    ActivityType.HAIRCARE to "Cabelo",
)

@Composable
fun HistoryFilterChips(
    selectedFilter: ActivityType?,
    onFilterSelected: (ActivityType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        filters.forEach { (type, label) ->
            val selected = selectedFilter == type
            Surface(
                selected = selected,
                onClick = { onFilterSelected(type) },
                shape = CircleShape,
                color = if (selected) colors.primary else Color.Transparent,
                contentColor = if (selected) colors.onPrimary else colors.onSurface,
                border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
            ) {
                Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
