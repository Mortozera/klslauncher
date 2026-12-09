package com.irvingguerra.litedash

import androidx.compose.runtime.*
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography
import com.irvingguerra.litedash.feature.player.Player

@Composable
internal fun KlsEqualizer() {
    var message by remember { mutableStateOf("") }
    SettingsCard("KLS Music Pro", "Equalizador da sessão do player próprio. Não controla DSP de fábrica, aplicativos externos ou rádio AAC com decodificador próprio.") {
        Label("Balance estéreo: " + when {
            Player.stereoBalance < 0 -> "Esquerda ${-Player.stereoBalance}%"
            Player.stereoBalance > 0 -> "Direita ${Player.stereoBalance}%"
            else -> "Centro"
        }, Typography.body)
        Button("Esquerda", { Player.adjustBalance(-10) })
        Button("Centralizar", { Player.adjustBalance(-Player.stereoBalance) })
        Button("Direita", { Player.adjustBalance(10) })
        val bass = Player.bassLevel
        val spatial = Player.spatialLevel
        Label("Reforço de graves: " + (bass?.let { "${it / 10}%" } ?: "Indisponível"), Typography.body)
        Button("Graves −", { Player.adjustBass(-100) }, enabled = bass != null)
        Button("Graves +", { Player.adjustBass(100) }, enabled = bass != null)
        Label("Virtualização sonora: " + (spatial?.let { "${it / 10}%" } ?: "Indisponível"), Typography.body)
        Button("Virtualização −", { Player.adjustSpatial(-100) }, enabled = spatial != null)
        Button("Virtualização +", { Player.adjustSpatial(100) }, enabled = spatial != null)
        val bands = Player.eqBands
        if (bands.isEmpty()) {
            Label("Inicie uma música USB no player nativo. Equalizador indisponível nesta sessão.", Typography.body)
        } else {
            Button(if (Player.eqEnabled) "Desativar equalizador" else "Ativar equalizador", { Player.enableEq(!Player.eqEnabled) })
            Button("Equalização neutra", { Player.resetEq() })
            for (slot in 1..3) {
                Button("Salvar perfil $slot", { Player.saveEqProfile(slot); message = "Perfil $slot salvo" })
                Button("Aplicar perfil $slot", { message = if (Player.loadEqProfile(slot)) "Perfil $slot aplicado" else "Perfil vazio ou incompatível" })
            }
            if (message.isNotEmpty()) Label(message, Typography.body)
            for ((index, hz, level) in bands) {
                Label("$hz Hz · ${level / 100f} dB", Typography.body)
                Button("Reduzir $hz Hz", { Player.adjustEq(index, -100) }, enabled = Player.eqEnabled)
                Button("Aumentar $hz Hz", { Player.adjustEq(index, 100) }, enabled = Player.eqEnabled)
            }
        }
    }
}
