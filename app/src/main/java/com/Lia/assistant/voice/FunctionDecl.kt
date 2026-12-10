package com.Lia.assistant.voice

import org.json.JSONArray
import org.json.JSONObject

/** A Gemini function declaration whose parameters are all strings. */
fun functionDecl(
    name: String,
    description: String,
    params: Map<String, String> = emptyMap(),
    required: List<String> = emptyList(),
): JSONObject {
    val declaration = JSONObject()
        .put("name", name)
        .put("description", description)
        // Gemini 3.8 Live defaults to non-blocking calls; wait for the real result instead.
        .put("behavior", "BLOCKING")
    if (params.isNotEmpty()) {
        val properties = JSONObject()
        params.forEach { (key, text) ->
            properties.put(key, JSONObject().put("type", "STRING").put("description", text))
        }
        declaration.put(
            "parameters",
            JSONObject()
                .put("type", "OBJECT")
                .put("properties", properties)
                .put("required", JSONArray(required)),
        )
    }
    return declaration
}
