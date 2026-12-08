package com.irvingguerra.litedash

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.Typography
import com.irvingguerra.litedash.feature.car.CarDrawing
import com.irvingguerra.litedash.feature.car.CarTurntable
import com.irvingguerra.litedash.feature.car.REAR_TURN

/** Camera presets use the same fractional-turn convention as CarTurntable. */
internal enum class GarageView(val title: String, val turn: Float) {
    FRONT("Frente", .25f),
    SIDE("Lateral", .50f),
    REAR("Traseira", REAR_TURN),
    THREE_QUARTER("3/4", .375f),
}

private enum class GarageScene(val title: String, val top: Color, val bottom: Color, val light: Color) {
    STUDIO("Estúdio", Color(0xFF10171F), Color(0xFF05080D), Color(0xFFFFD48A)),
    NEON("Neon", Color(0xFF111B35), Color(0xFF080A19), Color(0xFF43D7FF)),
    WORKSHOP("Oficina", Color(0xFF243039), Color(0xFF0C1217), Color(0xFFE3F1FF)),
}

/**
 * Visual showroom for the existing downloadable car turntable.
 *
 * The scene is a lightweight GPU-backed Compose canvas, not a fabricated live 3D
 * vehicle model. The car uses the existing painted image sequence, so gestures,
 * finishes and the user's selected car are preserved without an extra GL surface.
 * No animation loops or large textures are allocated by the backdrop.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GarageShowroom(d: Dependencies, onCustomize: () -> Unit) {
    val context = LocalContext.current
    val stored = remember(context) { context.getSharedPreferences("kls_garage_showroom", Context.MODE_PRIVATE) }
    var sceneIndex by remember(stored) { mutableIntStateOf(stored.getInt("scene", 0).coerceIn(0, GarageScene.entries.lastIndex)) }
    var lighting by remember(stored) { mutableStateOf(stored.getBoolean("lighting", true)) }
    val scene = GarageScene.entries[sceneIndex]
    val c = LocalColors.current
    val pkg = d.cars.pkg(d.prefs.carModel)
    val name = d.prefs.carName ?: pkg?.name ?: "Meu veículo"

    SettingsCard("KLS Garage 3D") {
        Label("Showroom interativo · $name", Typography.body, c.text)
        Box(Modifier.fillMaxWidth().widthIn(max = 820.dp).height(255.dp).clip(RoundedCornerShape(18.dp))) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(Brush.verticalGradient(listOf(scene.top, scene.bottom)))
                if (lighting) {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(scene.light.copy(alpha = .28f), Color.Transparent),
                            center = Offset(w * .5f, h * .24f),
                            radius = w.coerceAtLeast(h) * .48f,
                        ),
                        radius = w.coerceAtLeast(h) * .48f,
                        center = Offset(w * .5f, h * .24f),
                    )
                }
                val floorY = h * .76f
                drawLine(scene.light.copy(alpha = if (lighting) .32f else .12f),
                    Offset(0f, floorY), Offset(w, floorY), strokeWidth = 2f)
                // A restrained perspective grid adds depth without distracting motion.
                for (i in 0..8) {
                    val x = w * i / 8f
                    drawLine(scene.light.copy(alpha = .10f), Offset(w / 2f, floorY),
                        Offset(x, h), strokeWidth = 1f)
                }
                for (i in 1..3) {
                    val t = i / 4f
                    val y = floorY + (h - floorY) * t * t
                    drawLine(scene.light.copy(alpha = .08f), Offset(0f, y),
                        Offset(w, y), strokeWidth = 1f)
                }
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(Color.Black.copy(alpha = .62f), Color.Transparent),
                        center = Offset(w * .5f, floorY),
                        radius = w * .36f,
                    ),
                    topLeft = Offset(w * .14f, floorY - h * .10f),
                    size = Size(w * .72f, h * .20f),
                )
            }
            if (pkg != null) {
                CarTurntable(
                    d.cars, pkg, d.prefs.carPaint,
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(.82f).align(Alignment.Center),
                    angle = d.prefs.carAngle,
                    onAngle = { d.prefs.carAngle = it },
                )
            } else {
                CarDrawing(d.prefs.carColor, Modifier.fillMaxWidth(.72f).align(Alignment.Center))
            }
            Label(
                if (pkg != null) "ARRASTE PARA GIRAR · 360°" else "ESCOLHA UM MODELO NO CATÁLOGO",
                Typography.small, Color.White.copy(alpha = .9f),
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
            )
        }
        Label("Ambiente", Typography.label, c.textMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GarageScene.entries.forEachIndexed { index, entry ->
                Button(entry.title, {
                    sceneIndex = index
                    stored.edit { putInt("scene", index) }
                }, primary = sceneIndex == index)
            }
            Button(if (lighting) "Luzes: ligadas" else "Luzes: desligadas", {
                lighting = !lighting
                stored.edit { putBoolean("lighting", lighting) }
            })
        }
        Label("Câmera", Typography.label, c.textMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GarageView.entries.forEach { view ->
                Button(view.title, { d.prefs.carAngle = view.turn }, enabled = pkg != null)
            }
            Button("Personalizar carro", onCustomize, primary = true)
        }
        Label(
            if (pkg != null) "Visualização 360° do modelo baixado. Pintura e acabamento disponíveis em Personalizar carro."
            else "Para visualizar o Jeep Renegade em 360°, selecione e baixe o modelo em Personalizar carro.",
            Typography.small, c.textMuted,
        )
    }
}
