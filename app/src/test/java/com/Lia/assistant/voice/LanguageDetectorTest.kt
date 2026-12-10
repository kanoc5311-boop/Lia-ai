package com.Lia.assistant.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageDetectorTest {
    private fun check(expected: DetectedLanguage, text: String) =
        assertEquals(text, expected, LanguageDetector.detect(text))

    @Test fun devanagariIsHindi() = check(DetectedLanguage.HINDI, "आप कैसे हैं")
    @Test fun romanHindiIsHinglish() = check(DetectedLanguage.HINGLISH, "kya haal hai yaar")
    @Test fun englishStaysEnglish() = check(DetectedLanguage.ENGLISH, "what's the weather")
    @Test fun longEnglishStaysEnglish() =
        check(DetectedLanguage.ENGLISH, "can you tell me what the main news is today")
    @Test fun blankIsUnknown() = check(DetectedLanguage.UNKNOWN, "   ")
    @Test fun digitsOnlyIsUnknown() = check(DetectedLanguage.UNKNOWN, "12345")
}
