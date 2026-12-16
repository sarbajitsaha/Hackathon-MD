package com.coredumped.project.common.utils

import android.content.Context
import android.content.res.Configuration
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.content.edit
import java.io.File
import java.util.Locale

private const val TAG = "SpeechHelper"
private const val PREFS_NAME = "app_prefs"
private const val KEY_VOICE_MUTED = "is_voice_muted"
private const val KEY_PREFERRED_LANG = "preferred_language"

/**
 * Offline trilingual voice engine (English, Bengali, Hindi).
 * Priority order:
 * 1. Bundled cheerful neural AI voice clip in `assets/media/voices/{lang}/{key}.mp3`
 * 2. Bundled English clip fallback (e.g. `a.mp3..z.mp3` for English ABC deck)
 * 3. Android offline TextToSpeech (`bn-IN` / `hi-IN` / `en-IN`) for dynamic text
 */
object SpeechHelper {
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isInitializing = false
    private var pendingSpeech: (() -> Unit)? = null
    private var activePlayer: MediaPlayer? = null

    private val voiceCatalog = HashMap<String, Set<String>>()
    private val textToKeyCache = HashMap<String, String>()
    private var cachedCacheLang: String? = null

    fun init(context: Context) {
        val appContext = context.applicationContext
        ensureCatalogLoaded(appContext)
        if (tts != null || isInitializing) return
        isInitializing = true
        try {
            tts = TextToSpeech(appContext) { status ->
                isInitializing = false
                isTtsReady = (status == TextToSpeech.SUCCESS)
                if (isTtsReady) {
                    tts?.setSpeechRate(0.88f)
                    tts?.setPitch(1.06f)
                } else {
                    Log.w(TAG, "TTS initialization returned status=$status")
                }
                val action = pendingSpeech
                pendingSpeech = null
                action?.invoke()
            }
        } catch (e: Exception) {
            isInitializing = false
            isTtsReady = false
            Log.e(TAG, "Failed to create TextToSpeech: ${e.message}")
        }
    }

    internal fun localizedContext(context: Context, lang: String = getCurrentLanguage(context)): Context {
        val locale = when (lang.lowercase()) {
            "bn" -> Locale.forLanguageTag("bn-IN")
            "hi" -> Locale.forLanguageTag("hi-IN")
            else -> Locale.forLanguageTag("en-IN")
        }
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    @Synchronized
    private fun ensureCatalogLoaded(context: Context) {
        val lang = getCurrentLanguage(context)
        if (!voiceCatalog.containsKey(lang)) {
            val files = try {
                context.assets.list("media/voices/$lang")?.toSet() ?: emptySet()
            } catch (_: Exception) {
                emptySet()
            }
            voiceCatalog[lang] = files
        }
        if (cachedCacheLang != lang) {
            textToKeyCache.clear()
            cachedCacheLang = lang
            val files = voiceCatalog[lang].orEmpty()
            val res = localizedContext(context, lang).resources
            val pkg = context.packageName
            for (fileName in files) {
                val key = fileName.removeSuffix(".mp3")
                val resId = res.getIdentifier(key, "string", pkg)
                if (resId != 0) {
                    val str = res.getString(resId).trim()
                    if (str.isNotEmpty()) {
                        textToKeyCache[str] = key
                    }
                }
            }
        }
    }

    fun isVoiceMuted(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VOICE_MUTED, false)
    }

    fun toggleVoiceMute(context: Context): Boolean {
        val nextMuted = !isVoiceMuted(context)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putBoolean(KEY_VOICE_MUTED, nextMuted) }
        if (nextMuted) {
            stop()
        }
        return nextMuted
    }

    fun getCurrentLanguage(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PREFERRED_LANG, "en") ?: "en"
    }

    /**
     * Speaks a string resource by automatically resolving its bundled cheerful AI MP3
     * (`assets/media/voices/{lang}/{entryName}.mp3`) or falling back to localized TTS.
     *
     * @param ignoreMute speak even when the parent has turned Voice off. Only for AAC (Talk board)
     *   output, which is the child's own voice and must never fail silently.
     */
    fun speakRes(
        context: Context,
        @StringRes resId: Int,
        vararg formatArgs: Any,
        englishAssetFallback: String? = null,
        voiceKeyOverride: String? = null,
        ignoreMute: Boolean = false,
        onComplete: (() -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val lang = getCurrentLanguage(appContext)
        val locContext = localizedContext(appContext, lang)
        val text = if (formatArgs.isEmpty()) {
            locContext.getString(resId)
        } else {
            locContext.getString(resId, *formatArgs)
        }
        val key = voiceKeyOverride ?: if (formatArgs.isEmpty()) {
            try {
                appContext.resources.getResourceEntryName(resId)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        speak(
            context = appContext,
            text = text,
            englishAssetFallback = englishAssetFallback,
            voiceKey = key,
            ignoreMute = ignoreMute,
            onComplete = onComplete
        )
    }

    fun speak(
        context: Context,
        text: String,
        englishAssetFallback: String? = null,
        voiceKey: String? = null,
        ignoreMute: Boolean = false,
        onComplete: (() -> Unit)? = null
    ) {
        if (!ignoreMute && isVoiceMuted(context)) return
        val appContext = context.applicationContext
        val lang = getCurrentLanguage(appContext)
        ensureCatalogLoaded(appContext)
        stopActivePlayer()

        // 1. Check bundled cheerful AI voice clip by explicit key or localized text reverse lookup
        val resolvedKey = voiceKey ?: textToKeyCache[text.trim()]
        if (resolvedKey != null) {
            val fileName = "$resolvedKey.mp3"
            if (voiceCatalog[lang]?.contains(fileName) == true) {
                if (playAssetClip(appContext, "voices/$lang/$fileName", onComplete)) {
                    return
                }
            }
        }

        // 2. Only play englishAssetFallback for English mode or language-neutral cards (like a.mp3..z.mp3)
        if (!englishAssetFallback.isNullOrBlank() && (lang == "en" || resolvedKey == null)) {
            if (playAssetClip(appContext, englishAssetFallback, onComplete)) {
                return
            }
        }

        // 3. Fallback to Android offline TextToSpeech for dynamic / custom phrases
        if (tts == null && !isInitializing) {
            pendingSpeech = { speakViaTts(appContext, lang, text) }
            init(appContext)
            return
        }
        if (isInitializing) {
            pendingSpeech = { speakViaTts(appContext, lang, text) }
            return
        }
        speakViaTts(appContext, lang, text)
    }

    fun playLocalFileOrSpeak(
        context: Context,
        audioPath: String?,
        fallbackText: String,
        onComplete: (() -> Unit)? = null
    ) {
        if (isVoiceMuted(context)) return
        val appContext = context.applicationContext
        stopActivePlayer()
        if (!audioPath.isNullOrBlank()) {
            val file = File(audioPath)
            if (file.exists() && file.length() > 0) {
                try {
                    val mp = MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        prepare()
                        setOnCompletionListener { player ->
                            player.release()
                            if (activePlayer === player) activePlayer = null
                            onComplete?.invoke()
                        }
                        setOnErrorListener { player, _, _ ->
                            player.release()
                            if (activePlayer === player) activePlayer = null
                            if (fallbackText.isNotBlank()) {
                                speak(appContext, fallbackText)
                            } else {
                                onComplete?.invoke()
                            }
                            true
                        }
                        start()
                        if (SensoryPreferences.isSlowVoice(appContext)) {
                            try {
                                playbackParams = playbackParams.setSpeed(0.78f)
                            } catch (_: Exception) {
                                // Ignore OEM speed control rejections
                            }
                        }
                    }
                    activePlayer = mp
                    return
                } catch (e: Exception) {
                    Log.w(TAG, "Could not play custom recording: ${e.message}")
                }
            }
        }
        if (fallbackText.isNotBlank()) {
            speak(appContext, fallbackText)
        } else {
            onComplete?.invoke()
        }
    }

    private fun speakViaTts(context: Context, lang: String, text: String) {
        val engine = tts ?: return
        if (!isTtsReady || text.isBlank()) return

        val candidateLocales = when (lang) {
            "bn" -> listOf(
                Locale.forLanguageTag("bn-IN"),
                Locale.forLanguageTag("bn-BD"),
                Locale.forLanguageTag("bn")
            )
            "hi" -> listOf(
                Locale.forLanguageTag("hi-IN"),
                Locale.forLanguageTag("hi")
            )
            else -> listOf(
                Locale.forLanguageTag("en-IN"),
                Locale.US,
                Locale.ENGLISH
            )
        }

        var selectedLocale: Locale? = null
        for (locale in candidateLocales) {
            val availability = engine.isLanguageAvailable(locale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                selectedLocale = locale
                break
            }
        }

        if (selectedLocale != null) {
            engine.language = selectedLocale
            engine.setSpeechRate(if (SensoryPreferences.isSlowVoice(context)) 0.68f else 0.88f)
            engine.setPitch(1.06f)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "twinkle_${System.nanoTime()}")
        } else {
            Log.w(TAG, "Offline TTS voice not available for lang=$lang")
        }
    }

    private fun playAssetClip(
        context: Context,
        assetRelativeToMedia: String,
        onComplete: (() -> Unit)? = null
    ): Boolean {
        stopActivePlayer()
        val mp = AssetMediaHelper.createMediaPlayer(context, assetRelativeToMedia) ?: return false
        activePlayer = mp
        mp.setOnCompletionListener { player ->
            player.release()
            if (activePlayer === player) {
                activePlayer = null
            }
            onComplete?.invoke()
        }
        mp.setOnErrorListener { player, _, _ ->
            player.release()
            if (activePlayer === player) {
                activePlayer = null
            }
            true
        }
        mp.start()
        if (SensoryPreferences.isSlowVoice(context)) {
            try {
                mp.playbackParams = mp.playbackParams.setSpeed(0.78f)
            } catch (_: Exception) {
                // Fallback gracefully to normal speed if OEM player declines PlaybackParams
            }
        }
        return true
    }

    private fun stopActivePlayer() {
        try {
            activePlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            }
        } catch (_: IllegalStateException) {
            // Ignore
        }
        activePlayer = null
    }

    fun stop() {
        pendingSpeech = null
        try {
            tts?.stop()
        } catch (_: Exception) {
            // Ignore
        }
        stopActivePlayer()
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
            // Ignore
        }
        tts = null
        isTtsReady = false
        isInitializing = false
    }
}
