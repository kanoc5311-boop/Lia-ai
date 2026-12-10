package com.Lia.assistant.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.Lia.assistant.MainActivity
import com.Lia.assistant.data.ApiKeyStore
import com.Lia.assistant.data.LanguagePreference
import com.Lia.assistant.data.NovaAppState
import com.Lia.assistant.data.Personality
import com.Lia.assistant.data.ThemeMode
import com.Lia.assistant.ui.theme.LiaTheme
import com.Lia.assistant.ui.theme.Spacing
import com.Lia.assistant.voice.VoiceForegroundService
import com.Lia.assistant.voice.VoiceSessionManager

/** Temporary screen for exercising Parts 01-07 on a device. The real UI replaces it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestScreen() {
    val context = LocalContext.current
    val app = remember { NovaAppState(context) }
    val dark = when (app.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val active by VoiceSessionManager.isActive.collectAsStateWithLifecycle()
    val status by VoiceSessionManager.statusText.collectAsStateWithLifecycle()
    val error by VoiceSessionManager.lastError.collectAsStateWithLifecycle()
    val muted by VoiceSessionManager.muted.collectAsStateWithLifecycle()
    var key by remember { mutableStateOf("") }
    var hasKey by remember { mutableStateOf(ApiKeyStore.hasKey(context)) }

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { if (MainActivity.hasMic(context)) VoiceForegroundService.start(context) }

    LiaTheme(dark) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                Text("Lia AI test console", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text(if (hasKey) "Gemini API key (saved)" else "Gemini API key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = key.isNotBlank(),
                    onClick = {
                        ApiKeyStore.saveKey(context, key)
                        key = ""
                        hasKey = true
                    },
                ) { Text("Save key") }
                OutlinedTextField(
                    value = app.assistantName,
                    onValueChange = app::applyAssistantName,
                    label = { Text("Assistant name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    Personality.values().forEach {
                        FilterChip(
                            selected = app.personality == it,
                            onClick = { app.applyPersonality(it) },
                            label = { Text("${it.icon} ${it.displayName}") },
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    LanguagePreference.values().forEach {
                        FilterChip(
                            selected = app.language == it,
                            onClick = { app.applyLanguage(it) },
                            label = { Text(it.displayName) },
                        )
                    }
                }
                Button(
                    enabled = hasKey,
                    onClick = {
                        if (active) {
                            VoiceSessionManager.stop()
                        } else {
                            permissions.launch(MainActivity.voicePermissions())
                        }
                    },
                ) { Text(if (active) "Stop" else "Start talking") }
                if (active) {
                    OutlinedButton(onClick = VoiceSessionManager::toggleMute) {
                        Text(if (muted) "Unmute" else "Mute")
                    }
                }
                Text(status)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                AccessibilitySettingsRows()
            }
        }
    }
}
