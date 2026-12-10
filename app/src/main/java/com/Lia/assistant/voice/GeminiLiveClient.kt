package com.Lia.assistant.voice

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject

/** One instance per connection. Never log server messages or the key (the URL contains it). */
class GeminiLiveClient(private val apiKey: String, private val listener: Listener) {

    interface Listener {
        fun onSetupComplete()
        fun onAudioChunk(bytes: ByteArray)
        fun onInputTranscript(text: String)
        fun onOutputTranscript(text: String)
        fun onToolCall(id: String, name: String, args: JSONObject)
        fun onTurnComplete()
        fun onInterrupted()
        fun onError(message: String)
        fun onClosed()
    }

    companion object {
        // gemini-3.1-flash-live-preview was retired on 17 November 2026.
        const val MODEL = "models/gemini-3.8-live"
        private const val WS_URL = "wss://generativelanguage.googleapis.com/ws/" +
            "google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"

        private val http: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .connectTimeout(20, TimeUnit.SECONDS)
                .pingInterval(20, TimeUnit.SECONDS)
                .build()
        }
    }

    private val deduplicator = ToolCallDeduplicator()
    @Volatile private var socket: WebSocket? = null
    @Volatile private var ready = false
    @Volatile private var closedByUs = false

    fun connect(systemInstruction: String, voiceName: String = "Aoede") {
        val request = Request.Builder().url("$WS_URL?key=$apiKey").build()
        socket = http.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val setup = LiveProtocol.setup(
                        MODEL, systemInstruction, voiceName, LiaToolCatalog.declarations(),
                    )
                    webSocket.send(setup.toString())
                }

                override fun onMessage(webSocket: WebSocket, text: String) = dispatch(text)

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) = dispatch(bytes.utf8())

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    ready = false
                    if (!closedByUs && code != 1000) listener.onError(safe("Server closed ($code): $reason"))
                    webSocket.close(1000, null)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    ready = false
                    if (!closedByUs) listener.onClosed()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    ready = false
                    if (!closedByUs) listener.onError(safe(t.message ?: "Connection failed"))
                }
            },
        )
    }

    fun sendAudio(pcmBytes: ByteArray) {
        if (ready) socket?.send(LiveProtocol.audioInput(pcmBytes).toString())
    }

    fun sendToolResponse(id: String, name: String, resultJson: JSONObject) {
        socket?.send(LiveProtocol.toolResponse(id, name, resultJson).toString())
    }

    fun disconnect() {
        closedByUs = true
        ready = false
        socket?.close(1000, null)
        socket = null
    }

    private fun dispatch(raw: String) {
        if (closedByUs) return
        for (event in LiveProtocol.parse(raw)) {
            when (event) {
                LiveProtocol.Event.SetupComplete -> {
                    ready = true
                    listener.onSetupComplete()
                }
                is LiveProtocol.Event.Audio -> listener.onAudioChunk(event.pcm)
                is LiveProtocol.Event.InputTranscript -> listener.onInputTranscript(event.text)
                is LiveProtocol.Event.OutputTranscript -> listener.onOutputTranscript(event.text)
                is LiveProtocol.Event.ToolCall ->
                    if (deduplicator.firstTime(event.id)) {
                        listener.onToolCall(event.id, event.name, event.args)
                    }
                LiveProtocol.Event.TurnComplete -> listener.onTurnComplete()
                LiveProtocol.Event.Interrupted -> listener.onInterrupted()
            }
        }
    }

    private fun safe(message: String) = message.replace(apiKey.ifEmpty { "\u0000" }, "***").take(200)
}
