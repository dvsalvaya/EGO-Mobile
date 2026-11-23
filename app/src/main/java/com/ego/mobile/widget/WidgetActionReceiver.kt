package com.ego.mobile.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.ego.mobile.MainActivity
import com.ego.mobile.data.local.EgoDatabaseProvider
import com.ego.mobile.data.repository.WidgetRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val actionType = intent.getStringExtra(EXTRA_ACTION_TYPE) ?: return

        when (actionType) {
            ACTION_COMPLETE_HABIT -> {
                val habitId = intent.getLongExtra("widgetItem", 0L)
                val dateStr = intent.getStringExtra("widgetDate") ?: return
                val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = WidgetRepository(EgoDatabaseProvider.getDatabase(context))
                        val result = repo.complete(habitId, date)
                        if (result.isFailure) {
                            Handler(Looper.getMainLooper()).post {
                                Toast.makeText(
                                    context,
                                    "Não foi possível concluir o hábito.",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    } catch (e: Exception) {
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(
                                context,
                                "Falha ao registrar conclusão: ${e.message}",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    } finally {
                        WidgetUpdateManager.updateAll(context)
                        pendingResult.finish()
                    }
                }
            }

            ACTION_OPEN_ROUTE -> {
                val routeName = intent.getStringExtra("widgetRoute") ?: WidgetRoute.HOME.name
                val itemId = intent.getLongExtra("widgetItem", 0L)
                val dateStr = intent.getStringExtra("widgetDate")

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("widgetRoute", routeName)
                    putExtra("widgetItem", itemId)
                    if (dateStr != null) putExtra("widgetDate", dateStr)
                }
                context.startActivity(launchIntent)
            }
        }
    }

    companion object {
        const val ACTION_CLICK = "com.ego.mobile.ACTION_WIDGET_CLICK"
        const val EXTRA_ACTION_TYPE = "action_type"
        const val ACTION_COMPLETE_HABIT = "COMPLETE_HABIT"
        const val ACTION_OPEN_ROUTE = "OPEN_ROUTE"

        fun createOpenRouteIntent(
            context: Context,
            route: WidgetRoute,
            itemId: Long = 0L,
            date: LocalDate? = null,
        ): Intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = ACTION_CLICK
            putExtra(EXTRA_ACTION_TYPE, ACTION_OPEN_ROUTE)
            putExtra("widgetRoute", route.name)
            putExtra("widgetItem", itemId)
            if (date != null) putExtra("widgetDate", date.toString())
        }

        fun createCompleteHabitIntent(
            context: Context,
            habitId: Long,
            date: LocalDate,
        ): Intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = ACTION_CLICK
            putExtra(EXTRA_ACTION_TYPE, ACTION_COMPLETE_HABIT)
            putExtra("widgetItem", habitId)
            putExtra("widgetDate", date.toString())
        }
    }
}
