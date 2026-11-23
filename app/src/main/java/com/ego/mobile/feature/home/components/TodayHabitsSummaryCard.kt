package com.ego.mobile.feature.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.ego.mobile.domain.model.HabitOccurrenceStatus
import com.ego.mobile.domain.model.HomeSummary

@Composable
internal fun TodayHabitRow(
    habit: HomeSummary.TodayHabit,
    onComplete: (Long) -> Unit,
    onDetails: () -> Unit,
) {
    val canComplete = habit.canComplete && habit.status == HabitOccurrenceStatus.PENDING
    TodayActivityRow(
        title = habit.title,
        label = when {
            habit.status == HabitOccurrenceStatus.SKIPPED -> "Ignorado"
            habit.weeklyTarget != null -> "Hábito · ${habit.completedThisWeek}/${habit.weeklyTarget}"
            else -> "Hábito"
        },
        onOpen = onDetails,
        onToggle = if (canComplete) ({ onComplete(habit.habitId) }) else null,
        toggleModifier = Modifier.testTag("home_habit_complete_${habit.habitId}"),
    )
}

@Composable
internal fun TodayActivityRow(
    title: String,
    label: String,
    onOpen: () -> Unit,
    onToggle: (() -> Unit)? = null,
    completed: Boolean = false,
    overdue: Boolean = false,
    toggleModifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val control = if (onToggle == null) Modifier else toggleModifier.clickable(onClick = onToggle).semantics {
                contentDescription = if (completed) "Desmarcar $title" else "Marcar como feito: $title"
            }
            Box(Modifier.size(48.dp).then(control), contentAlignment = Alignment.Center) {
                val color = if (completed) colors.primary else colors.onSurfaceVariant
                Box(Modifier.size(22.dp).border(2.dp, color, CircleShape)
                    .background(if (completed) color else Color.Transparent, CircleShape))
            }
            Text(
                title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                color = if (completed) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (completed) TextDecoration.LineThrough else null,
            )
            Text(
                label,
                modifier = Modifier.widthIn(max = 104.dp),
                style = MaterialTheme.typography.labelSmall,
                color = if (overdue) colors.error else colors.onSurfaceVariant,
            )
        }
    }
}
