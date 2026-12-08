package com.irvingguerra.litedash

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.SwitchRow
import com.irvingguerra.litedash.core.ui.Typography
import java.util.Locale

internal class OfflineSpeech(context: Context, private val onReady: (List<Voice>) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null

    init {
        engine = TextToSpeech(context.applicationContext, ::handleInit)
    }

    private fun handleInit(status: Int) {
        handler.post {
            val tts = engine ?: return@post
            val choices = if (status == TextToSpeech.SUCCESS) {
                runCatching {
                    tts.voices.orEmpty().filter {
                        !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
                    }
                }.getOrDefault(emptyList())
            } else emptyList()
            onReady(choices)
        }
    }

    fun say(voice: Voice, text: String): Boolean {
        val tts = engine ?: return false
        return runCatching {
            tts.setVoice(voice) == TextToSpeech.SUCCESS &&
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kls-offline-greeting") == TextToSpeech.SUCCESS
        }.getOrDefault(false)
    }

    fun ask(voice: Voice, text: String, finished: () -> Unit): Boolean {
        val tts = engine ?: return false
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { handler.post(finished) }
            @Deprecated("Required by UtteranceProgressListener")
            override fun onError(utteranceId: String?) { handler.post(finished) }
        })
        return say(voice, text)
    }

    fun close() {
        val tts = engine
        engine = null
        tts?.shutdown()
    }
}

private object GreetingSession {
    var played = false
}

internal fun List<Voice>.forLanguage(locale: Locale): List<Voice> =
    filter { it.locale.language == locale.language }
        .sortedWith(compareByDescending<Voice> { it.locale == locale }.thenByDescending { it.quality }.thenBy { it.name })

@Composable
internal fun OfflineGreeting(prefs: Preferences) {
    if (GreetingSession.played) return
    val context = LocalContext.current
    val locale = currentLocale()
    val message = stringResource(R.string.offline_voice_greeting)
    LifecycleResumeEffect(context, locale) {
        var session: OfflineSpeech? = null
        if (!GreetingSession.played) {
            session = OfflineSpeech(context) { installed ->
                val local = installed.forLanguage(locale)
                val voice = local.firstOrNull { it.name == prefs.offlineVoice } ?: local.firstOrNull()
                if (!GreetingSession.played && voice != null && session?.say(voice, message) == true) {
                    GreetingSession.played = true
                }
            }
        }
        onPauseOrDispose { session?.close() }
    }
}

@Composable
internal fun OfflineVoiceSettings(prefs: Preferences) {
    val context = LocalContext.current
    val locale = currentLocale()
    val message = stringResource(R.string.offline_voice_greeting)
    var speech by remember { mutableStateOf<OfflineSpeech?>(null) }
    var voices by remember(locale) { mutableStateOf<List<Voice>?>(null) }
    var failed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context, locale) {
        voices = null
        val session = OfflineSpeech(context) { voices = it.forLanguage(locale) }
        speech = session
        onPauseOrDispose {
            speech = null
            session.close()
        }
    }

    SettingsCard(stringResource(R.string.offline_voice_title), stringResource(R.string.offline_voice_help)) {
        val available = voices
        val voice = available?.firstOrNull { it.name == prefs.offlineVoice } ?: available?.firstOrNull()
        SwitchRow(
            stringResource(R.string.offline_voice_auto),
            prefs.offlineGreeting,
            { prefs.offlineGreeting = it },
            stringResource(R.string.offline_voice_auto_help),
        )
        if (voice != null && available != null) {
            Label(stringResource(R.string.offline_voice_current, voice.name), Typography.body)
            if (available.size > 1) {
                Button(stringResource(R.string.offline_voice_next), {
                    prefs.offlineVoice = available[(available.indexOf(voice) + 1) % available.size].name
                    failed = false
                })
            }
            Button(stringResource(R.string.offline_voice_test), { failed = speech?.say(voice, message) != true })
        } else if (available == null) {
            Label(stringResource(R.string.checking), Typography.body)
        } else {
            Label(stringResource(R.string.offline_voice_missing), Typography.body)
            val install = remember { Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA) }
            if (install.resolveActivity(context.packageManager) != null) {
                Button(stringResource(R.string.offline_voice_install), {
                    failed = runCatching { context.startActivity(install) }.isFailure
                })
            }
        }
        if (failed) Label(stringResource(R.string.offline_voice_error), Typography.body)
    }
}
