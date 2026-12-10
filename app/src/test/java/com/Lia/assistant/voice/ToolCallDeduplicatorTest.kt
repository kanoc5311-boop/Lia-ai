package com.Lia.assistant.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolCallDeduplicatorTest {
    @Test fun secondDeliveryIsSkipped() {
        val dedup = ToolCallDeduplicator()
        assertTrue(dedup.firstTime("a"))
        assertFalse(dedup.firstTime("a"))
    }

    @Test fun oldestIdIsForgottenAtCapacity() {
        val dedup = ToolCallDeduplicator(capacity = 2)
        listOf("a", "b", "c").forEach { assertTrue(dedup.firstTime(it)) }
        assertFalse(dedup.firstTime("c"))
        assertTrue(dedup.firstTime("a"))
    }

    @Test fun blankIdsAlwaysRun() {
        val dedup = ToolCallDeduplicator()
        assertTrue(dedup.firstTime(""))
        assertTrue(dedup.firstTime(""))
    }
}
