package com.irvingguerra.litedash

import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography
import com.irvingguerra.litedash.core.vehicle.Signal
import com.irvingguerra.litedash.core.vehicle.watch
import kotlinx.coroutines.delay
import java.util.Locale

internal fun freshFix(ageMs: Long, accuracy: Float): Boolean =
    ageMs in 0..5000 && accuracy.isFinite() && accuracy in 0f..30f

internal fun compassDirection(degrees: Float): String {
    if (!degrees.isFinite()) return "—"
    val normalized = ((degrees % 360f) + 360f) % 360f
    return listOf("N", "NE", "L", "SE", "S", "SO", "O", "NO")[((normalized + 22.5f) / 45f).toInt() % 8]
}

@Composable
internal fun KlsLab(d: Dependencies, open: (SettingsSection) -> Unit) {
    var page by rememberSaveable { mutableStateOf(0) }
    SettingsCard("KLS Lab") {
        Button("Off-Road · GPS", { page = 0 }, primary = page == 0)
        Button("Monitor do motor", { page = 1 }, primary = page == 1)
        Button("Desempenho", { page = 2 }, primary = page == 2)
        Button("Estacionamento", { page = 3 }, primary = page == 3)
        Button("Inclinômetro", { page = 4 }, primary = page == 4)
        Button("Central de controle", { page = 5 }, primary = page == 5)
        Button("Perfis de motoristas", { page = 6 }, primary = page == 6)
        Button("Perfis de volume", { page = 7 }, primary = page == 7)
        Button("KLS Service Pro", { page = 8 }, primary = page == 8)
        Button("CANBUS NWD · Diagnóstico", { page = 9 }, primary = page == 9)
        Button("KLS Control · Android", { page = 10 }, primary = page == 10)
        Button("KLS Music Pro · Equalizador", { page = 11 }, primary = page == 11)
        Button("KLS File Center", { page = 12 }, primary = page == 12)
        Button("KLS System · Informações", { page = 13 }, primary = page == 13)
        Button("KLS Black Box · GPS", { page = 14 }, primary = page == 14)
        Button("KLS App Manager", { page = 15 }, primary = page == 15)
        Button("Diagnóstico veicular", { d.obdModule = true; openWorkshopPage(WorkshopPage.SENSORS); open(SettingsSection.WORKSHOP) })
    }
    when (page) {
        0 -> KlsOffRoad(d)
        1 -> KlsEngineMonitor(d)
        2 -> KlsPerformance()
        3 -> KlsParking(d)
        4 -> KlsInclination()
        5 -> KlsQuickPanel()
        6 -> KlsDriverProfiles(d)
        7 -> KlsAudioPresets()
        9 -> KlsNwdMonitor()
        10 -> KlsDeviceControls()
        11 -> KlsEqualizer()
        12 -> KlsFileCenter()
        13 -> KlsSystemInfo()
        14 -> KlsTripRecorder(d)
        15 -> KlsAppManager()
        else -> KlsServicePro()
    }
}

@Composable
private fun KlsOffRoad(d: Dependencies) {
    LifecycleResumeEffect(d.trip) {
        d.trip.acquire()
        onPauseOrDispose { d.trip.release() }
    }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) { now = SystemClock.elapsedRealtime(); delay(1000) }
    }
    val fix = d.trip.position
    val valid = fix != null && fix.hasAccuracy() && freshFix(now - fix.elapsedRealtimeNanos / 1000000, fix.accuracy)
    SettingsCard("KLS Off-Road", "Rumo GPS exige movimento; altitude e posição dependem da precisão do GPS. Não é um instrumento de segurança.") {
        Label(if (valid) "GPS atualizado" else "GPS indisponível ou desatualizado", Typography.subtitle)
        Label("Rumo: " + (if (valid && fix?.hasBearing() == true) compassDirection(fix.bearing) else "—"), Typography.body)
        Label("Altitude: " + (if (valid && fix?.hasAltitude() == true) String.format(currentLocale(), "%.0f m", fix.altitude) else "—"), Typography.body)
        Label("Latitude: " + (if (valid && fix != null) String.format(Locale.US, "%.5f", fix.latitude) else "—"), Typography.body)
        Label("Longitude: " + (if (valid && fix != null) String.format(Locale.US, "%.5f", fix.longitude) else "—"), Typography.body)
        Label("Precisão: " + (if (valid && fix != null) String.format(currentLocale(), "%.0f m", fix.accuracy) else "—"), Typography.body)
    }
}

@Composable
private fun KlsEngineMonitor(d: Dependencies) {
    SettingsCard("KLS Engine Monitor", "Somente leituras disponíveis no barramento. Traço indica ausência de dados.") {
        if (!d.obdModule) {
            Button("Ativar OBD2", { d.obdModule = true })
        } else {
            for (signal in listOf(Signal.RPM, Signal.COOLANT, Signal.OIL, Signal.VOLTAGE, Signal.LOAD, Signal.BOOST)) {
                key(signal) {
                    val value = d.bus.watch(signal)
                    Label(stringResource(sensorName(signal)) + ": " + (value?.let { sensorText(signal, it, d.prefs.units, currentLocale()) } ?: "—"), Typography.body)
                }
            }
        }
    }
}
