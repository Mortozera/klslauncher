package com.irvingguerra.litedash

import android.content.Context
import android.media.AudioManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.TextInput
import com.irvingguerra.litedash.core.ui.Typography

@Composable
internal fun KlsDriverProfiles(d: Dependencies) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("kls_drivers", Context.MODE_PRIVATE) }
    var selected by remember { mutableIntStateOf(0) }
    var revision by remember { mutableIntStateOf(0) }
    var name by remember(selected, revision) { mutableStateOf(prefs.getString("name_$selected", "").orEmpty()) }
    var message by remember { mutableStateOf("") }
    SettingsCard("KLS Perfis", "Três perfis locais para guardar o nome do motorista e o tema selecionado.") {
        for (slot in 0..2) {
            val label = remember(revision, slot) { prefs.getString("name_$slot", "").orEmpty() }
            Button("Perfil ${slot + 1}: ${label.ifBlank { "Vazio" }}", { selected = slot; message = "" }, primary = selected == slot)
        }
        TextInput(name, { name = it.take(60) }, "Nome do motorista", Modifier.fillMaxWidth())
        Button("Salvar perfil atual", {
            prefs.edit().putString("name_$selected", name.trim()).putString("design_$selected", d.prefs.design).apply()
            revision++
            message = "Perfil salvo"
        }, enabled = name.isNotBlank())
        Button("Ativar motorista", {
            d.prefs.driverName = prefs.getString("name_$selected", null)
            message = "Motorista ativado"
        }, enabled = prefs.contains("name_$selected"))
        Button("Excluir perfil", {
            prefs.edit().remove("name_$selected").remove("design_$selected").apply()
            revision++
            message = "Perfil excluído"
        }, enabled = prefs.contains("name_$selected"))
        val storedTheme = remember(selected, revision) { prefs.getString("design_$selected", null) }
        Label("Tema registrado: ${storedTheme ?: "Padrão"}", Typography.body)
        if (message.isNotEmpty()) Label(message, Typography.body)
    }
}

@Composable
internal fun KlsAudioPresets() {
    val context = LocalContext.current
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val prefs = remember(context) { context.getSharedPreferences("kls_audio", Context.MODE_PRIVATE) }
    var message by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    SettingsCard("KLS Perfis de volume", "Salve e restaure níveis de volume de mídia. Não altera o equalizador ou outros aplicativos.") {
        for (slot in 0..2) {
            val saved = remember(slot, revision) { prefs.getInt("volume_$slot", -1) }
            Label("Perfil ${slot + 1}: ${if (saved < 0) "Vazio" else saved.toString()}", Typography.body)
            Button("Guardar volume ${slot + 1}", {
                prefs.edit().putInt("volume_$slot", audio.getStreamVolume(AudioManager.STREAM_MUSIC)).apply()
                revision++
                message = "Volume salvo"
            })
            Button("Aplicar volume ${slot + 1}", {
                try {
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, saved.coerceIn(0, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)), 0)
                    message = "Comando de volume enviado"
                } catch (_: SecurityException) { message = "Controle bloqueado pela central" }
            }, enabled = saved >= 0 && !audio.isVolumeFixed)
        }
        if (message.isNotEmpty()) Label(message, Typography.body)
    }
}
