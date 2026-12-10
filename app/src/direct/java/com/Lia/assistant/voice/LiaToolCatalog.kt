package com.Lia.assistant.voice

import org.json.JSONArray

object LiaToolCatalog {
    fun declarations(): JSONArray = JSONArray(
        commonDeclarations() + listOf(
            functionDecl("read_screen", "Read the text currently visible on the screen."),
            functionDecl(
                "tap_text", "Tap the on-screen element with this label.",
                mapOf("text" to "Visible label"), listOf("text"),
            ),
            functionDecl(
                "type_text", "Type into the focused text field.",
                mapOf("text" to "Text to type"), listOf("text"),
            ),
            functionDecl(
                "scroll_screen", "Scroll the current screen.",
                mapOf("direction" to "up or down"), listOf("direction"),
            ),
            functionDecl("go_back", "Press the system Back button."),
            functionDecl("go_home", "Go to the home screen."),
        ),
    )
}
