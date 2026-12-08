package com.irvingguerra.litedash

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography
import kotlinx.coroutines.delay
import java.util.Locale

internal fun validParkingCoordinates(lat: Double, lon: Double): Boolean =
    lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0

@Composable
internal fun KlsParking(d: Dependencies) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("kls_parking", Context.MODE_PRIVATE) }
    var saved by remember { mutableStateOf(prefs.getString("position", null)) }
    var message by remember { mutableStateOf("") }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var active by remember { mutableStateOf(false) }
    LifecycleResumeEffect(d.trip) {
        d.trip.acquire()
        active = true
        onPauseOrDispose { active = false; d.trip.release() }
    }
    LaunchedEffect(active) {
        if (active) while (true) { now = SystemClock.elapsedRealtime(); delay(1000) }
    }
    val fix = d.trip.position
    val ready = active && fix != null && fix.hasAccuracy() &&
        freshFix(now - fix.elapsedRealtimeNanos / 1000000, fix.accuracy) &&
        validParkingCoordinates(fix.latitude, fix.longitude)
    SettingsCard("KLS Estacionamento", "Salve manualmente a posição do veículo quando estiver estacionado. Os dados ficam neste dispositivo.") {
        Label(if (ready) "GPS disponível" else "Aguardando localização precisa", Typography.body)
        Label(saved ?: "Nenhuma posição salva", Typography.body)
        Button("Salvar posição atual", {
            val point = d.trip.position
            if (point != null && point.hasAccuracy() &&
                freshFix(SystemClock.elapsedRealtime() - point.elapsedRealtimeNanos / 1000000, point.accuracy) &&
                validParkingCoordinates(point.latitude, point.longitude)) {
                val value = String.format(Locale.US, "%.6f,%.6f", point.latitude, point.longitude)
                prefs.edit().putString("position", value).apply()
                saved = value
                message = "Posição salva"
            } else message = "GPS indisponível"
        }, enabled = ready)
        Button("Abrir localização no mapa", {
            saved?.let { value ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$value?q=$value")))
                } catch (_: android.content.ActivityNotFoundException) {
                    message = "Nenhum aplicativo de mapas disponível"
                }
            }
        }, enabled = saved != null)
        Button("Apagar posição", {
            prefs.edit().remove("position").apply()
            saved = null
            message = "Posição apagada"
        }, enabled = saved != null)
        if (message.isNotEmpty()) Label(message, Typography.body)
    }
}
