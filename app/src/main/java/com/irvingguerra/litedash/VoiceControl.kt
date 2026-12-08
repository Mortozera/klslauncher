package com.irvingguerra.litedash

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.Radius
import com.irvingguerra.litedash.core.ui.TextInput
import com.irvingguerra.litedash.core.ui.Typography
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

@Composable
internal fun rememberVoiceControl(prefs: Preferences, onCommand: (VoiceCommand) -> Unit): () -> Unit {
    val context = LocalContext.current
    val locale = currentLocale()
    val commandPrompt = stringResource(R.string.voice_listen)
    val destinationPrompt = stringResource(R.string.voice_destination)
    val commandHandler by rememberUpdatedState(onCommand)
    var open by rememberSaveable { mutableStateOf(false) }
    var destination by rememberSaveable { mutableStateOf(false) }
    var listen by rememberSaveable { mutableStateOf(false) }
    var speaking by rememberSaveable { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf<Int?>(null) }
    var input by rememberSaveable { mutableStateOf("") }

    fun dismiss() {
        open = false
        destination = false
        listen = false
        speaking = false
        status = null
        input = ""
    }

    fun handle(command: VoiceCommand?) {
        when {
            command == null -> status = R.string.voice_unknown
            command.action == VoiceAction.CANCEL -> dismiss()
            command.action == VoiceAction.NAVIGATE && command.destination == null -> {
                destination = true
                input = ""
                status = null
                speaking = true
                listen = true
            }
            else -> {
                dismiss()
                commandHandler(command)
            }
        }
    }

    val recognizer = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (open && result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty()
            handle(matches.firstNotNullOfOrNull { parseVoiceCommand(it, destination) })
        }
    }
    LaunchedEffect(open, listen, destination) {
        if (!open || !listen) return@LaunchedEffect
        if (speaking) {
            val finished = CompletableDeferred<Unit>()
            var session: OfflineSpeech? = null
            try {
                session = OfflineSpeech(context) { voices ->
                    val local = voices.forLanguage(locale)
                    val voice = local.firstOrNull { it.name == prefs.offlineVoice } ?: local.firstOrNull()
                    if (voice == null || session?.ask(voice, destinationPrompt) { finished.complete(Unit) } != true) {
                        finished.complete(Unit)
                    }
                }
                withTimeoutOrNull(4_000) { finished.await() }
            } finally {
                session?.close()
            }
        }
        speaking = false
        listen = false
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (destination) destinationPrompt else commandPrompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        if (runCatching { recognizer.launch(intent) }.isFailure) status = R.string.voice_unavailable
    }

    if (open) {
        val systemAssistant = rememberVoiceIntent()
        val c = LocalColors.current
        Dialog(onDismissRequest = ::dismiss) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.card)).background(c.background).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Label(if (destination) destinationPrompt else stringResource(R.string.voice_commands), Typography.subtitle)
                if (!destination) Label(stringResource(R.string.voice_examples), Typography.small, c.textMuted)
                status?.let { Label(stringResource(it), Typography.small, c.textMuted) }
                TextInput(input, { input = it.take(300) }, if (destination) destinationPrompt else commandPrompt, Modifier.fillMaxWidth())
                if (systemAssistant != null && !destination) {
                    Button(stringResource(R.string.voice_system), {
                        dismiss()
                        runCatching { context.startActivity(systemAssistant) }
                    })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(stringResource(R.string.cancel), ::dismiss)
                    Button(stringResource(R.string.voice_mic), { status = null; listen = true }, enabled = !listen)
                    Button(stringResource(R.string.voice_send), { handle(parseVoiceCommand(input, destination)) }, enabled = input.isNotBlank() && !listen)
                }
            }
        }
    }
    return remember { { if (!open) { open = true; listen = true } } }
}
