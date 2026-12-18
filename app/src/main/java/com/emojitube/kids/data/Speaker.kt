package com.emojitube.kids.data

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Fala o nome do emoji em português (voz de síntese do Android). */
class Speaker(context: Context) {

    private var ready = false
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    var r = engine.setLanguage(Locale.forLanguageTag("pt-BR"))
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                        r = engine.setLanguage(Locale.forLanguageTag("pt-PT"))
                    }
                    ready = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                    engine.setSpeechRate(0.85f) // um pouco mais devagar, bom para aprender palavras
                }
            }
        }
    }

    fun speak(text: String) {
        if (!ready || text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "emoji")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
