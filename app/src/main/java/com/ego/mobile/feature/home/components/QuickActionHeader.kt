package com.ego.mobile.feature.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun QuickActionHeader(
    greeting: String,
    name: String,
    onEditName: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clickable(onClick = onEditName)) {
            Text("${greeting.lowercase()},", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            Text(name, style = MaterialTheme.typography.headlineLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onOpenHistory) {
            Box(
                Modifier.size(44.dp).background(colors.surfaceContainer, CircleShape)
                    .border(1.dp, colors.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(20.dp).semantics { contentDescription = "Ver histórico" }) {
                    val stroke = 1.6.dp.toPx()
                    drawCircle(colors.onSurface, size.minDimension * 0.4f, style = Stroke(stroke))
                    drawLine(colors.onSurface, center.copy(y = size.height * 0.27f), center, stroke)
                    drawLine(colors.onSurface, center, Offset(size.width * 0.66f, size.height * 0.62f), stroke)
                }
            }
        }
        IconButton(onClick = onEditName, modifier = Modifier.semantics { contentDescription = "Editar nome" }) {
            Box(Modifier.size(44.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = colors.onPrimary)
            }
        }
    }
}
