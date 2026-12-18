package com.nila.jarvis.voice

import com.nila.jarvis.core.model.DetectedSpeechStyle
import com.nila.jarvis.core.model.VoiceLanguage
import java.util.Locale

object LanguageDetector {

    private val tamilUnicodeRange = '\u0B80'..'\u0BFF'

    private val tanglishMarkers = setOf(
        "vanakkam", "machan", "machi", "nanba", "thambi", "anna", "akka",
        "enna", "epdi", "eppadi", "irukke", "irukka", "irukkinga", "nallaa",
        "pannu", "pannunga", "podu", "podunga", "sollu", "sollunga", "kelu",
        "kaattu", "paaru", "vaanga", "ponga", "vaa", "po", "inga", "anga",
        "aamaa", "aama", "illa", "illai", "nandri", "romba", "konjam", "ippo",
        "naalaikku", "innikki", "seri", "sari", "da", "di", "la", "le", "ya",
        "ethu", "enge", "yaaru", "yen", "ethukku", "kodu", "eduthu", "niruthu",
        "aakku", "maathu", "kurai", "kootu", "thookku", "velicham", "kaathu"
    )

    fun detectStyle(text: String, selectedMode: VoiceLanguage): DetectedSpeechStyle {
        if (text.any { it in tamilUnicodeRange }) {
            return DetectedSpeechStyle.TAMIL
        }

        val tokens = text
            .lowercase(Locale.ROOT)
            .split(Regex("[^a-zA-Z0-9]+"))
            .filter { it.isNotBlank() }

        if (tokens.any { it in tanglishMarkers }) {
            return DetectedSpeechStyle.TANGLISH
        }

        return when (selectedMode) {
            VoiceLanguage.TAMIL -> DetectedSpeechStyle.TAMIL
            VoiceLanguage.AUTO_TANGLISH -> DetectedSpeechStyle.ENGLISH
            VoiceLanguage.ENGLISH -> DetectedSpeechStyle.ENGLISH
        }
    }

    fun selectTtsLocale(text: String, fallbackMode: VoiceLanguage): Locale {
        if (text.any { it in tamilUnicodeRange }) {
            return Locale("ta", "IN")
        }
        val style = detectStyle(text, fallbackMode)
        return when (style) {
            DetectedSpeechStyle.TAMIL -> Locale("ta", "IN")
            DetectedSpeechStyle.TANGLISH -> Locale("en", "IN")
            DetectedSpeechStyle.ENGLISH -> if (fallbackMode == VoiceLanguage.ENGLISH) {
                Locale.US
            } else {
                Locale("en", "IN")
            }
        }
    }
}
