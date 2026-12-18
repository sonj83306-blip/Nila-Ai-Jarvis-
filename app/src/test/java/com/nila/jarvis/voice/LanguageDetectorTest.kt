package com.nila.jarvis.voice

import com.nila.jarvis.core.model.DetectedSpeechStyle
import com.nila.jarvis.core.model.VoiceLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageDetectorTest {

    @Test
    fun detectsTamilScript() {
        val result = LanguageDetector.detectStyle("வணக்கம் நிலா, லைட் ஆன் பண்ணு", VoiceLanguage.AUTO_TANGLISH)
        assertEquals(DetectedSpeechStyle.TAMIL, result)
    }

    @Test
    fun detectsTanglishMarkers() {
        val result = LanguageDetector.detectStyle("Machan light on pannu", VoiceLanguage.AUTO_TANGLISH)
        assertEquals(DetectedSpeechStyle.TANGLISH, result)
    }

    @Test
    fun detectsStandardEnglish() {
        val result = LanguageDetector.detectStyle("Set brightness to 75 percent", VoiceLanguage.AUTO_TANGLISH)
        assertEquals(DetectedSpeechStyle.ENGLISH, result)
    }
}
