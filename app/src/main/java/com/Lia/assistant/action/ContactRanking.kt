package com.Lia.assistant.action

object ContactRanking {
    private val phoneCharacters = Regex("[0-9 +\\-().]+")

    fun looksLikeNumber(query: String): Boolean =
        phoneCharacters.matches(query.trim()) && query.count { it.isDigit() } >= 5

    /** Lower is better: exact, then prefix, then contains. */
    fun rank(query: String, name: String): Int = when {
        name.equals(query, ignoreCase = true) -> 0
        name.startsWith(query, ignoreCase = true) -> 1
        else -> 2
    }
}
