package com.Lia.assistant.data

import android.content.Context

/** The Gemini key is typed by the user and stays in app-private storage. Never log it. */
object ApiKeyStore {
    private const val KEY = "gemini_api_key"

    fun getKey(context: Context): String =
        NovaPreferences.prefs(context).getString(KEY, "").orEmpty()

    fun saveKey(context: Context, key: String) {
        NovaPreferences.prefs(context).edit().putString(KEY, key.trim()).apply()
    }

    fun hasKey(context: Context): Boolean = getKey(context).isNotBlank()
}
