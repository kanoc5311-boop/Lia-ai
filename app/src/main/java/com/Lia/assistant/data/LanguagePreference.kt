package com.Lia.assistant.data

enum class LanguagePreference(val displayName: String, val description: String) {
    AUTO("Auto", "follows whatever you speak"),
    HINDI("Hindi", "always replies in Hindi"),
    HINGLISH("Hinglish", "always replies in Hinglish"),
    ENGLISH("English", "always replies in English"),
}
