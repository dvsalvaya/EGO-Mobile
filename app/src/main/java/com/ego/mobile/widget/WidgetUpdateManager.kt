package com.ego.mobile.widget

import android.content.Context
import androidx.room.InvalidationTracker
import com.ego.mobile.data.local.EgoDatabaseProvider
import com.ego.mobile.widget.checklist.ChecklistWidgetProvider
import com.ego.mobile.widget.hoje.HojeWidgetProvider

object WidgetUpdateManager {

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            initialized = true
            val db = EgoDatabaseProvider.getDatabase(context)
            val tables = arrayOf(
                "habits",
                "habit_plans",
                "habit_occurrences",
                "tasks",
                "haircare_routines",
                "haircare_occurrences",
                "workout_sessions",
            )
            db.invalidationTracker.addObserver(object : InvalidationTracker.Observer(tables) {
                override fun onInvalidated(tables: Set<String>) {
                    updateAll(context.applicationContext)
                }
            })
        }
    }

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        HojeWidgetProvider.updateAllHojeWidgets(appContext)
        ChecklistWidgetProvider.updateAllChecklistWidgets(appContext)
    }
}
