package com.coredumped.project.common.components

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.coredumped.project.common.utils.AssetMediaHelper
import com.coredumped.project.common.utils.SpeechHelper

private const val TAG = "VideoPlayerComponent"

internal fun preferredAudioLanguageCodesFor(appLang: String): List<String> = when (appLang.lowercase()) {
    "bn" -> listOf("bn", "ben", "en", "eng")
    "hi" -> listOf("hi", "hin", "en", "eng")
    else -> listOf("en", "eng")
}

/**
 * Reusable Compose ExoPlayer wrapper for offline videos in `assets/media/`.
 * Handles lifecycle pause/resume, multi-language audio track selection, clean asset switching,
 * and resource release.
 */
@Composable
fun VideoPlayerComponent(
    modifier: Modifier = Modifier,
    videoAssetPath: String,
    onPlayerReady: (ExoPlayer) -> Unit = {},
    onRelease: () -> Unit = {},
    autoPlay: Boolean = true,
    preferredAudioLanguage: String? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val resolvedAudioLang = preferredAudioLanguage ?: SpeechHelper.getCurrentLanguage(context)

    val exoPlayer = remember(videoAssetPath, resolvedAudioLang) {
        ExoPlayer.Builder(context).build().apply {
            val preferredCodes = preferredAudioLanguageCodesFor(resolvedAudioLang).toTypedArray()
            trackSelectionParameters = trackSelectionParameters
                .buildUpon()
                .setPreferredAudioLanguages(*preferredCodes)
                .build()
            val uri = AssetMediaHelper.getAssetUri(videoAssetPath)
            Log.d(TAG, "Loading video from URI: $uri (path: $videoAssetPath, lang: $resolvedAudioLang)")
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = autoPlay
        }
    }

    LaunchedEffect(exoPlayer) {
        onPlayerReady(exoPlayer)
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
        }
    )

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (autoPlay) exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            Log.d(TAG, "Releasing player for path: $videoAssetPath")
            exoPlayer.release()
            onRelease()
        }
    }
}
