package uk.phoenixsoftware.nanlauncher

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Android won't let a normal app shut the tablet down. The closest legal
 * route is an accessibility service performing the global power-dialog
 * action - the same menu as holding the physical power button.
 * Aaron enables this once in Settings > Accessibility during setup.
 */
class PowerService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* not watching anything */ }
    override fun onInterrupt() { /* nothing to interrupt */ }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        var instance: PowerService? = null
            private set

        /** Opens the system power menu. Returns false if not enabled yet. */
        fun showPowerMenu(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_POWER_DIALOG) ?: false
    }
}
