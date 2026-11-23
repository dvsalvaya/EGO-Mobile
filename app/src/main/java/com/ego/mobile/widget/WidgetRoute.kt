package com.ego.mobile.widget

import android.content.Intent
import com.ego.mobile.app.navigation.AppDestination
import java.time.LocalDate

enum class WidgetRoute(val destination: AppDestination) {
    HOME(AppDestination.HOME), HABIT(AppDestination.HABITS), TASK(AppDestination.TASKS),
    NEW_TASK(AppDestination.TASKS), OVERDUE(AppDestination.TASKS), HAIR(AppDestination.HAIRCARE),
    WORKOUT(AppDestination.WORKOUTS), COMPLETE(AppDestination.HABITS)
}

data class WidgetRequest(val route: WidgetRoute, val id: Long, val date: LocalDate?) {
    fun into(intent: Intent): Intent = intent.putExtra("widgetRoute", route.name)
        .putExtra("widgetItem", id).putExtra("widgetDate", date?.toString())

    companion object {
        fun from(intent: Intent): WidgetRequest? {
            val route = WidgetRoute.entries.find { it.name == intent.getStringExtra("widgetRoute") } ?: return null
            val date = intent.getStringExtra("widgetDate")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            return WidgetRequest(route, intent.getLongExtra("widgetItem", 0), date)
        }
    }
}
