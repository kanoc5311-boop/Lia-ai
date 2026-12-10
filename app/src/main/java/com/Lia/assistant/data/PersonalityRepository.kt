package com.Lia.assistant.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.Lia.assistant.voice.VoiceSessionManager
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

private val Context.assistantDataStore by preferencesDataStore(name = "assistant_settings")

object PersonalityRepository {
    private val PERSONALITY = stringPreferencesKey("personality")
    private val LANGUAGE = stringPreferencesKey("language")
    private val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
    private val VOICE_NAME = stringPreferencesKey("voice_name")

    private fun value(
        context: Context,
        key: Preferences.Key<String>,
        prefsKey: String,
        default: String,
    ): Flow<String> = context.applicationContext.assistantDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { Fallbacks.string(it[key], NovaPreferences.getString(context, prefsKey, ""), default) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    fun personality(context: Context): Flow<Personality> =
        value(context, PERSONALITY, NovaPreferences.Keys.PERSONALITY, Personality.NORMAL.name)
            .map { Fallbacks.enum(it, Personality.NORMAL) }

    fun language(context: Context): Flow<LanguagePreference> =
        value(context, LANGUAGE, NovaPreferences.Keys.LANGUAGE, LanguagePreference.AUTO.name)
            .map { Fallbacks.enum(it, LanguagePreference.AUTO) }

    fun assistantName(context: Context): Flow<String> =
        value(context, ASSISTANT_NAME, NovaPreferences.Keys.ASSISTANT_NAME, AssistantBrand.NAME)

    fun voiceName(context: Context): Flow<String> =
        value(context, VOICE_NAME, NovaPreferences.Keys.VOICE_NAME, VoiceCatalog.DEFAULT)

    suspend fun getPersonality(context: Context): Personality = personality(context).first()
    suspend fun getLanguage(context: Context): LanguagePreference = language(context).first()
    suspend fun getAssistantName(context: Context): String = assistantName(context).first()
    suspend fun getVoiceName(context: Context): String = voiceName(context).first()

    suspend fun setPersonality(context: Context, value: Personality) =
        write(context, PERSONALITY, NovaPreferences.Keys.PERSONALITY, value.name)

    suspend fun setLanguage(context: Context, value: LanguagePreference) =
        write(context, LANGUAGE, NovaPreferences.Keys.LANGUAGE, value.name)

    suspend fun setAssistantName(context: Context, value: String) = write(
        context, ASSISTANT_NAME, NovaPreferences.Keys.ASSISTANT_NAME, Fallbacks.assistantName(value),
    )

    suspend fun setVoiceName(context: Context, value: String) =
        write(context, VOICE_NAME, NovaPreferences.Keys.VOICE_NAME, value)

    private suspend fun write(
        context: Context,
        key: Preferences.Key<String>,
        prefsKey: String,
        value: String,
    ) {
        context.applicationContext.assistantDataStore.edit { it[key] = value }
        NovaPreferences.putString(context, prefsKey, value)
        VoiceSessionManager.refreshInstructions(context.applicationContext)
    }
}
