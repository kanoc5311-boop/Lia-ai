package com.Lia.assistant.voice

import com.Lia.assistant.voice.ConversationMemory.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationMemoryTest {
    @Test fun fragmentsMergeIntoOneTurn() {
        val memory = ConversationMemory()
        memory.add(Role.USER, "kya ")
        memory.add(Role.USER, "haal")
        memory.add(Role.ASSISTANT, "Badhiya")
        assertEquals("User: kya haal\nYou: Badhiya", memory.recap())
    }

    @Test fun keepsLastTwelveTurnsAndCapsLength() {
        val memory = ConversationMemory()
        repeat(20) { memory.add(Role.USER, "turn$it"); memory.endTurn() }
        assertEquals(12, memory.recap()!!.lines().size)
        memory.add(Role.USER, "x".repeat(5000))
        assertTrue(memory.recap()!!.length <= 1600)
    }

    @Test fun clearedMemoryHasNoRecap() {
        val memory = ConversationMemory()
        memory.add(Role.USER, "hi")
        memory.clear()
        assertNull(memory.recap())
    }
}
