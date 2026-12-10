package com.Lia.assistant.voice

import org.json.JSONObject

/** The Website Forge plugs in here. Until it does, the build_website tool is not declared. */
object ForgeEntry {
    @Volatile var launcher: ((JSONObject) -> Unit)? = null

    fun start(args: JSONObject): String {
        val launch = launcher ?: return "forge_unavailable"
        launch(args)
        return "forge_started"
    }
}
