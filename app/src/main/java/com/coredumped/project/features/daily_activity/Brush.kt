package com.coredumped.project.features.daily_activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.NavController
import com.coredumped.project.common.components.AppBackButton
import com.coredumped.project.common.components.VideoPlayerComponent
import com.coredumped.project.navigation.safePopBackStack

@Composable
fun BrushScreen(navController: NavController) {
    DailyActivityVideoPlayer(
        videoAssetPath = "brush_video.mp4",
        navController = navController
    )
}

@Composable
internal fun DailyActivityVideoPlayer(
    videoAssetPath: String,
    navController: NavController
) {
    var hasVideoStarted by remember { mutableStateOf(false) }
    var exoPlayerInstance by remember { mutableStateOf<ExoPlayer?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VideoPlayerComponent(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center),
            videoAssetPath = videoAssetPath,
            onPlayerReady = { player ->
                if (!hasVideoStarted) {
                    player.playWhenReady = true
                    player.repeatMode = Player.REPEAT_MODE_ONE
                    exoPlayerInstance = player
                    hasVideoStarted = true
                }
            },
            onRelease = {
                hasVideoStarted = false
                exoPlayerInstance = null
            },
            autoPlay = true
        )

        AppBackButton(
            onClick = { navController.safePopBackStack() },
            modifier = Modifier.align(Alignment.TopStart)
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayerInstance?.stop()
        }
    }
}
