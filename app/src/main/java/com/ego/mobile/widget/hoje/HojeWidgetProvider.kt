package com.ego.mobile.widget.hoje

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.ego.mobile.R
import com.ego.mobile.data.local.EgoDatabaseProvider
import com.ego.mobile.data.repository.WidgetRepository
import com.ego.mobile.domain.usecase.WidgetDay
import com.ego.mobile.widget.WidgetActionReceiver
import com.ego.mobile.widget.WidgetBitmapHelper
import com.ego.mobile.widget.WidgetRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HojeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateAllHojeWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        updateAllHojeWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    companion object {
        fun updateAllHojeWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager? = null,
            targetIds: IntArray? = null,
        ) {
            val manager = appWidgetManager ?: AppWidgetManager.getInstance(context) ?: return
            val ids = targetIds ?: manager.getAppWidgetIds(
                ComponentName(context, HojeWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                val summary = runCatching {
                    WidgetRepository(EgoDatabaseProvider.getDatabase(context)).readDay()
                }.getOrNull()

                for (id in ids) {
                    renderWidget(context, manager, id, summary)
                }
            }
        }

        private fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            summary: WidgetDay?,
        ) {
            val pendingFlag = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val options = manager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val isExpanded = minWidth >= 180 && minHeight >= 70

            val date = summary?.date
            val done = summary?.done ?: 0
            val total = summary?.total ?: 0
            val isEmpty = summary?.isEmpty ?: true

            val contentDesc = when {
                summary == null -> "EGO Hoje. Toque para abrir."
                isEmpty -> "Nada previsto para hoje. Toque para abrir."
                done == total -> "Todas as $total atividades concluídas hoje. Toque para abrir."
                else -> "$done de $total atividades concluídas hoje. Toque para abrir."
            }

            // --- Layout Compacto (2×2) ---
            val compactViews = RemoteViews(context.packageName, R.layout.widget_hoje_compact)
            val compactRing = WidgetBitmapHelper.renderProgressRing(done, total, 160)
            compactViews.setImageViewBitmap(R.id.hoje_compact_ring, compactRing)
            compactViews.setContentDescription(R.id.hoje_compact_ring, contentDesc)
            compactViews.setContentDescription(R.id.hoje_compact_root, contentDesc)

            val nextText = when {
                summary == null -> "Abrir EGO"
                summary.next != null -> summary.next!!.name
                isEmpty -> "Nada previsto"
                else -> "Tudo feito"
            }
            compactViews.setTextViewText(R.id.hoje_compact_next_item, nextText)

            val openHomeIntent = WidgetActionReceiver.createOpenRouteIntent(
                context,
                WidgetRoute.HOME,
                0L,
                date,
            )
            val openHomePending = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10,
                openHomeIntent,
                pendingFlag,
            )
            compactViews.setOnClickPendingIntent(R.id.hoje_compact_root, openHomePending)

            // --- Layout Expandido (4×2) ---
            val expandedViews = RemoteViews(context.packageName, R.layout.widget_hoje_expanded)
            val expandedRing = WidgetBitmapHelper.renderProgressRing(done, total, 170)
            expandedViews.setImageViewBitmap(R.id.hoje_expanded_ring, expandedRing)
            expandedViews.setContentDescription(R.id.hoje_expanded_ring, contentDesc)
            expandedViews.setContentDescription(R.id.hoje_expanded_root, contentDesc)
            expandedViews.setOnClickPendingIntent(R.id.hoje_expanded_root, openHomePending)

            val highlight = summary?.highlight
            if (highlight != null && highlight.category.isNotBlank()) {
                expandedViews.setViewVisibility(R.id.hoje_expanded_category, View.VISIBLE)
                expandedViews.setTextViewText(R.id.hoje_expanded_category, highlight.category)
            } else {
                expandedViews.setViewVisibility(R.id.hoje_expanded_category, View.GONE)
            }

            expandedViews.setTextViewText(
                R.id.hoje_expanded_title,
                highlight?.title ?: "Abrir EGO",
            )
            expandedViews.setTextViewText(
                R.id.hoje_expanded_button,
                highlight?.actionText ?: "Abrir EGO",
            )

            val buttonActionIntent = if (highlight != null && highlight.route == WidgetRoute.COMPLETE) {
                WidgetActionReceiver.createCompleteHabitIntent(context, highlight.itemId, summary.date)
            } else {
                WidgetActionReceiver.createOpenRouteIntent(
                    context,
                    highlight?.route ?: WidgetRoute.HOME,
                    highlight?.itemId ?: 0L,
                    date,
                )
            }
            val buttonPending = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 1,
                buttonActionIntent,
                pendingFlag,
            )
            expandedViews.setOnClickPendingIntent(R.id.hoje_expanded_button, buttonPending)

            // Responsividade para Android 12+ (API 31+) e fallback para API 24-30
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val remoteViews = RemoteViews(
                    mapOf(
                        SizeF(110f, 110f) to compactViews,
                        SizeF(250f, 110f) to expandedViews,
                    ),
                )
                manager.updateAppWidget(appWidgetId, remoteViews)
            } else {
                manager.updateAppWidget(
                    appWidgetId,
                    if (isExpanded) expandedViews else compactViews,
                )
            }
        }
    }
}
