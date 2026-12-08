package com.irvingguerra.litedash

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography
import kotlinx.coroutines.delay

internal fun usedPercent(total: Long, available: Long): Int? =
    if (total <= 0 || available !in 0..total) null
    else ((1.0 - available.toDouble() / total) * 100).toInt().coerceIn(0, 100)

@Composable
internal fun KlsPerformance() {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager }
    var active by remember { mutableStateOf(false) }
    var ram by remember { mutableStateOf("—") }
    var storage by remember { mutableStateOf("—") }
    var cpu by remember { mutableStateOf("—") }
    var process by remember { mutableStateOf("—") }
    LifecycleResumeEffect(Unit) {
        active = true
        onPauseOrDispose { active = false }
    }
    LaunchedEffect(active) {
        var lastCpu = android.os.Process.getElapsedCpuTime()
        var lastTime = android.os.SystemClock.elapsedRealtime()
        if (active) while (true) {
            val cpuNow = android.os.Process.getElapsedCpuTime()
            val timeNow = android.os.SystemClock.elapsedRealtime()
            val elapsed = timeNow - lastTime
            if (elapsed >= 1000) cpu = "${((cpuNow - lastCpu) * 100.0 / elapsed / Runtime.getRuntime().availableProcessors()).toInt().coerceIn(0, 100)}% da capacidade lógica"
            lastCpu = cpuNow
            lastTime = timeNow
            val info = ActivityManager.MemoryInfo()
            manager.getMemoryInfo(info)
            ram = "${info.availMem / 1048576} MB livres / ${info.totalMem / 1048576} MB · ${usedPercent(info.totalMem, info.availMem) ?: "—"}% em uso"
            val disk = StatFs(context.filesDir.absolutePath)
            storage = "${disk.availableBytes / 1048576} MB livres · ${usedPercent(disk.totalBytes, disk.availableBytes) ?: "—"}% em uso"
            val runtime = Runtime.getRuntime()
            process = "${(runtime.totalMemory() - runtime.freeMemory()) / 1048576} MB (heap Java)"
            delay(3000)
        }
    }
    SettingsCard("KLS Performance", "Leituras locais atualizadas a cada 3 segundos enquanto esta tela estiver ativa.") {
        Label("CPU do launcher: $cpu", Typography.body)
        Label("RAM: $ram", Typography.body)
        Label("Armazenamento: $storage", Typography.body)
        Label("Memória do launcher: $process", Typography.body)
    }
}
