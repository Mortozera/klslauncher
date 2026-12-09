package com.irvingguerra.litedash

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography
import kotlinx.coroutines.delay

// Observational diagnostics only. Vendor broadcasts are not authenticated.
private val nwdEvents = linkedMapOf(
    "com.nwd.action.steerwheel_angle" to "Direção",
    "com.nwd.ACTION_CAN_DOOR_STATE_CHANGE" to "Portas",
    "com.nwd.ACTION_CAN_RADAR_STATE_CHANGE" to "Radar",
    "com.nwd.ACTION_BACKCAR_VIDEO_SIGNAL_STATE" to "Vídeo de ré",
    "com.nwd.action.tmps.state" to "TPMS",
    "com.nwd.action.tmps.alarm" to "Alarme TPMS",
    "com.nwd.action.ACTION_CAN_BATTERY_VOLTAGE" to "Bateria CAN",
    "com.nwd.action.ACTION_CARTYPE_TIME_CHANGE" to "Relógio veicular"
)

@Composable
internal fun KlsNwdMonitor() {
    val context = LocalContext.current
    val events = remember { mutableStateMapOf<String, Pair<Long, String>>() }
    var status by remember { mutableStateOf("Aguardando") }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LifecycleResumeEffect(context) {
        events.clear()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val action = intent.action ?: return
                if (action !in nwdEvents) return
                val raw = if (action == "com.nwd.action.steerwheel_angle") {
                    runCatching {
                        @Suppress("DEPRECATION")
                        val value = intent.extras?.get("extra_steerwheel_angle")
                        if (value is Number) value.toString() else "Formato não reconhecido"
                    }.getOrDefault("Formato não reconhecido")
                } else "Evento recebido"
                events[action] = SystemClock.elapsedRealtime() to raw
            }
        }
        val filter = IntentFilter().apply { nwdEvents.keys.forEach { addAction(it) } }
        val registered = runCatching {
            if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            else context.registerReceiver(receiver, filter)
        }.isSuccess
        status = if (registered) "Escutando eventos NWD" else "Registro indisponível"
        onPauseOrDispose {
            if (registered) runCatching { context.unregisterReceiver(receiver) }
            events.clear()
        }
    }
    LaunchedEffect(Unit) {
        while (true) { now = SystemClock.elapsedRealtime(); delay(500) }
    }
    SettingsCard("KLS NWD · Diagnóstico experimental", "Somente escuta. Eventos externos não autenticados; não representam medições confirmadas. Não use para manobras.") {
        Label(status, Typography.subtitle)
        for ((action, name) in nwdEvents) {
            val event = events[action]
            val age = event?.let { (now - it.first).coerceAtLeast(0) / 1000 }
            Label("$name: " + if (event == null) "Sem evento" else "${event.second} · ${age}s atrás", Typography.body)
        }
        Label("Direção: valor bruto, escala e unidade ainda não verificadas.", Typography.body)
    }
}
