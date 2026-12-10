package com.Lia.assistant.data

/** Names shown in the UI mapped to Gemini prebuilt voices. */
object VoiceCatalog {
    const val DEFAULT = "Aoede"

    val voices: Map<String, String> = linkedMapOf(
        "Aoede" to "Aoede",
        "Luna" to "Kore",
        "Nova" to "Leda",
        "Orion" to "Charon",
        "Atlas" to "Puck",
        "Sage" to "Fenrir",
    )

    fun geminiVoice(uiName: String?): String = voices[uiName] ?: DEFAULT
}
