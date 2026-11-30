package com.ego.mobile.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ego.mobile.feature.habits.HabitsScreen
import com.ego.mobile.feature.history.HistoryScreen
import com.ego.mobile.feature.home.HomeScreen
import com.ego.mobile.feature.routines.haircare.HaircareScreen
import com.ego.mobile.feature.routines.workouts.WorkoutScreen
import com.ego.mobile.feature.tasks.TasksScreen
import com.ego.mobile.widget.WidgetRequest

@Composable
fun AppNavigation(
    request: WidgetRequest? = null,
    consumed: () -> Unit = {},
    navigationState: NavigationState = rememberSaveable(saver = NavigationState.Saver) { NavigationState() },
) {
    LaunchedEffect(request) {
        request?.let {
            navigationState.navigateTo(it.route.destination)
            if (it.route.destination == AppDestination.HOME || it.route.destination == AppDestination.WORKOUTS) consumed()
        }
    }

    val destination = navigationState.currentDestination
    val isHistoryOpen = navigationState.isHistoryOpen
    val saveableStateHolder = rememberSaveableStateHolder()

    BackHandler(enabled = isHistoryOpen || destination != AppDestination.HOME) {
        navigationState.handleBack()
    }

    val screenContent: @Composable () -> Unit = when {
        isHistoryOpen -> {
            {
                HistoryScreen(
                    onBack = navigationState::closeHistory,
                    onOpenHabits = { navigationState.navigateTo(AppDestination.HABITS) },
                )
            }
        }
        else -> when (destination) {
            AppDestination.HOME -> {
                {
                    HomeScreen(
                        onContinueRoutine = { type ->
                            navigationState.navigateToRoutine(type)
                        },
                        onOpenHistory = {
                            navigationState.openHistory()
                        },
                        onOpenHabits = { navigationState.navigateTo(AppDestination.HABITS) },
                        onOpenTasks = { navigationState.navigateTo(AppDestination.TASKS) },
                    )
                }
            }
            AppDestination.HABITS -> { { HabitsScreen(request = request?.takeIf { it.route.destination == destination }, consumed = consumed) } }
            AppDestination.TASKS -> { { TasksScreen(request = request?.takeIf { it.route.destination == destination }, consumed = consumed) } }
            AppDestination.WORKOUTS -> { { WorkoutScreen() } }
            AppDestination.HAIRCARE -> { { HaircareScreen(request = request?.takeIf { it.route.destination == destination }, consumed = consumed) } }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column(
                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                    AppDestination.entries.forEach { appDestination ->
                        val selected = !isHistoryOpen && destination == appDestination
                        val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Column(
                            modifier = Modifier.weight(1f).heightIn(min = 71.dp)
                                .selectable(selected = selected, role = Role.Tab) { navigationState.navigateTo(appDestination) }
                                .semantics { contentDescription = appDestination.title }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            Icon(painterResource(appDestination.iconRes), contentDescription = null, tint = tint)
                            Text(appDestination.title, style = MaterialTheme.typography.labelSmall, color = tint)
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        val accent = MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .drawWithCache {
                    val glow = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0f)),
                        center = Offset(120.dp.toPx(), 50.dp.toPx()),
                        radius = 180.dp.toPx(),
                    )
                    onDrawBehind { drawRect(glow) }
                },
        ) {
            saveableStateHolder.SaveableStateProvider(if (isHistoryOpen) "history" else destination.name) {
                screenContent()
            }
        }
    }
}
