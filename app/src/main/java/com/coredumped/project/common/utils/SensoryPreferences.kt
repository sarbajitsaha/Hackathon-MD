package com.coredumped.project.common.utils

import android.content.Context
import androidx.core.content.edit

/**
 * Offline app-wide audio preferences for parents and teachers:
 * - Game Sounds (SFX) Mute: disables bubble-pop and quiz-chime sound effects.
 * - Slow Voice: slows bundled voice clips (0.78x via API 23+ PlaybackParams) and TTS (0.68x).
 */
object SensoryPreferences {
    private const val PREFS_NAME = "app_prefs"
    private const val KEY_SFX_MUTED = "sfx_muted"
    private const val KEY_SLOW_VOICE = "slow_voice"

    fun isSfxMuted(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SFX_MUTED, false)
    }

    fun toggleSfxMute(context: Context): Boolean {
        val next = !isSfxMuted(context)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putBoolean(KEY_SFX_MUTED, next) }
        return next
    }

    fun isSlowVoice(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SLOW_VOICE, false)
    }

    fun toggleSlowVoice(context: Context): Boolean {
        val next = !isSlowVoice(context)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putBoolean(KEY_SLOW_VOICE, next) }
        return next
    }
}
