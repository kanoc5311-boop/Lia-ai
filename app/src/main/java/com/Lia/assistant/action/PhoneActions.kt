package com.Lia.assistant.action

import android.content.Context
import org.json.JSONObject

/** The three actions that are safe in both flavors. Messages are only ever composed here. */
object PhoneActions {
    suspend fun execute(context: Context, name: String, args: JSONObject): JSONObject? = when (name) {
        "open_app" -> AppLauncher.launch(context, args.optString("app_name"))
        "call_contact" -> withContact(context, args) { number ->
            if (CommIntents.hasCallPermission(context)) {
                LaunchGate.status(LaunchGate.start(context, CommIntents.call(number)), "calling")
            } else {
                LaunchGate.status(
                    LaunchGate.start(context, CommIntents.dial(number)), "dialer_opened_no_permission",
                )
            }
        }
        "message_contact" -> withContact(context, args) { number ->
            val body = args.optString("message")
            val intent = if (args.optString("channel").equals("whatsapp", ignoreCase = true)) {
                CommIntents.whatsApp(context, number, body)
            } else {
                CommIntents.sms(number, body)
            }
            LaunchGate.status(LaunchGate.start(context, intent), "composer_opened")
        }
        else -> null
    }

    private suspend fun withContact(
        context: Context,
        args: JSONObject,
        action: (String) -> String,
    ): JSONObject = when (val found = ContactResolver.lookup(context, args.optString("contact"))) {
        is ContactResolver.Result.Found ->
            JSONObject().put("result", action(found.number)).put("contact", found.name)
        ContactResolver.Result.NoPermission -> JSONObject().put("result", "contacts_permission_needed")
        ContactResolver.Result.NotFound -> JSONObject().put("result", "contact_not_found")
    }
}
