package com.irvingguerra.litedash

import androidx.compose.foundation.background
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

@Composable
internal fun GarageDialog(paint: Color, onBack: () -> Unit) {
    val colors = LocalColors.current
    val context = LocalContext.current
    var failed by remember(context) { mutableStateOf(!supportsGarage(context)) }

    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val surface = if (failed) null else remember(context, paint, colors.accent) {
            GarageSurface(context, paint.toArgb(), colors.accent.toArgb()) { failed = true }
        }
        Column(
            Modifier.fillMaxSize().background(colors.background).safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Label(stringResource(R.string.garage_title), Typography.label, colors.text, modifier = Modifier.weight(1f))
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
                AndroidView(factory = { surface }, modifier = Modifier.fillMaxWidth().weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(stringResource(R.string.garage_left), { surface.rotate(-30f) })
                    Button(stringResource(R.string.garage_right), { surface.rotate(30f) })
                    Button(stringResource(R.string.garage_reset), surface::resetAngle)
                    Label(stringResource(R.string.garage_drag), Typography.small, colors.textMuted, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
