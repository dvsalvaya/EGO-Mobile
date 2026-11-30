package com.ego.mobile.feature.history.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ego.mobile.core.ui.theme.EgoColors
import com.ego.mobile.core.ui.theme.EgoTheme
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Null values retain their position and break the plotted line. */
data class HistoryChartPoint(val label: String, val percent: Float?, val isCurrent: Boolean = false)

/** Percentages are in 0..100; comparison is formatted by the caller. */
@Composable
fun HistoryEvolutionChart(
    periodLabel: String,
    points: List<HistoryChartPoint>,
    averagePercent: Float?,
    goalPercent: Int,
    comparison: String?,
    onGoalChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf(false) }
    val current = points.lastOrNull { it.isCurrent }?.percent
    val description = "$periodLabel. Valor atual ${percentText(current)}. Média ${percentText(averagePercent)}."
    Column(modifier.fillMaxWidth().background(EgoColors.surface)) {
        HorizontalDivider(color = EgoColors.border)
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f).semantics { contentDescription = description }) {
                Text("01 · EVOLUÇÃO", color = EgoColors.onSurfaceVariant, fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 1.sp)
                Text(percentText(current), color = EgoColors.onSurface, fontFamily = FontFamily.Monospace, fontSize = 40.sp, lineHeight = 48.sp)
                if (comparison != null) Text(comparison, color = if (points.isEmpty()) EgoColors.onSurfaceVariant else EgoColors.primary, style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Média", color = EgoColors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Text(percentText(averagePercent), color = EgoColors.onSurface, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text("Meta", color = EgoColors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Box(Modifier.heightIn(min = 48.dp).clickable(onClickLabel = "Editar meta") { editing = true }
                    .semantics { contentDescription = "Editar meta, $goalPercent por cento" }, contentAlignment = Alignment.TopEnd) {
                    Text("$goalPercent%", color = EgoColors.primary, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                }
            }
        }
        EvolutionPlot(points, goalPercent, Modifier.fillMaxWidth().height(210.dp))
        HorizontalDivider(color = EgoColors.border)
    }
    if (editing) GoalDialog(goalPercent, onDismiss = { editing = false }, onSave = { onGoalChange(it); editing = false })
}

@Composable
private fun GoalDialog(goal: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var input by remember(goal) { mutableStateOf(goal.toString()) }
    val value = input.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar meta") },
        text = {
            OutlinedTextField(value = input, onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) input = it },
                label = { Text("Meta diária (%)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = value == null || value !in 0..100,
                supportingText = { if (value == null || value !in 0..100) Text("Informe um valor entre 0 e 100.") })
        },
        confirmButton = { TextButton(onClick = { value?.let(onSave) }, enabled = value != null && value in 0..100) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun EvolutionPlot(points: List<HistoryChartPoint>, goal: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val top = 8.dp.toPx()
        val bottom = size.height - 30.dp.toPx()
        val plotHeight = bottom - top
        val left = 24.dp.toPx()
        val right = size.width - 44.dp.toPx()
        fun y(value: Float) = bottom - value.coerceIn(0f, 100f) / 100f * plotHeight
        fun x(index: Int) = if (points.size <= 1) (left + right) / 2 else left + (right - left) * index / (points.size - 1)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(151, 151, 158)
            textSize = 10.sp.toPx()
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.RIGHT
        }
        for (tick in 0..10) {
            val value = tick * 10
            val py = y(value.toFloat())
            drawLine(EgoColors.border.copy(alpha = if (tick == 0) 1f else .55f), Offset(0f, py), Offset(size.width, py), strokeWidth = 1.dp.toPx())
            if (abs(value - goal.coerceIn(0, 100)) >= 8) drawIntoCanvas { it.nativeCanvas.drawText("$value", size.width - 6.dp.toPx(), (py - 3.dp.toPx()).coerceAtLeast(10.sp.toPx()), labelPaint) }
        }
        val gy = y(goal.toFloat())
        drawLine(EgoColors.primary.copy(alpha = .65f), Offset(0f, gy), Offset(size.width, gy), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())))
        labelPaint.color = android.graphics.Color.rgb(110, 231, 183)
        drawIntoCanvas { it.nativeCanvas.drawText("${goal.coerceIn(0, 100)}", size.width - 6.dp.toPx(), (gy - 3.dp.toPx()).coerceAtLeast(10.sp.toPx()), labelPaint) }
        if (points.isEmpty()) {
            labelPaint.color = android.graphics.Color.rgb(151, 151, 158)
            labelPaint.textAlign = Paint.Align.CENTER
            labelPaint.typeface = Typeface.DEFAULT
            labelPaint.textSize = 13.sp.toPx()
            drawIntoCanvas { it.nativeCanvas.drawText("Os dias aparecem aqui", size.width / 2, (top + bottom) / 2, labelPaint) }
            labelPaint.typeface = Typeface.MONOSPACE
            labelPaint.textSize = 10.sp.toPx()
        }
        val runs = mutableListOf<MutableList<Pair<Int, Float>>>()
        points.forEachIndexed { index, point ->
            val value = point.percent?.takeIf { it.isFinite() }
            if (value != null) {
                if (index == 0 || points[index - 1].percent?.isFinite() != true) runs.add(mutableListOf())
                runs.last().add(index to value)
            }
        }
        runs.forEach { run ->
            if (run.size > 1) {
                val path = Path().apply {
                    moveTo(x(run.first().first), y(run.first().second))
                    run.zipWithNext().forEach { (a, b) ->
                        val ax = x(a.first); val bx = x(b.first); val mid = (ax + bx) / 2
                        cubicTo(mid, y(a.second), mid, y(b.second), bx, y(b.second))
                    }
                }
                val area = Path().apply { addPath(path); lineTo(x(run.last().first), bottom); lineTo(x(run.first().first), bottom); close() }
                drawPath(area, EgoColors.primary.copy(alpha = .10f))
                drawPath(path, EgoColors.primary, style = Stroke(width = 2.dp.toPx()))
            }
            run.forEach { (index, value) ->
                val center = Offset(x(index), y(value))
                if (points[index].isCurrent) {
                    drawCircle(EgoColors.primary.copy(alpha = .18f), 9.dp.toPx(), center)
                    drawCircle(EgoColors.primary, 4.5.dp.toPx(), center)
                } else {
                    drawCircle(EgoColors.surface, 3.dp.toPx(), center)
                    drawCircle(EgoColors.primary, 3.dp.toPx(), center, style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        labelPaint.textAlign = Paint.Align.CENTER
        val labelStride = ceil((points.size - 1).coerceAtLeast(0) * 40.dp.toPx() / (right - left).coerceAtLeast(1f)).toInt().coerceAtLeast(1)
        points.forEachIndexed { index, point ->
            if (index != points.lastIndex && (index % labelStride != 0 || (points.lastIndex - index) < labelStride)) return@forEachIndexed
            labelPaint.color = if (point.isCurrent) android.graphics.Color.rgb(110, 231, 183) else android.graphics.Color.rgb(185, 185, 191)
            drawIntoCanvas { it.nativeCanvas.drawText(point.label, x(index), size.height - 7.dp.toPx(), labelPaint) }
        }
    }
}

private fun percentText(value: Float?): String = value?.takeIf { it.isFinite() }?.let { "${it.roundToInt()}%" } ?: "—"

@Preview(widthDp = 390, showBackground = true, backgroundColor = 0xFF0B0B0C)
@Composable
private fun HistoryEvolutionChartPreview() {
    EgoTheme {
        HistoryEvolutionChart("Semana", listOf(58f, 74f, 52f, 81f, 69f, 93f, 84f).mapIndexed { index, value ->
            HistoryChartPoint(listOf("seg", "ter", "qua", "qui", "sex", "sáb", "hoje")[index], value, index == 6)
        }, 73f, 77, "+9 pts vs. semana anterior", {})
    }
}

@Preview(widthDp = 390, showBackground = true, backgroundColor = 0xFF0B0B0C)
@Composable
private fun EmptyHistoryEvolutionChartPreview() {
    EgoTheme { HistoryEvolutionChart("Semana", emptyList(), null, 80, null, {}) }
}
