package com.example.lynlauncher.desktop

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Optional accessibility service behind the native HOME and RECENTS dock buttons in desktop mode.
 * It never reads screen content or windows. It only runs the Android global action RECENTS when
 * the user taps the RECENTS button. Off unless the user turns it on in Android settings.
 */
class DesktopNavService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: DesktopNavService? = null

        /** True while Android has the service connected. */
        fun isConnected(): Boolean = instance != null

        /** Shows the Android recent apps screen. False when the service is off or Android refuses. */
        fun recents(): Boolean {
            val service = instance ?: return false
            return runCatching { service.performGlobalAction(GLOBAL_ACTION_RECENTS) }.getOrDefault(false)
        }
    }
}
