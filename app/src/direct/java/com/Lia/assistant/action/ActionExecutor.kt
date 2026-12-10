package com.Lia.assistant.action

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object ActionExecutor {
    private val screenTools =
        setOf("read_screen", "tap_text", "type_text", "scroll_screen", "go_back", "go_home")

    suspend fun execute(context: Context, name: String, args: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            // With the accessibility service running, it may start activities from the background.
            val launchContext = NovaAccessibilityService.instance ?: context
            if (name in screenTools) {
                screen(context, name, args)
            } else {
                PhoneActions.execute(launchContext, name, args)
                    ?: JSONObject().put("result", "unavailable")
            }
        }

    private fun screen(context: Context, name: String, args: JSONObject): JSONObject {
        val service = NovaAccessibilityService.instance
        if (service == null || !NovaAccessibilityService.isEnabled(context)) {
            return result("accessibility_not_enabled")
        }
        return when (name) {
            "read_screen" -> result("ok").put("screen_text", service.readScreen())
            "tap_text" -> result(
                if (service.tapText(args.optString("text"))) "tapped" else "element_not_found",
            )
            "type_text" -> result(
                if (service.typeText(args.optString("text"))) "typed" else "no_focused_field",
            )
            "scroll_screen" -> {
                val forward = !args.optString("direction").equals("up", ignoreCase = true)
                result(if (service.scroll(forward)) "scrolled" else "nothing_scrollable")
            }
            "go_back" -> global(service, android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            else -> global(service, android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
        }
    }

    private fun global(service: NovaAccessibilityService, action: Int) =
        result(if (service.performGlobalAction(action)) "done" else "failed")

    private fun result(value: String) = JSONObject().put("result", value)
}
