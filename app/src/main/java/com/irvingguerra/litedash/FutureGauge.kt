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

/** A genuine extruded annular mesh, projected with perspective and lit per face.
 * Software rendering avoids an additional GL surface for every dashboard widget.
 */
internal data class Vertex(val x: Float, val y: Float, val z: Float)
internal data class Face(val vertices: List<Vertex>, val light: Float)
private fun mesh(index: Int): List<Face> {
    val segments = listOf(12,4,16,8,2,6,3,10,24,5)[index]
    val faces = mutableListOf<Face>()
    fun vertex(angle: Double, radius: Float, z: Float) = Vertex(
        (kotlin.math.cos(angle)*radius).toFloat(), (kotlin.math.sin(angle)*radius).toFloat(), z)
    for (segment in 0 until segments) {
        val start = 2*Math.PI*segment/segments + .045
        val end = 2*Math.PI*(segment+1)/segments - .045
        val steps = (96/segments).coerceAtLeast(2)
        val inner = .87f - index%3*.025f
        val depth = .07f + index%4*.025f
        for (j in 0 until steps) {
            val a = start+(end-start)*j/steps
            val b = start+(end-start)*(j+1)/steps
            val oa=vertex(a,1f,depth); val ob=vertex(b,1f,depth)
            val ia=vertex(a,inner,depth); val ib=vertex(b,inner,depth)
            val ba=vertex(a,1f,0f); val bb=vertex(b,1f,0f)
            val ca=vertex(a,inner,0f); val cb=vertex(b,inner,0f)
            val light=(.55+.35*kotlin.math.cos(a+1.2)).toFloat()
            faces.add(Face(listOf(oa,ob,ib,ia),.85f))
            faces.add(Face(listOf(ba,bb,ob,oa),light))
            faces.add(Face(listOf(ca,ia,ib,cb),1f-light*.7f))
            if(j==0) faces.add(Face(listOf(ba,oa,ia,ca),.4f))
            if(j==steps-1) faces.add(Face(listOf(bb,cb,ib,ob),.5f))
        }
    }
    return faces
}

@Composable
internal fun FutureGaugeTrim(id: String?, modifier: Modifier, kind: String = "gauge") {
    val index = futureGaugeIds.indexOf(id ?: return)
    if (index < 0) return
    val accent = LocalColors.current.accent
    val context = androidx.compose.ui.platform.LocalContext.current
    val downloaded = androidx.compose.runtime.produceState<List<Face>?>(null, id, kind) {
        value = null
        value = FutureModelLoader.load(context, id, kind)?.let { decodeFutureMesh(it) }
    }
    val fallback = androidx.compose.runtime.remember(index) { mesh(index) }
    val faces = downloaded.value ?: fallback
    Canvas(modifier) {
        val radius = minOf(size.width,size.height)*.44f
        val tilt = .24f + index%3*.06f
        fun rotate(v: Vertex) = Vertex(v.x, v.y*kotlin.math.cos(tilt)-v.z*kotlin.math.sin(tilt), v.y*kotlin.math.sin(tilt)+v.z*kotlin.math.cos(tilt))
        fun project(v: Vertex): Offset {
            val scale = radius*4f/(4f-v.z)
            return Offset(size.width/2+v.x*scale,size.height/2+v.y*scale)
        }
        val ordered = faces.map { face -> face.copy(vertices=face.vertices.map(::rotate)) }.sortedBy { face -> face.vertices.map { it.z }.average() }
        for (face in ordered) {
            val points = face.vertices.map(::project)
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(points.first().x,points.first().y)
                points.drop(1).forEach { lineTo(it.x,it.y) }
                close()
            }
            drawPath(path, androidx.compose.ui.graphics.lerp(Color(0xFF10151C), accent, face.light))
        }
    }
}
