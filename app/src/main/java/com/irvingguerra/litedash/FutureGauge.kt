package com.irvingguerra.litedash

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.irvingguerra.litedash.core.ui.LocalColors

internal val futureGaugeIds = listOf("cyber_blue", "black_gold_elite", "carbon_racing_x", "cyberpunk_future", "white_titanium", "jeep_tactical", "space_infinity", "solar_fusion", "matrix_hud", "quantum_glass")

/** Decorative metallic bezel; does not change the measured value or user-selected gauge style. */
@Composable
internal fun FutureGaugeTrim(id: String?, modifier: Modifier) {
    val index = futureGaugeIds.indexOf(id ?: return)
    if (index < 0) return
    val accent = LocalColors.current.accent
    Canvas(modifier) {
        val radius = minOf(size.width, size.height) * .47f
        val center = Offset(size.width / 2, size.height / 2)
        val stroke = radius * .035f
        val segments = listOf(12, 4, 16, 8, 2, 6, 3, 10, 24, 5)[index]
        val gap = listOf(5f, 8f, 4f, 12f, 18f, 9f, 15f, 6f, 3f, 10f)[index]
        val step = 360f / segments
        val top = Offset(center.x - radius, center.y - radius)
        val bounds = Size(radius * 2, radius * 2)
        val metal = Brush.linearGradient(listOf(Color.White.copy(alpha = .65f), accent.copy(alpha = .35f), Color.Black.copy(alpha = .55f), accent.copy(alpha = .85f)), start = top, end = Offset(center.x + radius, center.y + radius))
        for (i in 0 until segments) {
            val angle = i * step + index * 7f
            drawArc(accent.copy(alpha = .12f), angle, step - gap, false, top, bounds, style = Stroke(stroke * 3f))
            drawArc(metal, angle, step - gap, false, top, bounds, style = Stroke(stroke))
            drawArc(accent.copy(alpha = .65f), angle, step - gap, false, top + Offset(stroke * 2, stroke * 2), Size(bounds.width - stroke * 4, bounds.height - stroke * 4), style = Stroke(stroke * .35f))
        }
    }
}
