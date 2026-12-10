package com.Lia.assistant.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackAndPcmTest {
    @Test fun pendingTimeAddsUpAndDrains() {
        var now = 1_000L
        val clock = PlaybackClock(24_000) { now }
        clock.queued(48_000)
        clock.queued(24_000)
        assertEquals(1_500L, clock.pendingMs())
        now += 2_000
        assertEquals(0L, clock.pendingMs())
    }

    @Test fun rmsOfSilenceAndFullScale() {
        assertEquals(0f, PcmMath.rms(ByteArray(200)), 0f)
        val loud = ByteArray(200) { if (it % 2 == 0) 0x00 else 0x80.toByte() }
        assertEquals(1f, PcmMath.rms(loud), 0.001f)
    }
}
