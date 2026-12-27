package uk.phoenixsoftware.nanlauncher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

/**
 * Two jobs: the floating Home button over the TV apps, and switching the
 * screen off. Switched on once in Settings > Accessibility.
 * It only looks at which app is open, never at what's on the screen.
 */
class PowerService : AccessibilityService() {
    private var bubble: View? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (!MainActivity.showing && TvApp.all.any { it.pkg == pkg }) showHome()
    }

    override fun onInterrupt() { /* nothing to interrupt */ }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onDestroy() {
        hideHome()
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun showHome() {
        if (bubble != null) return
        val ui = Ui(this)
        val v = ui.column(Gravity.CENTER).apply {
            background = ui.box(Ui.NAVY, 40, Color.WHITE, 5)
            contentDescription = "Home"
            addView(ui.icon(R.drawable.ic_home, 76))
            addView(ui.text("Home", 40, bold = true))
            setOnClickListener { goHome() }
        }
        val spot = Prefs(this).homeSpot
        val lp = WindowManager.LayoutParams(
            ui.px(168), ui.px(168),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = (if (spot % 2 == 0) Gravity.LEFT else Gravity.RIGHT) or
                (if (spot < 2) Gravity.CENTER_VERTICAL else Gravity.TOP)
            x = ui.px(24)
            if (spot >= 2) y = ui.px(24)
        }
        try {
            getSystemService(WindowManager::class.java).addView(v, lp)
            bubble = v
        } catch (e: Exception) {
            Log.w("NanLauncher", "Could not show the Home button", e)
        }
    }

    fun hideHome() {
        val v = bubble ?: return
        bubble = null
        try {
            getSystemService(WindowManager::class.java).removeView(v)
        } catch (e: Exception) {
            Log.w("NanLauncher", "Could not hide the Home button", e)
        }
    }

    private fun goHome() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun screenOff(): Boolean =
        Build.VERSION.SDK_INT >= 28 && performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)

    fun powerMenu(): Boolean = performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)

    companion object {
        var instance: PowerService? = null
            private set
    }
}
