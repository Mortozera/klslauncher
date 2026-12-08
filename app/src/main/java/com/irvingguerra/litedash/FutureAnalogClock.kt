package com.irvingguerra.litedash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.irvingguerra.litedash.core.ui.LocalColors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.*

@Composable
internal fun FutureAnalogClock(modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) { while (true) { now = Calendar.getInstance(); delay(1000) } }
    val accent = LocalColors.current.accent
    Canvas(modifier.size(42.dp)) {
        val r = size.minDimension / 2
        val c = center
        drawCircle(Brush.radialGradient(listOf(Color(0xFF303844),Color(0xFF080B10)),center=c,radius=r),r,c)
        for(i in 0 until 12) {
            val a=i*PI/6
            val v=Offset(sin(a).toFloat(),-cos(a).toFloat())
            drawLine(accent,c+v*r*.78f,c+v*r*.92f,strokeWidth=r*.05f)
        }
        fun hand(turn: Float,length: Float,width: Float,color: Color) {
            val a=turn*2*PI
            val v=Offset(sin(a).toFloat(),-cos(a).toFloat())
            val n=Offset(-v.y,v.x)*width*r
            val tip=c+v*r*length
            val depth=Offset(r*.04f,r*.07f)
            val p=Path().apply { moveTo((c-n+depth).x,(c-n+depth).y); lineTo((tip+depth).x,(tip+depth).y); lineTo((c+n+depth).x,(c+n+depth).y); close() }
            drawPath(p,Color.Black)
            val face=Path().apply { moveTo((c-n).x,(c-n).y); lineTo(tip.x,tip.y); lineTo((c+n).x,(c+n).y); close() }
            drawPath(face,Brush.linearGradient(listOf(Color.White,color),start=c,end=tip))
        }
        val m=now.get(Calendar.MINUTE)
        hand((now.get(Calendar.HOUR)+m/60f)/12f,.48f,.08f,accent)
        hand(m/60f,.72f,.055f,accent)
        hand(now.get(Calendar.SECOND)/60f,.83f,.025f,Color(0xFFFF5656))
        drawCircle(accent,r*.09f,c)
    }
}
