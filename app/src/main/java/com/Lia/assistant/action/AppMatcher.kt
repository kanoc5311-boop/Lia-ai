package com.Lia.assistant.action

/** Label matching without loose substring matches ("go" must not open "Google Pay" by accident). */
object AppMatcher {
    private val spaces = Regex("\\s+")

    fun match(query: String, labels: Collection<String>): String? {
        val wanted = query.trim().lowercase()
        if (wanted.isEmpty()) return null
        if (wanted in labels) return wanted
        val words = wanted.split(spaces)
        return labels.filter { key ->
            key.length >= 3 && (
                key.startsWith(wanted) ||
                    wanted.startsWith(key) ||
                    key.split(spaces).let { parts -> words.all { w -> parts.any { it.startsWith(w) } } }
                )
        }.minByOrNull { kotlin.math.abs(it.length - wanted.length) }
    }
}
