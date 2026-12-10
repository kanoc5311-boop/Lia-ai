package com.Lia.assistant.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.Lia.assistant.data.NovaPreferences.Keys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class Conversation(val id: String, val title: String, val preview: String)

/** Remember one instance at the navigation root. */
class NovaAppState(context: Context) {
    private val context = context.applicationContext
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var themeMode by mutableStateOf(Fallbacks.enum(read(Keys.THEME_MODE), ThemeMode.DARK))
        private set
    var reducedMotion by mutableStateOf(NovaPreferences.getBoolean(this.context, Keys.REDUCED_MOTION, false))
        private set
    var orbStyle by mutableStateOf(read(Keys.ORB_STYLE, "pearl"))
        private set
    var personality by mutableStateOf(Fallbacks.enum(read(Keys.PERSONALITY), Personality.NORMAL))
        private set
    var assistantName by mutableStateOf(Fallbacks.assistantName(read(Keys.ASSISTANT_NAME)))
        private set
    var userName by mutableStateOf(read(Keys.USER_NAME))
        private set
    var language by mutableStateOf(Fallbacks.enum(read(Keys.LANGUAGE), LanguagePreference.AUTO))
        private set
    var voiceName by mutableStateOf(read(Keys.VOICE_NAME, VoiceCatalog.DEFAULT))
        private set
    var speechSpeed by mutableStateOf(NovaPreferences.getFloat(this.context, Keys.SPEECH_SPEED, 1f))
        private set
    var voiceVolume by mutableStateOf(NovaPreferences.getFloat(this.context, Keys.VOICE_VOLUME, 1f))
        private set
    val conversations = mutableStateListOf<Conversation>()

    private fun read(key: String, default: String = "") = NovaPreferences.getString(context, key, default)

    fun applyThemeMode(value: ThemeMode) {
        themeMode = value
        NovaPreferences.putString(context, Keys.THEME_MODE, value.name)
    }

    fun applyReducedMotion(value: Boolean) {
        reducedMotion = value
        NovaPreferences.putBoolean(context, Keys.REDUCED_MOTION, value)
    }

    fun applyOrbStyle(value: String) {
        orbStyle = value
        NovaPreferences.putString(context, Keys.ORB_STYLE, value)
    }

    fun applyPersonality(value: Personality) {
        personality = value
        NovaPreferences.putString(context, Keys.PERSONALITY, value.name)
        io.launch { PersonalityRepository.setPersonality(context, value) }
    }

    /** The field keeps what is being typed; storage always receives a usable name. */
    fun applyAssistantName(value: String) {
        assistantName = value.take(24)
        val stored = Fallbacks.assistantName(value)
        NovaPreferences.putString(context, Keys.ASSISTANT_NAME, stored)
        io.launch { PersonalityRepository.setAssistantName(context, stored) }
    }

    fun applyUserName(value: String) {
        userName = value
        NovaPreferences.putString(context, Keys.USER_NAME, value)
    }

    fun applyLanguage(value: LanguagePreference) {
        language = value
        NovaPreferences.putString(context, Keys.LANGUAGE, value.name)
        io.launch { PersonalityRepository.setLanguage(context, value) }
    }

    fun applyVoiceName(value: String) {
        voiceName = value
        NovaPreferences.putString(context, Keys.VOICE_NAME, value)
        io.launch { PersonalityRepository.setVoiceName(context, value) }
    }

    fun applySpeechSpeed(value: Float) {
        speechSpeed = value
        NovaPreferences.putFloat(context, Keys.SPEECH_SPEED, value)
    }

    fun applyVoiceVolume(value: Float) {
        voiceVolume = value.coerceIn(0f, 1f)
        NovaPreferences.putFloat(context, Keys.VOICE_VOLUME, voiceVolume)
    }
}
