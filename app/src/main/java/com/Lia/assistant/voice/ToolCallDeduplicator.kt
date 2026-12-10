package com.Lia.assistant.voice

/** Remembers recent tool call ids so a re-delivered call is not executed twice. */
class ToolCallDeduplicator(private val capacity: Int = 256) {
    private val seen = LinkedHashSet<String>()

    /** True when the call should run. Calls without an id cannot be matched, so they always run. */
    @Synchronized
    fun firstTime(id: String): Boolean {
        if (id.isEmpty()) return true
        if (!seen.add(id)) return false
        if (seen.size > capacity) seen.iterator().let { it.next(); it.remove() }
        return true
    }
}
