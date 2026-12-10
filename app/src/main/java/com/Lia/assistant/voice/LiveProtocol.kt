package com.Lia.assistant.voice

import java.util.Base64
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Wire format of the Live API, kept free of sockets so it can be unit tested. */
object LiveProtocol {
    sealed interface Event {
        object SetupComplete : Event
        class Audio(val pcm: ByteArray) : Event
        data class InputTranscript(val text: String) : Event
        data class OutputTranscript(val text: String) : Event
        class ToolCall(val id: String, val name: String, val args: JSONObject) : Event
        object TurnComplete : Event
        object Interrupted : Event
    }

    fun setup(model: String, instruction: String, voiceName: String, declarations: JSONArray): JSONObject {
        val generationConfig = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))
            .put(
                "speechConfig",
                JSONObject().put(
                    "voiceConfig",
                    JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voiceName)),
                ),
            )
        val setup = JSONObject()
            .put("model", model)
            .put("generationConfig", generationConfig)
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instruction))),
            )
            .put("inputAudioTranscription", JSONObject())
            .put("outputAudioTranscription", JSONObject())
        if (declarations.length() > 0) {
            setup.put("tools", JSONArray().put(JSONObject().put("functionDeclarations", declarations)))
        }
        return JSONObject().put("setup", setup)
    }

    fun audioInput(pcm: ByteArray): JSONObject = JSONObject().put(
        "realtimeInput",
        JSONObject().put(
            "audio",
            JSONObject()
                .put("mimeType", "audio/pcm;rate=16000")
                .put("data", Base64.getEncoder().encodeToString(pcm)),
        ),
    )

    fun toolResponse(id: String, name: String, result: JSONObject): JSONObject = JSONObject().put(
        "toolResponse",
        JSONObject().put(
            "functionResponses",
            JSONArray().put(JSONObject().put("id", id).put("name", name).put("response", result)),
        ),
    )

    /** Unknown messages (sessionResumptionUpdate, goAway, ...) produce no events. */
    fun parse(raw: String): List<Event> {
        val message = try {
            JSONObject(raw)
        } catch (e: JSONException) {
            return emptyList()
        }
        val events = mutableListOf<Event>()
        if (message.has("setupComplete")) events += Event.SetupComplete

        message.optJSONObject("toolCall")?.optJSONArray("functionCalls")?.let { calls ->
            for (i in 0 until calls.length()) {
                val call = calls.optJSONObject(i) ?: continue
                events += Event.ToolCall(
                    call.optString("id"),
                    call.optString("name"),
                    call.optJSONObject("args") ?: JSONObject(),
                )
            }
        }

        val content = message.optJSONObject("serverContent") ?: return events
        if (content.optBoolean("interrupted")) events += Event.Interrupted
        content.optJSONObject("inputTranscription")?.optString("text")
            ?.takeIf { it.isNotEmpty() }?.let { events += Event.InputTranscript(it) }
        content.optJSONObject("modelTurn")?.optJSONArray("parts")?.let { parts ->
            for (i in 0 until parts.length()) {
                val inline = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
                if (!inline.optString("mimeType").startsWith("audio/pcm")) continue
                val pcm = try {
                    Base64.getDecoder().decode(inline.optString("data"))
                } catch (e: IllegalArgumentException) {
                    continue
                }
                if (pcm.isNotEmpty()) events += Event.Audio(pcm)
            }
        }
        content.optJSONObject("outputTranscription")?.optString("text")
            ?.takeIf { it.isNotEmpty() }?.let { events += Event.OutputTranscript(it) }
        if (content.optBoolean("turnComplete")) events += Event.TurnComplete
        return events
    }
}
