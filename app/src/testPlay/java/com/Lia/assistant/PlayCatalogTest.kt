package com.Lia.assistant

import com.Lia.assistant.voice.LiaToolCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayCatalogTest {
    @Test fun onlyTheThreeSafeTools() {
        val declarations = LiaToolCatalog.declarations()
        val names = (0 until declarations.length()).map { declarations.getJSONObject(it).getString("name") }
        assertEquals(listOf("open_app", "call_contact", "message_contact"), names)
    }
}
