package com.Lia.assistant.voice

object LiaCapabilityPrompts {
    fun toolInstruction(name: String): String =
        "$name can open apps, call contacts and open a prefilled SMS or WhatsApp message that the " +
            "user sends themselves. $name cannot read or control the screen and cannot post to " +
            "social apps; say so plainly if asked. Report tool results truthfully."
}
