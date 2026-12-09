package com.irvingguerra.litedash

import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography
import kotlinx.coroutines.delay

@Composable
internal fun KlsTripRecorder(d: Dependencies) {
    var recording by remember { mutableStateOf(false) }
    val samples = remember { mutableStateListOf<String>() }
    var lastFix by remember { mutableLongStateOf(-1L) }
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(d.trip) {
        d.trip.acquire()
        resumed = true
        onPauseOrDispose { resumed = false; d.trip.release() }
    }
    LaunchedEffect(recording, resumed) {
        while (recording && resumed) {
            val fix = d.trip.position
            if (fix != null && fix.hasAccuracy() && freshFix(SystemClock.elapsedRealtime() - fix.elapsedRealtimeNanos / 1000000, fix.accuracy) && fix.elapsedRealtimeNanos != lastFix) {
                lastFix = fix.elapsedRealtimeNanos
                if (samples.size >= 600) samples.removeAt(0)
                samples.add("${fix.time},${fix.latitude},${fix.longitude},${fix.accuracy},${if (fix.hasSpeed()) fix.speed * 3.6f else ""}")
            }
            delay(2000)
        }
    }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    SettingsCard("KLS Black Box · GPS", "Registro manual temporário de até 600 posições reais. Funciona apenas nesta tela em primeiro plano. O relatório contém localização pessoal.") {
        Label("Amostras: ${samples.size}", Typography.body)
        Button(if (recording) "Parar registro" else "Iniciar registro", { recording = !recording })
        Button("Copiar CSV", {
            clipboard.setText(androidx.compose.ui.text.AnnotatedString("epoch_ms,latitude,longitude,accuracy_m,speed_kmh\n" + samples.joinToString("\n")))
        }, enabled = samples.isNotEmpty())
        Button("Limpar registro", { recording = false; samples.clear(); lastFix = -1L })
    }
}

@Composable
internal fun KlsAppManager() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val pm = context.packageManager
    val apps = remember(context) {
        pm.queryIntentActivities(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER), 0)
            .distinctBy { it.activityInfo.packageName }
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .sortedBy { it.first.lowercase() }
    }
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    SettingsCard("KLS App Manager", "Aplicativos visíveis ao Android. Gerenciamento de permissões e armazenamento pelas configurações oficiais.") {
        com.irvingguerra.litedash.core.ui.TextInput(query, { query = it.take(80) }, "Pesquisar aplicativo")
        Label("${apps.size} aplicativos visíveis", Typography.body)
        for ((name, pkg) in apps.filter { it.first.contains(query, true) || it.second.contains(query, true) }.take(40)) {
            Label(name, Typography.body)
            Button("Informações · $name", {
                runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$pkg"))) }
                    .onFailure { message = "Configurações indisponíveis" }
            })
        }
        if (message.isNotEmpty()) Label(message, Typography.body)
    }
}
