package com.Lia.assistant.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Mutes mic forwarding while the assistant is audible, plus a short tail for room echo. */
object EchoGuard {
    const val ECHO_TAIL_MS = 450L
    const val WATCHDOG_MS = 60_000L

    private val defaultScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    internal var scope: CoroutineScope = defaultScope

    private var active = 0
    @Volatile private var muted = false
    private var tail: Job? = null
    private var watchdog: Job? = null

    fun isMicMuted(): Boolean = muted

    @Synchronized
    fun notifyPlaybackStarted() {
        active++
        muted = true
        tail?.cancel()
        watchdog?.cancel()
        watchdog = scope.launch {
            delay(WATCHDOG_MS)
            reset()
        }
    }

    @Synchronized
    fun notifyPlaybackStopped() {
        if (active == 0) return
        if (--active > 0) return
        watchdog?.cancel()
        tail?.cancel()
        tail = scope.launch {
            delay(ECHO_TAIL_MS)
            unmuteIfIdle()
        }
    }

    @Synchronized
    private fun unmuteIfIdle() {
        if (active == 0) muted = false
    }

    @Synchronized
    fun reset() {
        tail?.cancel()
        watchdog?.cancel()
        active = 0
        muted = false
    }

    internal fun restoreDefaultScope() {
        reset()
        scope = defaultScope
    }
}
