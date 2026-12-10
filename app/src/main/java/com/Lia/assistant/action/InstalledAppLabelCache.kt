package com.Lia.assistant.action

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Process-wide map of lowercase app label to package name. */
object InstalledAppLabelCache {
    private const val TTL_MS = 15 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var labels: Map<String, String> = emptyMap()
    private var builtAt = 0L

    fun prewarm(context: Context) {
        val app = context.applicationContext
        scope.launch { runCatching { get(app) } }
    }

    suspend fun get(context: Context): Map<String, String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val now = SystemClock.elapsedRealtime()
            if (labels.isEmpty() || now - builtAt > TTL_MS) {
                val manager = context.packageManager
                val launchable = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                labels = manager.queryIntentActivities(launchable, 0).associate {
                    it.loadLabel(manager).toString().trim().lowercase() to it.activityInfo.packageName
                }
                builtAt = now
            }
            labels
        }
    }
}
