@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.Lia.assistant.voice

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EchoGuardTest {
    @After fun tearDown() = EchoGuard.restoreDefaultScope()

    private fun guardTest(block: TestScope.() -> Unit) = runTest {
        EchoGuard.reset()
        EchoGuard.scope = backgroundScope
        block()
    }

    @Test fun unmutesOnlyAfterTail() = guardTest {
        EchoGuard.notifyPlaybackStarted()
        EchoGuard.notifyPlaybackStopped()
        advanceTimeBy(449); runCurrent()
        assertTrue(EchoGuard.isMicMuted())
        advanceTimeBy(2); runCurrent()
        assertFalse(EchoGuard.isMicMuted())
    }

    @Test fun staysMutedUntilEveryPlaybackStops() = guardTest {
        EchoGuard.notifyPlaybackStarted()
        EchoGuard.notifyPlaybackStarted()
        EchoGuard.notifyPlaybackStopped()
        advanceTimeBy(1_000); runCurrent()
        assertTrue(EchoGuard.isMicMuted())
    }

    @Test fun watchdogForcesUnmute() = guardTest {
        EchoGuard.notifyPlaybackStarted()
        advanceTimeBy(60_001); runCurrent()
        assertFalse(EchoGuard.isMicMuted())
    }
}
