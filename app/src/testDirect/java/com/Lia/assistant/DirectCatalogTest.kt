package com.Lia.assistant

import com.Lia.assistant.voice.LiaToolCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class DirectCatalogTest {
    @Test fun phoneAndScreenTools() {
        val declarations = LiaToolCatalog.declarations()
        val names = (0 until declarations.length()).map { declarations.getJSONObject(it).getString("name") }
        assertEquals(
            listOf(
                "open_app", "call_contact", "message_contact", "read_screen", "tap_text",
                "type_text", "scroll_screen", "go_back", "go_home",
            ),
            names,
        )
    }
}
