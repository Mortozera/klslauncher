package com.irvingguerra.litedash

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.Typography

private val garageDesigns by lazy { DESIGNS.filter { it.id in futureGaugeIds } }

@Composable
internal fun GarageDialog(
    d: Dependencies,
    paint: Color,
    activeDesign: String?,
    onBack: () -> Unit,
    onDesigns: () -> Unit,
    onWorkshop: (() -> Unit)?,
    onTires: (() -> Unit)?,
) {
    val colors = LocalColors.current
    val context = LocalContext.current
    val selected = garageDesigns.indexOfFirst { it.id == (d.prefs.garageDesign ?: activeDesign) }.coerceAtLeast(0)
    val design = garageDesigns[selected]
    fun selectDesign(offset: Int) {
        d.prefs.garageDesign = garageDesigns[(selected + offset + garageDesigns.size) % garageDesigns.size].id
    }
    val camera = GarageCamera.entries.getOrElse(d.prefs.garageCamera) { GarageCamera.SHOWROOM }
    var failed by remember(context) { mutableStateOf(!supportsGarage(context)) }

    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val surface = if (failed) null else remember(context, paint) {
            GarageSurface(context, paint.toArgb()) { failed = true }
        }
        Column(
            Modifier.fillMaxSize().background(colors.background).safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Label(stringResource(R.string.garage_title), Typography.label, colors.text, modifier = Modifier.weight(1f))
                Row(Modifier.weight(2f, fill = false).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onWorkshop != null) Button(stringResource(R.string.workshop), onWorkshop)
                    if (onTires != null) Button(stringResource(R.string.tires), onTires)
                    Button(stringResource(R.string.designs), onDesigns)
                }
                Button(stringResource(R.string.back), onBack)
            }
            if (surface == null) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Label(stringResource(R.string.garage_unavailable), Typography.small, colors.textMuted)
                }
            } else {
                LifecycleResumeEffect(surface) {
                    surface.onResume()
                    onPauseOrDispose { surface.onPause() }
                }
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    AndroidView(
                        factory = { surface },
                        modifier = Modifier.fillMaxSize(),
                        update = { view ->
                            view.setScene(
                                (design.accent ?: colors.accent).toArgb(),
                                (design.cardColor ?: colors.surface).toArgb(),
                                camera,
                            )
                        },
                    )
                    if (onTires != null) TirePills(d, onTires)
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(stringResource(R.string.garage_left), { surface.rotate(-30f) })
                    Button(stringResource(R.string.garage_right), { surface.rotate(30f) })
                    Button(stringResource(R.string.garage_reset), {
                        d.prefs.garageCamera = GarageCamera.SHOWROOM.ordinal
                        surface.resetAngle()
                    })
                    Button(stringResource(camera.title), {
                        d.prefs.garageCamera = (camera.ordinal + 1) % GarageCamera.entries.size
                    })
                    Label(stringResource(R.string.garage_drag), Typography.small, colors.textMuted)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Button(stringResource(R.string.wheel_previous), {
                        selectDesign(-1)
                    })
                    Label(stringResource(design.name), Typography.label, colors.text, maxLines = 1,
                        modifier = Modifier.weight(1f))
                    Button(stringResource(R.string.wheel_next), { selectDesign(1) })
                }
            }
        }
    }
}
