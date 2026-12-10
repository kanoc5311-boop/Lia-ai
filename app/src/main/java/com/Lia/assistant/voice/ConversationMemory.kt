package com.Lia.assistant.voice

/**
 * In-memory rolling window used to resume after a reconnect. Live transcripts arrive in fragments,
 * so consecutive fragments from one speaker are merged until [endTurn].
 */
class ConversationMemory(private val maxTurns: Int = 12, private val maxRecapChars: Int = 1600) {
    enum class Role { USER, ASSISTANT }

    private class Turn(val role: Role, val text: StringBuilder)

    private val turns = ArrayDeque<Turn>()
    private var open = false

    @Synchronized
    fun add(role: Role, fragment: String) {
        if (fragment.isBlank()) return
        val last = turns.lastOrNull()
        if (open && last != null && last.role == role) {
            last.text.append(fragment)
        } else {
            turns.addLast(Turn(role, StringBuilder(fragment)))
            while (turns.size > maxTurns) turns.removeFirst()
        }
        open = true
    }

    @Synchronized
    fun endTurn() {
        open = false
    }

    @Synchronized
    fun recap(): String? {
        if (turns.isEmpty()) return null
        return turns.joinToString("\n") {
            val who = if (it.role == Role.USER) "User" else "You"
            "$who: ${it.text.toString().trim()}"
        }.takeLast(maxRecapChars)
    }

    @Synchronized
    fun clear() {
        turns.clear()
        open = false
    }
}
