package com.Lia.assistant.action

import android.content.Context
import org.json.JSONObject

object ActionExecutor {
    suspend fun execute(context: Context, name: String, args: JSONObject): JSONObject =
        JSONObject().put("result", "unavailable")
}
