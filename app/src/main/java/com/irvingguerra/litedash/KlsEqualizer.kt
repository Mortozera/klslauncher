package com.irvingguerra.litedash

import androidx.compose.runtime.Composable
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography
import com.irvingguerra.litedash.feature.player.Player

@Composable
internal fun KlsEqualizer() {
    SettingsCard("KLS Music Pro", "Equalizador da sessão do player próprio. Não controla DSP de fábrica, aplicativos externos ou rádio AAC com decodificador próprio.") {
        val bands = Player.eqBands
        if (bands.isEmpty()) {
            Label("Inicie uma música USB no player nativo. Equalizador indisponível nesta sessão.", Typography.body)
        } else {
            Button(if (Player.eqEnabled) "Desativar equalizador" else "Ativar equalizador", { Player.enableEq(!Player.eqEnabled) })
            for ((index, hz, level) in bands) {
                Label("$hz Hz · ${level / 100f} dB", Typography.body)
                Button("Reduzir $hz Hz", { Player.adjustEq(index, -100) }, enabled = Player.eqEnabled)
                Button("Aumentar $hz Hz", { Player.adjustEq(index, 100) }, enabled = Player.eqEnabled)
            }
        }
    }
}
