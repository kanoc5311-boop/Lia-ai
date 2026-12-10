package com.Lia.assistant.voice

import org.json.JSONObject

fun commonDeclarations(): List<JSONObject> = listOf(
    functionDecl(
        "open_app", "Open an installed app by its name.",
        mapOf("app_name" to "App name as shown on the phone"), listOf("app_name"),
    ),
    functionDecl(
        "call_contact", "Call a contact or phone number.",
        mapOf("contact" to "Contact name or phone number"), listOf("contact"),
    ),
    functionDecl(
        "message_contact",
        "Open a prefilled SMS or WhatsApp message. The user presses Send.",
        mapOf(
            "contact" to "Contact name or phone number",
            "message" to "Message text",
            "channel" to "sms or whatsapp",
        ),
        listOf("contact", "message"),
    ),
)
