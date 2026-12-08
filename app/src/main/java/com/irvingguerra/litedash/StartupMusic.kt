package com.irvingguerra.litedash

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.irvingguerra.litedash.feature.music.MusicMode
import com.irvingguerra.litedash.feature.music.MusicRepository
import com.irvingguerra.litedash.feature.player.Library
import com.irvingguerra.litedash.feature.player.Player
import com.irvingguerra.litedash.feature.player.PlayerSource
import com.irvingguerra.litedash.feature.player.PlayerStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object StartupMusic {
    var attempted = false
}

@Composable
internal fun ResumeUsbAtStart(music: MusicRepository) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(context, music) {
        val job = scope.launch {
            if (StartupMusic.attempted) return@launch
            // The factory radio and media index may take a moment to initialize.
            delay(1_500)
            if (StartupMusic.attempted) return@launch
            StartupMusic.attempted = true

            fun canResume(): Boolean = music.mode == MusicMode.FILES &&
                Player.requests == 0 && !music.music.playingNow() && !music.radio.playingNow()

            if (!canResume() || !Library.hasPermission(context)) return@launch
            val saved = PlayerStore(context).last(PlayerSource.USB) ?: return@launch
            val tracks = try {
                withContext(Dispatchers.IO) { Library.find(context).second }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("StartupMusic", "Unable to read the local music library", e)
                return@launch
            }
            val index = tracks.indexOfFirst { it.key == saved }
            if (index >= 0 && canResume()) Player.play(PlayerSource.USB, tracks, index)
        }
        onPauseOrDispose { job.cancel() }
    }
}
