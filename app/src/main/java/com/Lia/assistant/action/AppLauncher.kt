package com.Lia.assistant.action

import android.content.Context
import org.json.JSONObject

object AppLauncher {
    suspend fun findApp(context: Context, query: String): Pair<String, String>? {
        val labels = InstalledAppLabelCache.get(context)
        val label = AppMatcher.match(query, labels.keys) ?: return null
        return label to labels.getValue(label)
    }

    suspend fun launch(context: Context, query: String): JSONObject {
        val (label, packageName) = findApp(context, query)
            ?: return JSONObject().put("result", "app_not_found")
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return JSONObject().put("result", "app_not_found")
        val outcome = LaunchGate.start(context, intent)
        return JSONObject().put("result", LaunchGate.status(outcome, "opened")).put("app", label)
    }
}
