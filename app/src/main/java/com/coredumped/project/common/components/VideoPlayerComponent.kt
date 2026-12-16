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

private const val TAG = "VideoPlayerComponent"

/**
 * Reusable Compose ExoPlayer wrapper for offline videos in `assets/media/`.
 * Handles lifecycle pause/resume, clean asset switching, and resource release.
 */
@Composable
fun VideoPlayerComponent(
    modifier: Modifier = Modifier,
    videoAssetPath: String,
    onPlayerReady: (ExoPlayer) -> Unit = {},
    onRelease: () -> Unit = {},
    autoPlay: Boolean = true
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val exoPlayer = remember(videoAssetPath) {
        ExoPlayer.Builder(context).build().apply {
            val uri = AssetMediaHelper.getAssetUri(videoAssetPath)
            Log.d(TAG, "Loading video from URI: $uri (path: $videoAssetPath)")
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
