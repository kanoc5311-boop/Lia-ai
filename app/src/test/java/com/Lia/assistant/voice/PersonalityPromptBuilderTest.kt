package com.Lia.assistant.voice

import com.Lia.assistant.data.LanguagePreference
import com.Lia.assistant.data.Personality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalityPromptBuilderTest {
    @Test fun everyCombinationBuilds() {
        for (p in Personality.values()) for (l in LanguagePreference.values()) {
            val prompt = PersonalityPromptBuilder.build(p, l, DetectedLanguage.UNKNOWN, null, "Maya")
            assertTrue(prompt.startsWith("You are Maya,"))
            assertTrue(prompt.contains(p.systemInstruction))
            assertFalse(prompt.contains("Recap:"))
        }
    }

    @Test fun recapOnlyWhenProvided() {
        val prompt = PersonalityPromptBuilder.build(
            Personality.NORMAL, LanguagePreference.AUTO, DetectedLanguage.HINGLISH, "User: hi", "Lia",
        )
        assertTrue(prompt.contains("do not greet again"))
        assertTrue(prompt.endsWith("User: hi"))
    }

    @Test fun tenPersonalitiesWithInstructions() {
        assertEquals(10, Personality.values().size)
        Personality.values().forEach { assertTrue(it.systemInstruction.startsWith("Personality: ")) }
        listOf(Personality.COMPANION, Personality.GF_MODE).forEach {
            assertTrue(it.systemInstruction.contains("Never claim to be human"))
            assertTrue(it.systemInstruction.contains("No sexually explicit content"))
        }
    }
}
