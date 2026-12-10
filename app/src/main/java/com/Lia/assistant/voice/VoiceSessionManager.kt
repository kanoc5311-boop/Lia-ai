package com.Lia.assistant.voice

import android.content.Context
import android.os.SystemClock
import com.Lia.assistant.action.ActionExecutor
import com.Lia.assistant.action.InstalledAppLabelCache
import com.Lia.assistant.data.ApiKeyStore
import com.Lia.assistant.data.LanguagePreference
import com.Lia.assistant.data.NovaPreferences
import com.Lia.assistant.data.Personality
import com.Lia.assistant.data.PersonalityRepository
import com.Lia.assistant.data.VoiceCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

enum class NovaOrbState { IDLE, LISTENING, THINKING, SPEAKING, CONNECTING, ERROR }

/** Owns the live conversation, independently of any screen. */
@OptIn(ExperimentalCoroutinesApi::class)
object VoiceSessionManager {
    private const val RECONNECT_DELAY_MS = 1_200L
    private const val MAX_RECONNECTS = 5
    private const val STABLE_AFTER_MS = 30_000L
    private const val PLAYBACK_SILENCE_MS = 300L

    private val _state = MutableStateFlow(NovaOrbState.IDLE)
    private val _amplitude = MutableStateFlow(0f)
    private val _muted = MutableStateFlow(false)
    private val _statusText = MutableStateFlow("")
    private val _isActive = MutableStateFlow(false)
    private val _lastError = MutableStateFlow<String?>(null)
    private val _currentPersonality = MutableStateFlow(Personality.NORMAL)
    private val _currentLanguage = MutableStateFlow(LanguagePreference.AUTO)
    private val _detectedLanguage = MutableStateFlow(DetectedLanguage.UNKNOWN)
    private val _vadActive = MutableStateFlow(false)

    val state: StateFlow<NovaOrbState> = _state.asStateFlow()
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()
    val muted: StateFlow<Boolean> = _muted.asStateFlow()
    val statusText: StateFlow<String> = _statusText.asStateFlow()
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()
    val lastError: StateFlow<String?> = _lastError.asStateFlow()
    val currentPersonality: StateFlow<Personality> = _currentPersonality.asStateFlow()
    val currentLanguage: StateFlow<LanguagePreference> = _currentLanguage.asStateFlow()
    val detectedLanguage: StateFlow<DetectedLanguage> = _detectedLanguage.asStateFlow()
    val vadActive: StateFlow<Boolean> = _vadActive.asStateFlow()

    val latency = VoiceLatencyTracker { SystemClock.elapsedRealtime() }
    private val memory = ConversationMemory()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // All socket callbacks are handled here, one at a time and in order.
    private val session = Dispatchers.IO.limitedParallelism(1)
    // Never cancelled: audio must be released even if another stop follows at once.
    private val cleanup = CoroutineScope(Dispatchers.IO)
    private val connectMutex = Mutex()
    private val lock = Any()

    @Volatile private var sessionEpoch = 0
    @Volatile private var client: GeminiLiveClient? = null
    @Volatile private var audio: LiveAudioIO? = null
    @Volatile private var headset = false
    private var reconnectJob: Job? = null
    private var playbackWatchdog: Job? = null
    private var reconnectAttempts = 0
    private var connectedAt = 0L
    private var speaking = false
    private var micStarted = false

    fun start(context: Context) {
        val app = context.applicationContext
        synchronized(lock) {
            if (_isActive.value) return
            _isActive.value = true
            _state.value = NovaOrbState.CONNECTING
            _statusText.value = "Connecting…"
            _lastError.value = null
            _muted.value = false
            _detectedLanguage.value = DetectedLanguage.UNKNOWN
            memory.clear()
            latency.reset()
            reconnectAttempts = 0
            connectedAt = 0L
            speaking = false
            micStarted = false
            EchoGuard.reset()
            InstalledAppLabelCache.prewarm(app)
            audio = LiveAudioIO(app)
            scope.launch { connectMutex.withLock { connectSession(app, isResuming = false) } }
        }
    }

    private suspend fun connectSession(context: Context, isResuming: Boolean) {
        if (!_isActive.value) return
        val epoch = synchronized(lock) { ++sessionEpoch }
        client?.disconnect()
        client = null
        endPlayback(flush = true)
        _state.value = NovaOrbState.CONNECTING
        _statusText.value = if (isResuming) "Reconnecting…" else "Connecting…"

        val key = ApiKeyStore.getKey(context)
        if (key.isBlank()) {
            fail("Add your Gemini API key in Settings")
            return
        }
        val personality = PersonalityRepository.getPersonality(context)
        val language = PersonalityRepository.getLanguage(context)
        val name = PersonalityRepository.getAssistantName(context)
        val voice = VoiceCatalog.geminiVoice(PersonalityRepository.getVoiceName(context))
        _currentPersonality.value = personality
        _currentLanguage.value = language
        val prompt = PersonalityPromptBuilder.build(
            personality, language, _detectedLanguage.value,
            if (isResuming) memory.recap() else null, name,
        )
        audio?.setVolume(NovaPreferences.getFloat(context, NovaPreferences.Keys.VOICE_VOLUME, 1f))

        synchronized(lock) {
            if (epoch != sessionEpoch || !_isActive.value) return
            client = GeminiLiveClient(key, SessionListener(context, epoch))
                .also { it.connect(prompt, voice) }
        }
    }

    private class SessionListener(private val context: Context, private val epoch: Int) :
        GeminiLiveClient.Listener {

        private fun onSession(block: () -> Unit) {
            scope.launch(session) { if (epoch == sessionEpoch && _isActive.value) block() }
        }

        override fun onSetupComplete() = onSession {
            connectedAt = SystemClock.elapsedRealtime()
            _lastError.value = null
            setListening()
            startMicOnce()
        }

        override fun onAudioChunk(bytes: ByteArray) = onSession { handleAudio(bytes) }

        override fun onInputTranscript(text: String) = onSession {
            latency.mark(VoiceLatencyTracker.Mark.INPUT_TRANSCRIPT)
            memory.add(ConversationMemory.Role.USER, text)
            val detected = LanguageDetector.detect(text)
            if (detected != DetectedLanguage.UNKNOWN) _detectedLanguage.value = detected
        }

        override fun onOutputTranscript(text: String) = onSession {
            memory.add(ConversationMemory.Role.ASSISTANT, text)
        }

        override fun onToolCall(id: String, name: String, args: JSONObject) = onSession {
            handleTool(context, epoch, id, name, args)
        }

        override fun onTurnComplete() = onSession {
            latency.mark(VoiceLatencyTracker.Mark.TURN_COMPLETE)
            latency.newTurn()
            memory.endTurn()
            // The speaker is usually still playing, so end the turn when the audio has drained.
            if (speaking) armPlaybackWatchdog(PLAYBACK_SILENCE_MS) else setListening()
        }

        override fun onInterrupted() = onSession {
            latency.newTurn()
            memory.endTurn()
            endPlayback(flush = true)
            setListening()
        }

        override fun onError(message: String) = onSession {
            _lastError.value = message
            scheduleReconnect(context, epoch)
        }

        override fun onClosed() = onSession { scheduleReconnect(context, epoch) }
    }

    private fun handleAudio(bytes: ByteArray) {
        val io = audio ?: return
        if (!speaking) {
            speaking = true
            headset = io.isHeadsetOutput()
            latency.mark(VoiceLatencyTracker.Mark.FIRST_AUDIO)
            EchoGuard.notifyPlaybackStarted()
        }
        _amplitude.value = io.playChunk(bytes)
        _state.value = NovaOrbState.SPEAKING
        _statusText.value = "Speaking"
        armPlaybackWatchdog(PLAYBACK_SILENCE_MS)
    }

    private fun armPlaybackWatchdog(silenceMs: Long) {
        playbackWatchdog?.cancel()
        val wait = (audio?.pendingPlaybackMs() ?: 0L) + silenceMs
        playbackWatchdog = scope.launch(session) {
            delay(wait)
            endPlayback(flush = false)
            setListening()
        }
    }

    private fun endPlayback(flush: Boolean) {
        playbackWatchdog?.cancel()
        if (flush) audio?.flushPlayback()
        if (speaking) {
            speaking = false
            EchoGuard.notifyPlaybackStopped()
        }
    }

    private fun setListening() {
        _state.value = NovaOrbState.LISTENING
        _statusText.value = if (_muted.value) "Muted" else "Listening"
        _amplitude.value = 0f
    }

    private fun startMicOnce() {
        if (micStarted) return
        micStarted = audio?.startMic(
            onMicChunk = { chunk ->
                // On loudspeaker the echo guard mutes us; with headphones the user can barge in.
                if (!_muted.value && (headset || !EchoGuard.isMicMuted())) client?.sendAudio(chunk)
            },
            onMicAmplitude = { level ->
                if (_state.value == NovaOrbState.LISTENING) {
                    _amplitude.value = if (_muted.value) 0f else level
                    _vadActive.value = !_muted.value && level > 0.02f
                } else {
                    _vadActive.value = false
                }
            },
        ) == true
        if (!micStarted) fail("Microphone unavailable. Check the mic permission.")
    }

    private fun handleTool(context: Context, epoch: Int, id: String, name: String, args: JSONObject) {
        val target = client ?: return
        if (name == "build_website") {
            target.sendToolResponse(id, name, JSONObject().put("result", ForgeEntry.start(args)))
            return
        }
        _state.value = NovaOrbState.THINKING
        _statusText.value = "Working…"
        scope.launch {
            val result = try {
                ActionExecutor.execute(context, name, args)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                JSONObject().put("result", "failed")
            }
            if (epoch == sessionEpoch) {
                target.sendToolResponse(id, name, result)
                scope.launch(session) { if (!speaking && epoch == sessionEpoch) setListening() }
            }
        }
    }

    private fun scheduleReconnect(context: Context, epoch: Int) {
        synchronized(lock) {
            if (!_isActive.value || epoch != sessionEpoch || reconnectJob?.isActive == true) return
            // A connection that stayed up was healthy: start counting again.
            if (connectedAt != 0L && SystemClock.elapsedRealtime() - connectedAt > STABLE_AFTER_MS) {
                reconnectAttempts = 0
            }
            connectedAt = 0L
            endPlayback(flush = true)
            if (reconnectAttempts >= MAX_RECONNECTS) {
                _state.value = NovaOrbState.ERROR
                _statusText.value = "Connection lost - tap Stop and reopen Voice Mode"
                _lastError.value = _statusText.value
                return
            }
            reconnectAttempts++
            latency.reconnected()
            _state.value = NovaOrbState.CONNECTING
            _statusText.value = "Reconnecting…"
            reconnectJob = scope.launch {
                delay(RECONNECT_DELAY_MS)
                connectMutex.withLock {
                    // Cleared first, so a failure of the new socket can schedule another attempt.
                    synchronized(lock) { reconnectJob = null }
                    connectSession(context, isResuming = true)
                }
            }
        }
    }

    /** Live cannot change the system instruction mid-session, so reconnect with a recap. */
    fun refreshInstructions(context: Context) {
        if (!_isActive.value) return
        val app = context.applicationContext
        scope.launch { connectMutex.withLock { connectSession(app, isResuming = true) } }
    }

    fun toggleMute() {
        _muted.value = !_muted.value
        if (_state.value == NovaOrbState.LISTENING) {
            _statusText.value = if (_muted.value) "Muted" else "Listening"
            _amplitude.value = 0f
        }
    }

    fun stop() {
        synchronized(lock) {
            if (!_isActive.value) return
            shutDown()
            _state.value = NovaOrbState.IDLE
            _statusText.value = ""
        }
    }

    private fun fail(message: String) {
        synchronized(lock) {
            shutDown()
            _state.value = NovaOrbState.ERROR
            _statusText.value = message
            _lastError.value = message
        }
    }

    private fun shutDown() {
        _isActive.value = false
        sessionEpoch++
        scope.coroutineContext.cancelChildren()
        reconnectJob = null
        playbackWatchdog = null
        client?.disconnect()
        client = null
        val old = audio
        audio = null
        // Releasing joins audio threads, so keep it off the caller (often the main thread).
        cleanup.launch { old?.release() }
        speaking = false
        EchoGuard.reset()
        memory.clear()
        _amplitude.value = 0f
        _vadActive.value = false
        _muted.value = false
    }
}
