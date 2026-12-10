package com.Lia.assistant.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FallbacksTest {
    @Test fun dataStoreWins() = assertEquals("a", Fallbacks.string("a", "b", "c"))
    @Test fun prefsWhenDataStoreMissing() = assertEquals("b", Fallbacks.string(null, "b", "c"))
    @Test fun defaultWhenBothBlank() = assertEquals("c", Fallbacks.string("", "  ", "c"))

    @Test fun unknownEnumFallsBack() {
        assertEquals(LanguagePreference.AUTO, Fallbacks.enum("KLINGON", LanguagePreference.AUTO))
        assertEquals(LanguagePreference.HINDI, Fallbacks.enum("HINDI", LanguagePreference.AUTO))
    }

    @Test fun blankAssistantNameIsLia() {
        assertEquals("Lia", Fallbacks.assistantName("   "))
        assertEquals("Maya", Fallbacks.assistantName(" Maya "))
    }

    @Test fun unknownVoiceIsAoede() = assertEquals("Aoede", VoiceCatalog.geminiVoice("nobody"))
}
