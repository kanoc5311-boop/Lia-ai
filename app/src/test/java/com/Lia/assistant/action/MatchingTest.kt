package com.Lia.assistant.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchingTest {
    private val apps = listOf("youtube", "youtube music", "google pay", "whatsapp", "tv")

    @Test fun exactThenPrefixThenWordPrefix() {
        assertEquals("youtube", AppMatcher.match("YouTube", apps))
        assertEquals("whatsapp", AppMatcher.match("whats", apps))
        assertEquals("youtube music", AppMatcher.match("you mus", apps))
        assertEquals("google pay", AppMatcher.match("pay", apps))
    }

    @Test fun noLooseSubstringMatching() {
        assertNull(AppMatcher.match("tube", apps))
        assertNull(AppMatcher.match("app", apps))
        assertNull(AppMatcher.match("", apps))
    }

    @Test fun phoneNumbersAreRecognised() {
        assertTrue(ContactRanking.looksLikeNumber("+91 98765-43210"))
        assertFalse(ContactRanking.looksLikeNumber("1234"))
        assertFalse(ContactRanking.looksLikeNumber("Mummy 98765"))
    }

    @Test fun exactOutranksPrefixAndContains() {
        val names = listOf("Big Rahul", "Rahul Sharma", "rahul")
        assertEquals("rahul", names.minByOrNull { ContactRanking.rank("Rahul", it) })
    }
}
