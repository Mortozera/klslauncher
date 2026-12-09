package com.irvingguerra.litedash

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.TextInput
import com.irvingguerra.litedash.core.ui.Typography

/** Planejamento local de manutenção; não representa nem altera o contador do painel/ECU. */
internal fun remainingServiceKm(lastServiceKm: Int, intervalKm: Int, currentKm: Int): Int? {
    if (lastServiceKm !in 0..9_999_999 || currentKm !in lastServiceKm..9_999_999 ||
        intervalKm !in 1_000..50_000) return null
    return (lastServiceKm.toLong() + intervalKm - currentKm).coerceIn(-9_999_999L, 50_000L).toInt()
}

@Composable
internal fun KlsServicePro() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("kls_service_local", Context.MODE_PRIVATE) }
    var last by remember { mutableStateOf(prefs.getInt("last_km", -1).takeIf { it >= 0 }?.toString().orEmpty()) }
    var interval by remember { mutableStateOf(prefs.getInt("interval_km", 10_000).toString()) }
    var current by remember { mutableStateOf(prefs.getInt("current_km", -1).takeIf { it >= 0 }?.toString().orEmpty()) }
    var message by remember { mutableStateOf("") }
    val lastNumber = last.toIntOrNull()
    val intervalNumber = interval.toIntOrNull()
    val currentNumber = current.toIntOrNull()
    val remaining = if (lastNumber != null && intervalNumber != null && currentNumber != null)
        remainingServiceKm(lastNumber, intervalNumber, currentNumber) else null
    SettingsCard("KLS Service Pro", "Controle de revisão salvo apenas nesta central. Digite a quilometragem observada no painel: o aplicativo não lê, modifica nem zera o odômetro ou o aviso de revisão da Jeep.") {
        TextInput(last, { last = it.filter(Char::isDigit).take(7); message = "" }, "KM na última revisão", Modifier.fillMaxWidth())
        TextInput(interval, { interval = it.filter(Char::isDigit).take(5); message = "" }, "Intervalo em KM (1.000 a 50.000)", Modifier.fillMaxWidth())
        TextInput(current, { current = it.filter(Char::isDigit).take(7); message = "" }, "KM atual do painel", Modifier.fillMaxWidth())
        Label(when {
            remaining == null -> "Informe valores válidos; KM atual não pode ser menor que o da última revisão."
            remaining < 0 -> "Revisão local vencida há ${-remaining} km"
            remaining == 0 -> "Revisão local prevista para agora"
            else -> "Faltam ${remaining} km para a revisão local"
        }, Typography.subtitle)
        Button("Salvar acompanhamento", {
            if (remaining != null && lastNumber != null && intervalNumber != null && currentNumber != null) {
                prefs.edit().putInt("last_km", lastNumber).putInt("interval_km", intervalNumber)
                    .putInt("current_km", currentNumber).apply()
                message = "Acompanhamento salvo somente no KLSLauncher"
            }
        }, enabled = remaining != null)
        Button("Registrar revisão realizada agora", {
            if (currentNumber != null && intervalNumber != null &&
                currentNumber in 0..9_999_999 && intervalNumber in 1_000..50_000) {
                last = currentNumber.toString()
                prefs.edit().putInt("last_km", currentNumber).putInt("current_km", currentNumber)
                    .putInt("interval_km", intervalNumber).apply()
                message = "Revisão registrada localmente. Nenhum comando foi enviado ao veículo."
            }
        }, enabled = currentNumber != null && currentNumber in 0..9_999_999 && intervalNumber != null && intervalNumber in 1_000..50_000)
        if (message.isNotBlank()) Label(message, Typography.body)
    }
    SettingsCard("Relógio do painel original", "A hora exibida pelo Android não garante acesso ao relógio do painel da Jeep.") {
        Label("Sincronização com BCM/IPC indisponível: comando não validado para Raise-JEEP K2401.", Typography.body)
    }
    SettingsCard("Sensor da direção", "O fork OBDb Jeep-Renegade contém referências de velocidade das quatro rodas, mas não comprova leitura do ângulo do volante na K2401.") {
        Label("Ângulo e centralização: indisponíveis até identificar uma fonte CANBUS real e validar sua leitura.", Typography.body)
    }
}
