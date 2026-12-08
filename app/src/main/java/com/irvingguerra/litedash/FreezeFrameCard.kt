package com.irvingguerra.litedash

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.Typography
import com.irvingguerra.litedash.feature.obd.FreezeFrame
import kotlinx.coroutines.launch

@Composable
internal fun FreezeFrameCard(d: Dependencies) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val locale = currentLocale()
    val title = stringResource(R.string.obd_freeze_frame)
    var frame by remember(d.obd) { mutableStateOf<FreezeFrame?>(null) }
    var reading by remember(d.obd) { mutableStateOf(false) }
    var attempted by remember(d.obd) { mutableStateOf(false) }

    SettingsCard(title, stringResource(R.string.obd_freeze_help)) {
        Button(stringResource(if (reading) R.string.checking else R.string.obd_freeze_read), {
            reading = true
            scope.launch {
                try {
                    frame = d.obd.freezeFrame()
                    attempted = true
                } finally {
                    reading = false
                }
            }
        }, primary = true, enabled = !reading)

        if (!reading) {
            val result = frame
            if (result != null) {
                val fault = stringResource(R.string.obd_freeze_code, result.code)
                Label(fault, Typography.subtitle)
                val lines = result.values.map { (signal, value) ->
                    stringResource(R.string.garage_service_status,
                        stringResource(sensorName(signal)), sensorText(signal, value, d.prefs.units, locale))
                }
                for (line in lines) Label(line, Typography.body)
                Button(stringResource(R.string.obd_freeze_copy), {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText(title, (listOf(fault) + lines).joinToString("\n")))
                })
            } else if (attempted) {
                Label(stringResource(R.string.obd_freeze_empty), Typography.body, c.textMuted)
            }
        }
    }
}
