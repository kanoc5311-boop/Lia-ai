package com.Lia.assistant.voice

import com.Lia.assistant.data.LanguagePreference
import com.Lia.assistant.data.Personality

object PersonalityPromptBuilder {
    fun build(
        personality: Personality,
        language: LanguagePreference,
        detectedLanguage: DetectedLanguage,
        recap: String?,
        assistantName: String,
    ): String = listOfNotNull(
        "You are $assistantName, a persistent personal voice assistant living on the user's phone. " +
            "Keep replies short and conversational, like spoken conversation.",
        LiaCapabilityPrompts.toolInstruction(assistantName),
        personality.systemInstruction,
        languagePolicy(language, detectedLanguage),
        "Safety: never claim to be human. No sexually explicit content. Stop a topic when the user " +
            "asks. Vary your phrasing and do not repeat the same openers.",
        recap?.let { "This is a continuing conversation — do not greet again. Recap:\n$it" },
    ).joinToString("\n\n")

    private fun languagePolicy(preference: LanguagePreference, detected: DetectedLanguage): String =
        when (preference) {
            LanguagePreference.AUTO -> buildString {
                append("Language: match the user turn by turn (Hindi, Hinglish or English). ")
                append("Never translate what they said back to them.")
                if (detected != DetectedLanguage.UNKNOWN) {
                    append(" They were last speaking ${detected.name.lowercase().replaceFirstChar { it.uppercase() }}.")
                }
            }
            LanguagePreference.HINDI -> "Language: always reply in Hindi."
            LanguagePreference.HINGLISH ->
                "Language: always reply in Hinglish, natural spoken Hindi mixed with English."
            LanguagePreference.ENGLISH -> "Language: always reply in English."
        }
}
