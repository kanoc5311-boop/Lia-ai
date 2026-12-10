package com.Lia.assistant.action

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Android 10+ silently drops activity starts from the background, even with a foreground service.
 * Report that instead of telling the model something opened when it did not.
 */
object LaunchGate {
    enum class Outcome { STARTED, BLOCKED_IN_BACKGROUND, FAILED }

    private fun appVisible(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    /** Overlay permission or an accessibility service (direct build only) lifts the restriction. */
    fun start(context: Context, intent: Intent): Outcome {
        val exempt = context is AccessibilityService || Settings.canDrawOverlays(context)
        if (!exempt && !appVisible()) return Outcome.BLOCKED_IN_BACKGROUND
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            Outcome.STARTED
        } catch (e: ActivityNotFoundException) {
            Outcome.FAILED
        } catch (e: SecurityException) {
            Outcome.FAILED
        }
    }

    fun status(outcome: Outcome, success: String): String = when (outcome) {
        Outcome.STARTED -> success
        Outcome.BLOCKED_IN_BACKGROUND -> "blocked_open_the_assistant_app_first"
        Outcome.FAILED -> "failed"
    }
}
