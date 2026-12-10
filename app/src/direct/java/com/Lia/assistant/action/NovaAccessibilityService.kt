package com.Lia.assistant.action

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class NovaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    /** Visible text, top to bottom. Password fields are never included. */
    fun readScreen(): String {
        val lines = LinkedHashSet<String>()
        walk(rootInActiveWindow) { node ->
            if (!node.isPassword && node.isVisibleToUser) {
                (node.text ?: node.contentDescription)?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() }?.let(lines::add)
            }
            false
        }
        return lines.joinToString("\n").take(MAX_SCREEN_CHARS)
    }

    /** Prefers an exact label over a partial one. */
    fun tapText(text: String): Boolean {
        if (text.isBlank()) return false
        var partial: AccessibilityNodeInfo? = null
        val exact = walk(rootInActiveWindow) { node ->
            val label = (node.text ?: node.contentDescription)?.toString()?.trim()
            if (label == null || !node.isVisibleToUser) return@walk false
            if (partial == null && label.contains(text, ignoreCase = true)) partial = node
            label.equals(text, ignoreCase = true)
        }
        var target = exact ?: partial
        while (target != null && !target.isClickable) target = target.parent
        return target?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
    }

    fun typeText(text: String): Boolean {
        val field = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (field == null || !field.isEditable || field.isPassword) return false
        val arguments = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    fun scroll(forward: Boolean): Boolean {
        val action = if (forward) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        return walk(rootInActiveWindow) { it.isScrollable && it.performAction(action) } != null
    }

    /** Depth-first search; returns the first node for which [found] is true. */
    private fun walk(
        node: AccessibilityNodeInfo?,
        found: (AccessibilityNodeInfo) -> Boolean,
    ): AccessibilityNodeInfo? {
        if (node == null) return null
        if (found(node)) return node
        for (i in 0 until node.childCount) walk(node.getChild(i), found)?.let { return it }
        return null
    }

    companion object {
        private const val MAX_SCREEN_CHARS = 4000

        @Volatile var instance: NovaAccessibilityService? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val mine = ComponentName(context, NovaAccessibilityService::class.java)
            val enabled = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == mine }
        }
    }
}
