package com.Lia.assistant.voice

import com.Lia.assistant.voice.VoiceLatencyTracker.Mark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceLatencyTrackerTest {
    private var now = 0L
    private val tracker = VoiceLatencyTracker { now }

    @Test fun inOrderMarksGiveDeltas() {
        now = 100; tracker.mark(Mark.INPUT_TRANSCRIPT)
        now = 450; tracker.mark(Mark.FIRST_AUDIO)
        now = 900; tracker.mark(Mark.TURN_COMPLETE)
        assertEquals(350L, tracker.delta(Mark.INPUT_TRANSCRIPT, Mark.FIRST_AUDIO))
        assertEquals(800L, tracker.delta(Mark.INPUT_TRANSCRIPT, Mark.TURN_COMPLETE))
    }

    @Test fun outOfOrderAndRepeatedMarksAreIgnored() {
        now = 100; tracker.mark(Mark.FIRST_AUDIO)
        now = 200; tracker.mark(Mark.INPUT_TRANSCRIPT)
        now = 300; tracker.mark(Mark.FIRST_AUDIO)
        now = 400; tracker.mark(Mark.TURN_COMPLETE)
        assertNull(tracker.delta(Mark.INPUT_TRANSCRIPT, Mark.TURN_COMPLETE))
        assertEquals(300L, tracker.delta(Mark.FIRST_AUDIO, Mark.TURN_COMPLETE))
    }

    @Test fun countsReconnects() {
        tracker.reconnected(); tracker.reconnected()
        assertEquals(2, tracker.reconnectCount.value)
    }
}
