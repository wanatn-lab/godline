package com.example.waterpipe.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Voice prompts through the device text-to-speech engine: Thai prompts, plus English for letter names.
 * Silently does nothing if a language is not installed on the device.
 */
class Voice(context: Context) {
    @Volatile var enabled: Boolean = true
    @Volatile private var inited = false
    @Volatile var thReady = false
        private set
    @Volatile private var enReady = false
    private val thai = Locale("th", "TH")
    private var tts: TextToSpeech? = try {
        TextToSpeech(context.applicationContext) { status -> inited = status == TextToSpeech.SUCCESS; refresh() }
    } catch (_: Throwable) {
        null
    }

    /** Re-check which languages the device engine supports (voice data may be installed later). */
    fun refresh() {
        val engine = tts ?: return
        if (!inited) return
        try {
            thReady = engine.isLanguageAvailable(thai) >= TextToSpeech.LANG_AVAILABLE
            enReady = engine.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE
        } catch (_: Throwable) { }
    }

    fun speak(text: String) {
        if (!thReady) refresh()
        if (!enabled || !thReady) return
        try {
            tts?.setLanguage(thai)
            tts?.setSpeechRate(1f)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "wp")
        } catch (_: Throwable) { }
    }

    /** Queue the completed number twice; false means speech is unavailable or disabled. */
    fun speakThaiTwice(text: String): Boolean {
        if (!thReady) refresh()
        if (!enabled || !thReady) return false
        return try {
            val engine = tts ?: return false
            engine.setLanguage(thai)
            engine.setSpeechRate(0.85f)
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "number-first") != TextToSpeech.SUCCESS) return false
            engine.playSilentUtterance(350L, TextToSpeech.QUEUE_ADD, "number-pause")
            engine.speak(text, TextToSpeech.QUEUE_ADD, null, "number-second") == TextToSpeech.SUCCESS
        } catch (_: Throwable) { false }
    }

    fun isSpeaking(): Boolean = try { tts?.isSpeaking == true } catch (_: Throwable) { false }

    /** Read the letter name twice, with a short pause between repetitions. */
    fun speakEnglish(text: String) {
        if (!enabled || !enReady) return
        try {
            tts?.setLanguage(Locale.US)
            tts?.setSpeechRate(0.85f)
            val engine = tts ?: return
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "letter-first")
            engine.playSilentUtterance(350L, TextToSpeech.QUEUE_ADD, "letter-pause")
            engine.speak(text, TextToSpeech.QUEUE_ADD, null, "letter-second")
        } catch (_: Throwable) { }
    }

    fun stop() { try { tts?.stop() } catch (_: Throwable) { } }

    fun release() {
        try { tts?.shutdown() } catch (_: Throwable) { }
        tts = null
        thReady = false
        enReady = false
    }
}
