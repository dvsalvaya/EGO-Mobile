package com.ego.mobile.widget.checklist

import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ego.mobile.R
import com.ego.mobile.domain.usecase.WidgetDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ChecklistWidgetRenderingTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun databaseReadFailureIsVisibleAndOffersOpenEgoAction() {
        val remoteViews = ChecklistWidgetProvider.createRemoteViews(context, 908, null)
        val rendered = remoteViews.apply(context, FrameLayout(context))

        val fraction = rendered.findViewById<TextView>(R.id.checklist_fraction)
        val emptyState = rendered.findViewById<TextView>(R.id.checklist_empty)

        assertEquals("—", fraction.text.toString())
        assertEquals("Resumo indisponível. Abra o EGO para atualizar.", fraction.contentDescription)
        assertEquals(View.VISIBLE, emptyState.visibility)
        assertEquals("Não foi possível carregar. Toque para abrir o EGO.", emptyState.text.toString())
        assertEquals(emptyState.text, emptyState.contentDescription)
        assertTrue(emptyState.isClickable)
        assertTrue(emptyState.isFocusable)
    }

    @Test
    fun trulyEmptyDayDoesNotLookLikeAReadFailureOrZeroFraction() {
        val emptyDay = WidgetDay(LocalDate.of(2026, 11, 23), emptyList(), 0, null)
        val remoteViews = ChecklistWidgetProvider.createRemoteViews(context, 909, emptyDay)
        val rendered = remoteViews.apply(context, FrameLayout(context))

        val fraction = rendered.findViewById<TextView>(R.id.checklist_fraction)
        val emptyState = rendered.findViewById<TextView>(R.id.checklist_empty)

        assertEquals("—", fraction.text.toString())
        assertEquals("Nada previsto para hoje", fraction.contentDescription)
        assertEquals("Nada previsto para hoje", emptyState.text.toString())
        assertEquals(View.VISIBLE, emptyState.visibility)
        assertTrue(emptyState.isClickable)
        assertTrue(emptyState.isFocusable)
    }
}
