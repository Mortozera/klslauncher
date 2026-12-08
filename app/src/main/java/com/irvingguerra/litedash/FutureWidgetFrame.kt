package com.irvingguerra.litedash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.irvingguerra.litedash.core.ui.LocalColors

/** Lightweight decorative trim, without intercepting playback or widget gestures. */
@Composable
internal fun FutureWidgetFrame(design: String, clock: Boolean, content: @Composable () -> Unit) {
    val index = futureGaugeIds.indexOf(design)
    if (index < 0) {
        content()
        return
    }
    val accent = LocalColors.current.accent
    Box(Modifier.fillMaxSize()) {
        content()
        Canvas(Modifier.matchParentSize()) {
            val inset = 3.dp.toPx()
            if (size.width <= inset * 4 || size.height <= inset * 4) return@Canvas
            val corner = (8 + index * 2).dp.toPx()
            val bounds = Size(size.width - inset * 2, size.height - inset * 2)
            val brush = Brush.linearGradient(listOf(accent.copy(alpha = .85f), Color.White.copy(alpha = .28f), accent.copy(alpha = .12f), accent.copy(alpha = .65f)))
            drawRoundRect(brush, topLeft = Offset(inset, inset), size = bounds, cornerRadius = CornerRadius(corner), style = Stroke(1.5.dp.toPx()))
            val count = if (clock) index + 2 else 12 - index
            val length = bounds.width * .22f / count
            for (i in 0 until count) {
                val x = inset * 2 + i * length * 1.4f
                val y = if (clock) inset else size.height - inset
                drawLine(accent.copy(alpha = .85f), Offset(x, y), Offset(x + length, y), strokeWidth = 2.dp.toPx())
            }
        }
    }
}
