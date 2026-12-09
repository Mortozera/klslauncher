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
import com.irvingguerra.litedash.core.ui.Button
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
    "com.nwd.action.ACTION_CARTYPE_TIME_CHANGE" to "Relógio veicular",
    "com.nwd.action.ACTION_PORTRAIT_AIR_ELEMENT" to "Climatização",
    "com.nwd.ACTION_OS_BACK_LIGHT_STATE_CHANGE" to "Brilho",
    "com.nwd.android.ACTION_OS_VOLUME_STATE_CHANGE" to "Volume Android",
    "com.nwd.action.tmps.device" to "Dispositivo TPMS",
    "com.nwd.can.action_show_aircondition" to "Dados de climatização",
    "com.nwd.can.action_show_car_door" to "Dados das portas",
    "com.nwd.can.action_show_radar" to "Dados do radar",
    "com.nwd.action.360.backcar" to "Câmera 360",
    "com.nwd.can.action_show_full_aircondition" to "Climatização completa",
    "com.nwd.can.action_show_camera_mode_setting" to "Modo da câmera",
    "com.nwd.can.action_show_volume_status" to "Estado do volume",
    "com.nwd.can.action_show_aircondition_portrait" to "Climatização vertical",
    "com.nwd.can.action_show_car_door_portrait" to "Portas (vertical)",
    "com.nwd.can.action_show_radar_portrait" to "Radar (vertical)",
    "com.nwd.can.action_show_car_door_4volkswagen" to "Portas (protocolo alternativo)",
    "com.nwd.can.action.action_show_car_warnning_info" to "Avisos do veículo",
    "com.nwd.can.ACTION_CARTYPE_CHANGED" to "Alteração do tipo de veículo",
    "com.nwd.can.ACTION_BACK_SHOW_RADAR" to "Radar traseiro",
    "com.nwd.ACTION_CAN_DOOR_WINDOW" to "Portas e vidros",
    "com.nwd.action_hide_radar" to "Ocultação do radar",
    "com.nwd.can.ACTION_RADAR_SOUND" to "Evento sonoro do radar"
)

private val nwdKeys = listOf(
    "extra_steerwheel_angle", "extra_can_door_state", "extra_car_door",
    "extra_can_radar_state", "extra_radar", "extra_aircondition", "extra_portrait_air",
    "extra_tmps_state", "extra_tmps_device", "extra_voltage_value", "extra_mcu_time",
    "extra_light_state", "extra_volume_state", "extra_volume", "extra_backcar_state"
)

internal fun nwdRawValue(value: Any?): String? = when (value) {
    is Int, is Long, is Short, is Byte, is Boolean -> value.toString()
    is Float -> value.takeIf { it.isFinite() }?.toString()
    is Double -> value.takeIf { it.isFinite() }?.toString()
    is ByteArray -> value.take(32).joinToString(",") { (it.toInt() and 255).toString() }
    is IntArray -> value.take(32).joinToString(",")
    else -> null
}

@Composable
internal fun KlsNwdMonitor() {
    val context = LocalContext.current
    val events = remember { mutableStateMapOf<String, Pair<Long, String>>() }
    val counts = remember { mutableStateMapOf<String, Int>() }
    val history = remember { mutableStateListOf<String>() }
    var serviceReport by remember { mutableStateOf("Toque em verificar serviços") }
    var selected by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Aguardando") }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LifecycleResumeEffect(context) {
        events.clear()
        counts.clear()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val action = intent.action ?: return
                if (action !in nwdEvents) return
                val raw = runCatching {
                    @Suppress("DEPRECATION")
                    val extras = intent.extras
                    val keys = (nwdKeys + (extras?.keySet()?.filter { it.length in 1..80 && it.all { c -> c.isLetterOrDigit() || c in "_.-" } }?.sorted()?.take(48) ?: emptyList())).distinct()
                    keys.mapNotNull { name ->
                        @Suppress("DEPRECATION")
                        val value = extras?.get(name)
                        val formatted = nwdRawValue(value)
                        formatted?.let { "$name [${value?.javaClass?.simpleName ?: "?"}]=$it" }
                    }.take(16).joinToString(" · ").ifEmpty { "Sem campo primitivo reconhecido" }
                }.getOrDefault("Formato não reconhecido")
                events[action] = SystemClock.elapsedRealtime() to raw
                counts[action] = ((counts[action] ?: 0) + 1).coerceAtMost(1000000)
                if (history.size >= 100) history.removeAt(0)
                history.add("${SystemClock.elapsedRealtime()} ms | $action | $raw")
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
        Button("Verificar serviços NWD", { serviceReport = klsNwdServiceReport(context) })
        Label(serviceReport, Typography.body)
        Label("Eventos detectados: ${counts.size}/${nwdEvents.size} · Total: ${counts.values.sum()}", Typography.body)
        Label("Android API ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}", Typography.body)
        Button(if (selected) "Mostrar todos os eventos" else "Mostrar somente recebidos", { selected = !selected })
        Button("Limpar contadores", { events.clear(); counts.clear(); history.clear() })
        for ((action, name) in nwdEvents) {
            if (selected && action !in events) continue
            val event = events[action]
            val age = event?.let { (now - it.first).coerceAtLeast(0) / 1000 }
            Label("$name: " + if (event == null) "Sem evento" else "${event.second} · ${age}s atrás · ${counts[action] ?: 0} eventos", Typography.body)
        }
        Label("Direção: valor bruto, escala e unidade ainda não verificadas.", Typography.body)
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        Button("Copiar diagnóstico", {
            val report = nwdEvents.entries.joinToString("\n") { (action, name) ->
                "$name ($action): " + (events[action]?.second ?: "Sem evento") + " | total: " + (counts[action] ?: 0)
            }
            clipboard.setText(androidx.compose.ui.text.AnnotatedString("KLS NWD — dados não autenticados\n" + report + "\nServiços:\n" + serviceReport + "\nAndroid API ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}\nHistórico (tempo desde boot):\n" + history.joinToString("\n")))
        })
    }
}
