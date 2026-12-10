package com.Lia.assistant.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Per-turn timestamps. A mark that arrives out of order, or twice, is ignored. */
class VoiceLatencyTracker(private val now: () -> Long) {
    enum class Mark { INPUT_TRANSCRIPT, FIRST_AUDIO, TURN_COMPLETE }

    private val marks = LinkedHashMap<Mark, Long>()
    private val reconnects = MutableStateFlow(0)
    val reconnectCount: StateFlow<Int> = reconnects.asStateFlow()

    @Synchronized
    fun mark(mark: Mark) {
        val last = marks.keys.lastOrNull()
        if (last != null && mark.ordinal <= last.ordinal) return
        marks[mark] = now()
    }

    @Synchronized
    fun delta(from: Mark, to: Mark): Long? {
        val start = marks[from] ?: return null
        val end = marks[to] ?: return null
        return end - start
    }

    @Synchronized
    fun newTurn() = marks.clear()

    fun reconnected() {
        reconnects.value += 1
    }

    @Synchronized
    fun reset() {
        marks.clear()
        reconnects.value = 0
    }
}
