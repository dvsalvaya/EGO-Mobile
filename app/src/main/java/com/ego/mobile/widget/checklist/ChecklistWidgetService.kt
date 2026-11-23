package com.ego.mobile.widget.checklist

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.ego.mobile.R
import com.ego.mobile.data.local.EgoDatabaseProvider
import com.ego.mobile.data.repository.WidgetRepository
import com.ego.mobile.domain.usecase.WidgetItem
import com.ego.mobile.domain.usecase.WidgetKind
import com.ego.mobile.widget.WidgetActionReceiver
import com.ego.mobile.widget.WidgetRoute
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

class ChecklistWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return ChecklistRemoteViewsFactory(applicationContext)
    }
}

class ChecklistRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<WidgetItem> = emptyList()
    private var date: LocalDate = LocalDate.now(com.ego.mobile.domain.model.habitZone)

    override fun onCreate() {}

    override fun onDataSetChanged() {
        runCatching {
            runBlocking {
                val repo = WidgetRepository(EgoDatabaseProvider.getDatabase(context))
                val summary = repo.readDay()
                items = summary.items
                date = summary.date
            }
        }
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews? {
        val item = items.getOrNull(position) ?: return null
        val views = RemoteViews(context.packageName, R.layout.widget_checklist_item)

        val timeStr = item.time?.toString()
        val categoryLabel = if (timeStr != null) "${item.kind.label} · $timeStr" else item.kind.label

        if (item.completed) {
            views.setImageViewResource(R.id.checklist_item_check, R.drawable.ic_check_circle)
            views.setContentDescription(R.id.checklist_item_check, "Concluído: ${item.name}")

            // Título riscado
            val spannable = SpannableString(item.name).apply {
                setSpan(StrikethroughSpan(), 0, length, 0)
                setSpan(ForegroundColorSpan(Color.parseColor("#B9B9BF")), 0, length, 0)
            }
            views.setTextViewText(R.id.checklist_item_title, spannable)
            views.setTextViewText(R.id.checklist_item_subtitle, "$categoryLabel · Concluído")
            views.setTextColor(R.id.checklist_item_subtitle, Color.parseColor("#8E8E93"))
        } else {
            views.setImageViewResource(R.id.checklist_item_check, R.drawable.ic_check_box_outline)
            val actionDesc = if (item.kind == WidgetKind.HABIT) "Marcar hábito como feito: ${item.name}" else "Pendente: ${item.name}"
            views.setContentDescription(R.id.checklist_item_check, actionDesc)

            views.setTextViewText(R.id.checklist_item_title, item.name)
            views.setTextColor(R.id.checklist_item_title, Color.parseColor("#F5F5F5"))
            views.setTextViewText(R.id.checklist_item_subtitle, categoryLabel)
            views.setTextColor(R.id.checklist_item_subtitle, Color.parseColor("#B9B9BF"))

            // Se for hábito pendente, toque no botão conclui rapidamente
            if (item.kind == WidgetKind.HABIT) {
                val checkFillIn = Intent().apply {
                    putExtra(WidgetActionReceiver.EXTRA_ACTION_TYPE, WidgetActionReceiver.ACTION_COMPLETE_HABIT)
                    putExtra("widgetItem", item.id)
                    putExtra("widgetDate", date.toString())
                }
                views.setOnClickFillInIntent(R.id.checklist_item_check, checkFillIn)
            } else {
                // Outras áreas abrem os detalhes ao tocar no indicador também
                val route = if (item.kind == WidgetKind.TASK) WidgetRoute.TASK else WidgetRoute.HAIR
                val checkFillIn = Intent().apply {
                    putExtra(WidgetActionReceiver.EXTRA_ACTION_TYPE, WidgetActionReceiver.ACTION_OPEN_ROUTE)
                    putExtra("widgetRoute", route.name)
                    putExtra("widgetItem", item.id)
                    putExtra("widgetDate", date.toString())
                }
                views.setOnClickFillInIntent(R.id.checklist_item_check, checkFillIn)
            }
        }

        // Toque na linha inteira abre o destino específico da atividade
        val rowRoute = when (item.kind) {
            WidgetKind.TASK -> WidgetRoute.TASK
            WidgetKind.HABIT -> WidgetRoute.HABIT
            WidgetKind.HAIR -> WidgetRoute.HAIR
        }
        val rowFillIn = Intent().apply {
            putExtra(WidgetActionReceiver.EXTRA_ACTION_TYPE, WidgetActionReceiver.ACTION_OPEN_ROUTE)
            putExtra("widgetRoute", rowRoute.name)
            putExtra("widgetItem", item.id)
            putExtra("widgetDate", date.toString())
        }
        views.setContentDescription(
            R.id.checklist_item_root,
            "Abrir detalhes: ${item.name} (${item.kind.label})",
        )
        views.setOnClickFillInIntent(R.id.checklist_item_root, rowFillIn)
        views.setContentDescription(
            R.id.checklist_item_content,
            "Abrir detalhes: ${item.name} (${item.kind.label})",
        )
        views.setOnClickFillInIntent(R.id.checklist_item_content, rowFillIn)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = items.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
