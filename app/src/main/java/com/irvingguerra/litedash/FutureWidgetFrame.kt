package com.irvingguerra.litedash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.irvingguerra.litedash.core.ui.LocalColors

/** Lightweight decorative trim, without intercepting playback or widget gestures. */
@Composable
internal fun FutureWidgetFrame(design: String?, clock: Boolean, content: @Composable () -> Unit) {
    val index = futureGaugeIds.indexOf(design.orEmpty())
    if (index < 0) {
        content()
        return
    }
    val accent = LocalColors.current.accent
    Box(Modifier.fillMaxSize()) {
        content()
        if (clock) {
            Box(Modifier.align(androidx.compose.ui.Alignment.BottomEnd).size(48.dp)) {
                FutureGaugeTrim(design, Modifier.fillMaxSize(), "clock")
                FutureAnalogClock(Modifier.align(androidx.compose.ui.Alignment.Center))
            }
        } else {
            FutureGaugeTrim(design, Modifier.align(androidx.compose.ui.Alignment.BottomEnd).size(24.dp), "button")
        }
        Canvas(Modifier.matchParentSize()) {
            val inset = 3.dp.toPx()
            if (size.width <= inset * 4 || size.height <= inset * 4) return@Canvas
            val corner = (8 + index * 2).dp.toPx()
            drawExtrudedFrame(index, accent, inset)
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

/** Four bevel surfaces with actual depth coordinates and perspective projection. */
private fun DrawScope.drawExtrudedFrame(index: Int, accent: Color, inset: Float) {
    val w = size.width / 2 - inset
    val h = size.height / 2 - inset
    val bevel = minOf(w,h) * (.035f + index * .003f)
    val depth = bevel * .8f
    data class V(val x: Float,val y: Float,val z: Float)
    fun ring(x: Float,y: Float,z: Float) = listOf(V(-x,-y,z),V(x,-y,z),V(x,y,z),V(-x,y,z))
    val outer = ring(w,h,0f)
    val inner = ring(w-bevel,h-bevel,depth)
    fun project(v: V): Offset {
        val camera = maxOf(size.width,size.height)*3f
        val k = camera/(camera-v.z)
        return Offset(size.width/2+v.x*k,size.height/2+v.y*k)
    }
    for(i in 0..3) {
        val j=(i+1)%4
        val pts=listOf(outer[i],outer[j],inner[j],inner[i]).map(::project)
        val path=Path().apply { moveTo(pts[0].x,pts[0].y); pts.drop(1).forEach { lineTo(it.x,it.y) }; close() }
        val light=listOf(.82f,.42f,.18f,.62f)[i]
        drawPath(path,lerp(Color(0xFF11151C),accent,light).copy(alpha=.85f))
    }
}
