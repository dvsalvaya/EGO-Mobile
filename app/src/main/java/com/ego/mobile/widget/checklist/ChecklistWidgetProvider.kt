package com.ego.mobile.widget.checklist

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.ego.mobile.R
import com.ego.mobile.data.local.EgoDatabaseProvider
import com.ego.mobile.data.repository.WidgetRepository
import com.ego.mobile.domain.usecase.WidgetDay
import com.ego.mobile.widget.WidgetActionReceiver
import com.ego.mobile.widget.WidgetRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ChecklistWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateAllChecklistWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAllChecklistWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager? = null,
            targetIds: IntArray? = null,
        ) {
            val manager = appWidgetManager ?: AppWidgetManager.getInstance(context) ?: return
            val ids = targetIds ?: manager.getAppWidgetIds(
                ComponentName(context, ChecklistWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                val summary = runCatching {
                    WidgetRepository(EgoDatabaseProvider.getDatabase(context)).readDay()
                }.getOrNull()

                for (id in ids) {
                    renderWidget(context, manager, id, summary)
                }
                manager.notifyAppWidgetViewDataChanged(ids, R.id.checklist_list)
            }
        }

        private fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            summary: WidgetDay?,
        ) {
            manager.updateAppWidget(appWidgetId, createRemoteViews(context, appWidgetId, summary))
        }

        internal fun createRemoteViews(
            context: Context,
            appWidgetId: Int,
            summary: WidgetDay?,
        ): RemoteViews {
            val pendingFlag = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val mutableFlag = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)

            val views = RemoteViews(context.packageName, R.layout.widget_checklist)
            val date = summary?.date
            val done = summary?.done ?: 0
            val total = summary?.total ?: 0
            val isEmpty = summary?.isEmpty ?: true

            // Fração no cabeçalho
            val fractionText = if (total == 0) "—" else "$done/$total"
            views.setTextViewText(R.id.checklist_fraction, fractionText)
            val fractionDesc = when {
                summary == null -> "Resumo indisponível. Abra o EGO para atualizar."
                isEmpty -> "Nada previsto para hoje"
                else -> "$done de $total concluídas hoje"
            }
            views.setContentDescription(R.id.checklist_fraction, fractionDesc)

            // Botão "+ Tarefa"
            val newTaskIntent = WidgetActionReceiver.createOpenRouteIntent(
                context,
                WidgetRoute.NEW_TASK,
                0L,
                date,
            )
            val newTaskPending = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 2,
                newTaskIntent,
                pendingFlag,
            )
            views.setOnClickPendingIntent(R.id.checklist_add_task, newTaskPending)

            // Banner de Treino em andamento (se houver sessão ativa ou pausada)
            val workout = summary?.workout
            if (workout != null) {
                views.setViewVisibility(R.id.checklist_workout_banner, View.VISIBLE)
                views.setTextViewText(R.id.checklist_workout_text, "Continuar: ${workout.title}")
                val workoutIntent = WidgetActionReceiver.createOpenRouteIntent(
                    context,
                    WidgetRoute.WORKOUT,
                    workout.id,
                    date,
                )
                val workoutPending = PendingIntent.getBroadcast(
                    context,
                    appWidgetId * 10 + 3,
                    workoutIntent,
                    pendingFlag,
                )
                views.setOnClickPendingIntent(R.id.checklist_workout_banner, workoutPending)
            } else {
                views.setViewVisibility(R.id.checklist_workout_banner, View.GONE)
            }

            // Banner de Tarefas atrasadas (se houver tarefas vencidas anteriores a hoje)
            val overdue = summary?.overdue ?: 0
            if (overdue > 0) {
                views.setViewVisibility(R.id.checklist_overdue_banner, View.VISIBLE)
                val overdueLabel = if (overdue == 1) "1 tarefa atrasada" else "$overdue tarefas atrasadas"
                views.setTextViewText(R.id.checklist_overdue_text, overdueLabel)
                val overdueIntent = WidgetActionReceiver.createOpenRouteIntent(
                    context,
                    WidgetRoute.OVERDUE,
                    0L,
                    date,
                )
                val overduePending = PendingIntent.getBroadcast(
                    context,
                    appWidgetId * 10 + 4,
                    overdueIntent,
                    pendingFlag,
                )
                views.setOnClickPendingIntent(R.id.checklist_overdue_banner, overduePending)
            } else {
                views.setViewVisibility(R.id.checklist_overdue_banner, View.GONE)
            }

            // Alternância entre estado vazio e lista
            if (isEmpty) {
                views.setViewVisibility(R.id.checklist_empty, View.VISIBLE)
                views.setViewVisibility(R.id.checklist_list, View.GONE)
                if (summary == null) {
                    views.setTextViewText(
                        R.id.checklist_empty,
                        "Não foi possível carregar. Toque para abrir o EGO.",
                    )
                    views.setContentDescription(
                        R.id.checklist_empty,
                        "Não foi possível carregar. Toque para abrir o EGO.",
                    )
                } else {
                    views.setTextViewText(R.id.checklist_empty, "Nada previsto para hoje")
                    views.setContentDescription(R.id.checklist_empty, "Nada previsto para hoje")
                }
                val openHomeIntent = WidgetActionReceiver.createOpenRouteIntent(
                    context,
                    WidgetRoute.HOME,
                )
                val openHomePending = PendingIntent.getBroadcast(
                    context,
                    appWidgetId * 10 + 6,
                    openHomeIntent,
                    pendingFlag,
                )
                views.setOnClickPendingIntent(R.id.checklist_empty, openHomePending)
            } else {
                views.setViewVisibility(R.id.checklist_empty, View.GONE)
                views.setViewVisibility(R.id.checklist_list, View.VISIBLE)
            }

            // Configuração do serviço de coleção remota
            val serviceIntent = Intent(context, ChecklistWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.checklist_list, serviceIntent)
            views.setEmptyView(R.id.checklist_list, R.id.checklist_empty)

            // Template de PendingIntent para cliques na lista (requer FLAG_MUTABLE para mesclar fillInIntent)
            val clickTemplate = Intent(context, WidgetActionReceiver::class.java).apply {
                action = WidgetActionReceiver.ACTION_CLICK
            }
            val clickPendingTemplate = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 5,
                clickTemplate,
                mutableFlag,
            )
            views.setPendingIntentTemplate(R.id.checklist_list, clickPendingTemplate)

            return views
        }
    }
}
