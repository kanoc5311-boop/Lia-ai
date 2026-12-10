package com.Lia.assistant.action

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object ActionExecutor {
    suspend fun execute(context: Context, name: String, args: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            PhoneActions.execute(context, name, args) ?: JSONObject().put("result", "unavailable")
        }
}
