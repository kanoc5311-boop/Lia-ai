package com.Lia.assistant.voice

import org.json.JSONArray
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveProtocolTest {
    @Test fun setupHasNoActivityDetectionOverride() {
        val setup = LiveProtocol.setup("models/x", "be kind", "Aoede", JSONArray()).getJSONObject("setup")
        assertFalse(setup.has("realtimeInputConfig"))
        assertTrue(setup.has("inputAudioTranscription"))
        assertEquals(
            "AUDIO",
            setup.getJSONObject("generationConfig").getJSONArray("responseModalities").getString(0),
        )
    }

    @Test fun parsesAudioToolCallAndTurnEnd() {
        val audio = LiveProtocol.parse(
            """{"serverContent":{"modelTurn":{"parts":[{"inlineData":{"mimeType":"audio/pcm;rate=24000","data":"AQID"}}]},"turnComplete":true}}""",
        )
        assertArrayEquals(byteArrayOf(1, 2, 3), (audio[0] as LiveProtocol.Event.Audio).pcm)
        assertEquals(LiveProtocol.Event.TurnComplete, audio[1])

        val call = LiveProtocol.parse(
            """{"toolCall":{"functionCalls":[{"id":"1","name":"open_app","args":{"app_name":"YouTube"}}]}}""",
        ).single() as LiveProtocol.Event.ToolCall
        assertEquals("YouTube", call.args.getString("app_name"))
    }

    @Test fun ignoresUnknownAndMalformedMessages() {
        assertTrue(LiveProtocol.parse("""{"goAway":{}}""").isEmpty())
        assertTrue(LiveProtocol.parse("not json").isEmpty())
    }
}
