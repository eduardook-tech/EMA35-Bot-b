package com.emabot.ema35

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class BotAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* Sin acciones automáticas en Alpha. */ }
    override fun onInterrupt() { stopRequested = true }
    companion object { @Volatile var stopRequested: Boolean = true }
}
