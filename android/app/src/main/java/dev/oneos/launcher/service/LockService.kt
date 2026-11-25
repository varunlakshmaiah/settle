package dev.oneos.launcher.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * R-10: presses Android's own lock when the resting screen is tapped twice. Android lets nothing but an
 * accessibility service or a device owner do that. Its settings (res/xml/lock_service.xml) ask for no
 * events and no window content, so it is told nothing and can read nothing.
 */
class LockService : AccessibilityService() {

    override fun onServiceConnected() { connected = this }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        connected = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var connected: LockService? = null

        val allowed: Boolean get() = connected != null

        /** False when the user has not allowed the service. */
        fun lock(): Boolean = connected?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
    }
}
