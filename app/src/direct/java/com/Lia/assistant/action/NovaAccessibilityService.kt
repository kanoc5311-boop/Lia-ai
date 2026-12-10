package com.Lia.assistant.action

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class NovaAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
}
