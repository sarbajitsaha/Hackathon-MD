package com.coredumped.project.common.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log

private const val TAG = "SoundEffects"

/**
 * Lightweight SoundPool manager for zero-jank short UI sound effects
 * (bubble pop, correct chime, gentle try-again cue) compatible with API 24+.
 */
object SoundEffects {
    private var soundPool: SoundPool? = null
    private var popSoundId: Int = 0
    private var correctSoundId: Int = 0
    private var gentleWrongSoundId: Int = 0
    private val loadedIds = HashSet<Int>()

    fun init(context: Context) {
        if (soundPool != null) return
        val appContext = context.applicationContext
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()

        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(loadedIds) { loadedIds.add(sampleId) }
            }
        }

        soundPool = pool
        popSoundId = loadAsset(appContext, pool, "bubble_pop.mp3")
        correctSoundId = loadAsset(appContext, pool, "correct.mp3")
        gentleWrongSoundId = loadAsset(appContext, pool, "wrong.mp3")
    }

    private fun loadAsset(context: Context, pool: SoundPool, filename: String): Int {
        return try {
            context.assets.openFd("media/$filename").use { afd ->
                pool.load(afd, 1)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not load SFX media/$filename: ${e.message}")
            0
        }
    }

    fun playPop(context: Context) {
        play(context, popSoundId, volume = 0.85f)
    }

    fun playTap(context: Context) {
        play(context, popSoundId, volume = 0.45f, rate = 1.15f)
    }

    fun playFlip(context: Context) {
        play(context, popSoundId, volume = 0.55f, rate = 1.25f)
    }

    fun playCorrect(context: Context) {
        play(context, correctSoundId, volume = 0.9f)
    }

    fun playSuccess(context: Context) {
        playCorrect(context)
    }

    /**
     * Soft, non-startling cue for gentle errorless retry in special-needs quizzes.
     */
    fun playGentleTryAgain(context: Context) {
        play(context, gentleWrongSoundId, volume = 0.3f, rate = 0.9f)
    }

    private fun play(context: Context, soundId: Int, volume: Float, rate: Float = 1.0f) {
        if (SensoryPreferences.isSfxMuted(context)) return
        if (soundPool == null) {
            init(context)
        }
        val pool = soundPool ?: return
        val idToPlay = when (soundId) {
            0 -> return
            else -> soundId
        }
        val isReady = synchronized(loadedIds) { loadedIds.contains(idToPlay) }
        if (isReady) {
            pool.play(idToPlay, volume, volume, 1, 0, rate)
        }
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        popSoundId = 0
        correctSoundId = 0
        gentleWrongSoundId = 0
        synchronized(loadedIds) { loadedIds.clear() }
    }
}
