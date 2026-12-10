package com.Lia.assistant.voice

/**
 * Estimates how much queued audio is still to be heard. The server sends audio faster than real
 * time, so "the last chunk arrived" is much earlier than "the speaker went quiet".
 */
class PlaybackClock(private val sampleRate: Int, private val now: () -> Long) {
    private var endsAt = 0L

    @Synchronized
    fun queued(pcm16Bytes: Int) {
        val durationMs = pcm16Bytes / 2 * 1000L / sampleRate
        endsAt = maxOf(endsAt, now()) + durationMs
    }

    @Synchronized
    fun pendingMs(): Long = (endsAt - now()).coerceAtLeast(0)

    @Synchronized
    fun reset() {
        endsAt = 0
    }
}
