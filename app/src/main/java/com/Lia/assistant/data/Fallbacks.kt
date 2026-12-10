package com.Lia.assistant.data

/** Pure resolution rules for stored settings, kept Android-free so they can be unit tested. */
object Fallbacks {
    /** DataStore wins, then SharedPreferences, then the default. Blank counts as missing. */
    fun string(dataStore: String?, prefs: String?, default: String): String =
        dataStore?.takeIf { it.isNotBlank() }
            ?: prefs?.takeIf { it.isNotBlank() }
            ?: default

    /** Unknown or removed enum names fall back to the default instead of crashing. */
    inline fun <reified T : Enum<T>> enum(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    fun assistantName(value: String?): String =
        value?.trim()?.take(24)?.takeIf { it.isNotEmpty() } ?: AssistantBrand.NAME
}
