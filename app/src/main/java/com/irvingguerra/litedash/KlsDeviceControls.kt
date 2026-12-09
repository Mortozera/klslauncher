package com.irvingguerra.litedash

import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.Typography
import kotlinx.coroutines.delay

@Composable
internal fun KlsDeviceControls() {
    val context = LocalContext.current
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var volume by remember { mutableIntStateOf(0) }
    var brightness by remember { mutableIntStateOf(-1) }
    var message by remember { mutableStateOf("") }
    val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    LaunchedEffect(context) {
        while (true) {
            volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            brightness = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, -1)
            delay(1000)
        }
    }
    SettingsCard("KLS Control · Android", "Controles locais da central, independentes do CANBUS.") {
        Label("Volume multimídia: $volume / $max", Typography.body)
        for (step in listOf(-1, 1)) {
            Button(if (step < 0) "Diminuir volume" else "Aumentar volume", {
                runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (volume + step).coerceIn(0, max), 0) }
                    .onFailure { message = "Controle de volume indisponível" }
            }, enabled = !audio.isVolumeFixed)
        }
        Label("Brilho Android: " + if (brightness in 0..255) "${brightness * 100 / 255}%" else "Indisponível", Typography.body)
        Button("Abrir ajuste de brilho", {
            runCatching { context.startActivity(android.content.Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
                .onFailure { message = "Configuração de tela indisponível" }
        })
        Button("Abrir configurações de áudio", {
            runCatching { context.startActivity(android.content.Intent(Settings.ACTION_SOUND_SETTINGS)) }
                .onFailure { message = "Configuração de áudio indisponível" }
        })
        if (message.isNotEmpty()) Label(message, Typography.body)
    }
}
