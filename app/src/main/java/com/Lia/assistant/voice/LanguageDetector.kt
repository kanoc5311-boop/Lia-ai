package com.Lia.assistant.voice

enum class DetectedLanguage { HINDI, HINGLISH, ENGLISH, UNKNOWN }

object LanguageDetector {
    private val devanagari = 'ऀ'..'ॿ'
    private val separator = Regex("[^a-zA-Z']+")

    // Words that collide with common English ("to", "the", "main", "me") are left out on purpose.
    private val markers = setOf(
        "hai", "hain", "ho", "hoon", "hun", "tha", "thi", "kya", "kyu", "kyun", "kyon", "kaise",
        "kaisa", "kaun", "kab", "kahan", "kidhar", "nahi", "nahin", "haan", "mujhe", "tumhe",
        "tujhe", "aap", "tum", "mera", "meri", "mere", "tera", "teri", "apna", "yaar", "bhai",
        "accha", "acha", "theek", "thik", "matlab", "karna", "karo", "kar", "kiya", "raha", "rahi",
        "rahe", "chahiye", "batao", "bolo", "suno", "dekho", "abhi", "phir", "lekin", "bahut",
        "bohot", "thoda", "kuch", "sab", "wala", "wali", "banao", "kholo", "bhejo", "aaj", "kal",
        "aur", "bhi", "mein", "ko", "ki", "ka", "ke", "se", "haal",
    )

    fun detect(text: String): DetectedLanguage {
        if (text.isBlank()) return DetectedLanguage.UNKNOWN
        if (text.any { it in devanagari }) return DetectedLanguage.HINDI
        val words = text.lowercase().split(separator).filter { it.isNotEmpty() }
        if (words.isEmpty()) return DetectedLanguage.UNKNOWN
        val hits = words.count { it in markers }
        val hinglish = if (words.size <= 4) {
            hits >= 1
        } else {
            hits >= 2 || hits.toDouble() / words.size >= 0.15
        }
        return if (hinglish) DetectedLanguage.HINGLISH else DetectedLanguage.ENGLISH
    }
}
