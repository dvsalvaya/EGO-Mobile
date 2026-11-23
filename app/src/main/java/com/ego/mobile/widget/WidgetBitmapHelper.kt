package com.ego.mobile.widget

import android.content.Context
import android.graphics.*

object WidgetBitmapHelper {

    /**
     * Renderiza o anel de progresso com a fração centralizada.
     * Cor de progresso: Verde-menta (#52B788)
     * Trilha de fundo: (#29292D)
     * Texto: (#F5F5F5)
     */
    fun renderProgressRing(
        done: Int,
        total: Int,
        sizePx: Int = 200,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val strokeWidth = sizePx * 0.11f
        val padding = strokeWidth / 2f + 4f
        val oval = RectF(padding, padding, sizePx - padding, sizePx - padding)

        // Trilha de fundo do anel
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = Color.parseColor("#29292D")
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        // Arco de progresso (verde-menta)
        if (total > 0 && done > 0) {
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                color = Color.parseColor("#52B788")
                strokeCap = Paint.Cap.ROUND
            }
            val sweepAngle = minOf(360f, (done.toFloat() / total.toFloat()) * 360f)
            // Começa no topo (-90 graus)
            canvas.drawArc(oval, -90f, sweepAngle, false, progressPaint)
        }

        // Texto central da fração (ex: "2/4" ou "—")
        val fractionText = if (total == 0) "—" else "$done/$total"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F5F5")
            textSize = sizePx * 0.28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val textBounds = Rect()
        textPaint.getTextBounds(fractionText, 0, fractionText.length, textBounds)
        val textY = (sizePx / 2f) + (textBounds.height() / 2f) - textBounds.bottom
        canvas.drawText(fractionText, sizePx / 2f, textY, textPaint)

        return bitmap
    }
}
