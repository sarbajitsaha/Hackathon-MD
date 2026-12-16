package com.coredumped.project.features.calm

import android.media.MediaPlayer
import android.os.PowerManager
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleMenuHubScaffold
import com.coredumped.project.common.components.TwinkleTileCard
import com.coredumped.project.common.utils.AssetMediaHelper
import com.coredumped.project.navigation.safePopBackStack

private const val TAG = "CalmAudioScreen"

data class SoundData(
    @DrawableRes val imageResId: Int,
    @StringRes val textResId: Int,
    val key: String,
    val assetFileName: String
)

@Composable
fun CalmAudioScreen(navController: NavController) {
    val context = LocalContext.current
    var currentPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var activeSound by remember { mutableStateOf<SoundData?>(null) }
    var volume by remember { mutableFloatStateOf(1.0f) }

    fun releasePlayer() {
        try {
            currentPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (_: IllegalStateException) {
            // Ignore
        }
        currentPlayer = null
        isPlaying = false
        activeSound = null
    }

    fun startSound(soundData: SoundData) {
        releasePlayer()
        val player = AssetMediaHelper.createMediaPlayer(context, soundData.assetFileName)
        if (player == null) {
            Log.e(TAG, "Failed to load asset audio: ${soundData.assetFileName}")
            return
        }
        try {
            player.setWakeMode(context.applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
        } catch (_: SecurityException) {
            // Fallback gracefully if wake lock unavailable
        }
        player.isLooping = true
        player.setVolume(volume, volume)
        player.setOnErrorListener { mp, _, _ ->
            mp.release()
            if (currentPlayer === mp) {
                currentPlayer = null
                isPlaying = false
                activeSound = null
            }
            true
        }
        player.start()
        currentPlayer = player
        activeSound = soundData
        isPlaying = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (currentPlayer?.isPlaying == true) {
                        currentPlayer?.pause()
                        isPlaying = false
                    }
                }
                Lifecycle.Event.ON_STOP -> releasePlayer()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            releasePlayer()
        }
    }

    val natureSounds = remember {
        listOf(
            SoundData(R.drawable.calm_rain, R.string.sound_rain, "nature_rain", "calm_rain.mp3"),
            SoundData(R.drawable.calm_bird, R.string.sound_birds, "nature_birds", "calm_bird.mp3")
        )
    }
    val musicSounds = remember {
        listOf(
            SoundData(R.drawable.calm_flute, R.string.sound_flute, "music_flute", "calm_flute.mp3")
        )
    }

    val current = activeSound
    TwinkleMenuHubScaffold(
        title = stringResource(R.string.calm_audio),
        onBack = {
            releasePlayer()
            navController.safePopBackStack()
        },
        bottomBar = if (currentPlayer != null && current != null) {
            {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xD91E293B),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(current.textResId),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(0.9f)
                                .padding(end = 12.dp)
                        )
                        Slider(
                            value = volume,
                            onValueChange = { newVolume ->
                                volume = newVolume
                                currentPlayer?.setVolume(newVolume, newVolume)
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1.3f),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color(0xFF4CAF50),
                                inactiveTrackColor = Color.White.copy(alpha = 0.4f)
                            )
                        )
                        Row(
                            modifier = Modifier.weight(0.8f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (isPlaying) {
                                        currentPlayer?.pause()
                                        isPlaying = false
                                    } else {
                                        currentPlayer?.start()
                                        isPlaying = true
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) {
                                        stringResource(R.string.pause_button)
                                    } else {
                                        stringResource(R.string.play_button)
                                    },
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            IconButton(
                                onClick = { releasePlayer() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Stop,
                                    contentDescription = stringResource(R.string.stop_button),
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.88f),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionBadge(text = stringResource(R.string.category_nature_sounds))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    natureSounds.forEach { soundData ->
                        TwinkleTileCard(
                            label = stringResource(soundData.textResId),
                            imageResId = soundData.imageResId,
                            isActive = activeSound?.key == soundData.key,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { startSound(soundData) }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionBadge(text = stringResource(R.string.category_music_sounds))
                musicSounds.forEach { soundData ->
                    TwinkleTileCard(
                        label = stringResource(soundData.textResId),
                        imageResId = soundData.imageResId,
                        isActive = activeSound?.key == soundData.key,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        onClick = { startSound(soundData) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.88f))
            .padding(horizontal = 18.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = Color(0xFF1A237E),
            maxLines = 1
        )
    }
}
