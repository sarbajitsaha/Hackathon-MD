package com.coredumped.project.common.utils

import android.content.Context
import android.media.MediaPlayer
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Manages continuous background music across menu screens with gentle fade-in
 * and persistent mute state.
 */
object BackgroundMusic {
    private var player: MediaPlayer? = null
    private var isPlayerInitialized = false
    private var isMuted = false
    private var shouldBePlaying = false

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var fadeInJob: Job? = null
    private const val MAX_VOLUME = 0.35f
    private const val FADE_DURATION_MS = 1800L

    fun toggleMute(context: Context): Boolean {
        isMuted = !isMuted
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit { putBoolean("is_music_muted", isMuted) }

        if (isMuted) {
            fadeInJob?.cancel()
            if (player?.isPlaying == true) {
                player?.pause()
            }
            player?.setVolume(0f, 0f)
        } else if (shouldBePlaying && isPlayerInitialized) {
            performFadeIn()
        }
        return isMuted
    }

    fun isMuted(context: Context): Boolean {
        isMuted = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getBoolean("is_music_muted", false)
        return isMuted
    }

    fun start(context: Context, musicAssetPath: String) {
        shouldBePlaying = true
        isMuted(context)
        if (player == null) {
            val created = AssetMediaHelper.createMediaPlayer(context.applicationContext, musicAssetPath)
            if (created != null) {
                created.isLooping = true
                created.setOnErrorListener { _, _, _ ->
                    isPlayerInitialized = false
                    player?.release()
                    player = null
                    true
                }
                player = created
                // AssetMediaHelper.createMediaPlayer already calls prepare() synchronously
                isPlayerInitialized = true
                if (!isMuted) {
                    performFadeIn()
                }
            }
        } else if (!isMuted && isPlayerInitialized && player?.isPlaying == false) {
            performFadeIn()
        }
    }

    fun pause(fromNavigation: Boolean = false) {
        if (fromNavigation) {
            shouldBePlaying = false
        }
        fadeInJob?.cancel()
        if (player?.isPlaying == true) {
            player?.pause()
        }
    }

    fun resume() {
        if (shouldBePlaying && !isMuted && isPlayerInitialized && player?.isPlaying == false) {
            fadeInJob?.cancel()
            performFadeIn()
        }
    }

    private fun performFadeIn() {
        val currentPlayer = player ?: return
        if (!isPlayerInitialized || isMuted) return

        fadeInJob?.cancel()
        fadeInJob = scope.launch {
            try {
                currentPlayer.setVolume(0f, 0f)
                if (!currentPlayer.isPlaying) {
                    currentPlayer.start()
                }

                val startTime = System.currentTimeMillis()
                while (System.currentTimeMillis() < startTime + FADE_DURATION_MS) {
                    val elapsed = System.currentTimeMillis() - startTime
                    val vol = ((elapsed.toFloat() / FADE_DURATION_MS) * MAX_VOLUME)
                        .coerceIn(0f, MAX_VOLUME)
                    if (player != null && !isMuted) {
                        player?.setVolume(vol, vol)
                    } else {
                        break
                    }
                    delay(50)
                }
                if (player != null && !isMuted) {
                    player?.setVolume(MAX_VOLUME, MAX_VOLUME)
                }
            } catch (_: IllegalStateException) {
                // Player was released mid-fade
            }
        }
    }

    fun release() {
        shouldBePlaying = false
        fadeInJob?.cancel()
        try {
            if (player?.isPlaying == true) {
                player?.stop()
            }
            player?.release()
        } catch (_: IllegalStateException) {
            // Ignore already released state
        }
        player = null
        isPlayerInitialized = false
    }
}
