package uk.phoenixsoftware.nanlauncher

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.UserManager
import android.util.Log

class AdminReceiver : DeviceAdminReceiver()

/**
 * The real lock-down. Only does anything once this app is the device owner:
 *   adb shell dpm set-device-owner uk.phoenixsoftware.nanlauncher/.AdminReceiver
 * Until then the launcher works as an ordinary Home app.
 */
class Kiosk(private val c: Context) {
    private val dpm = c.getSystemService(DevicePolicyManager::class.java)
    private val am = c.getSystemService(ActivityManager::class.java)
    private val admin = ComponentName(c, AdminReceiver::class.java)
    private val prefs = Prefs(c)

    val isOwner: Boolean get() = dpm.isDeviceOwnerApp(c.packageName)
    private val isLocked: Boolean get() = am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE

    fun apply(a: Activity) {
        if (!isOwner) return
        attempt("policies") {
            if (prefs.paused) { release(); return@attempt }

            val home = IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addCategory(Intent.CATEGORY_DEFAULT)
            }
            dpm.clearPackagePersistentPreferredActivities(admin, c.packageName)
            dpm.addPersistentPreferredActivity(admin, home, ComponentName(c, MainActivity::class.java))
            dpm.setKeyguardDisabled(admin, prefs.on(Prefs.SKIP_LOCK))
            popups(prefs.on(Prefs.POPUPS))

            if (!prefs.on(Prefs.APPS)) { unlock(); return@attempt }
            dpm.setLockTaskPackages(admin, arrayOf(c.packageName) + TvApp.all.map { it.pkg })
            if (Build.VERSION.SDK_INT >= 28) {
                var f = DevicePolicyManager.LOCK_TASK_FEATURE_HOME
                if (!prefs.on(Prefs.NOTIFICATIONS)) f = f or DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS
                if (!prefs.on(Prefs.RECENTS)) f = f or DevicePolicyManager.LOCK_TASK_FEATURE_OVERVIEW
                dpm.setLockTaskFeatures(admin, f)
            }
            if (!isLocked) a.startLockTask()
        }
    }

    /**
     * Lets every app through for one trip to Settings, without leaving the lock.
     * apply() tightens it again, and Android then closes anything not allowed.
     */
    fun loosen() {
        if (!isOwner || !isLocked) return
        attempt("loosen") {
            val everything = c.packageManager.getInstalledPackages(0).map { it.packageName }
            dpm.setLockTaskPackages(admin, everything.toTypedArray())
            if (Build.VERSION.SDK_INT >= 28) dpm.setLockTaskFeatures(
                admin,
                DevicePolicyManager.LOCK_TASK_FEATURE_HOME or DevicePolicyManager.LOCK_TASK_FEATURE_OVERVIEW or
                    DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS or DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO or
                    DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS,
            )
        }
    }

    /**
     * Allowing nothing ends the lock for every task at once. stopLockTask() only lets go of one,
     * and the tablet can stay locked. Android closes and reopens the launcher as it happens.
     */
    private fun unlock() {
        if (isLocked) attempt("unlock") { dpm.setLockTaskPackages(admin, emptyArray()) }
    }

    /** Undoes the everyday restrictions but stays device owner, so it can be locked again later. */
    fun release() {
        if (!isOwner) return
        unlock()
        attempt("release") {
            dpm.clearPackagePersistentPreferredActivities(admin, c.packageName)
            dpm.setKeyguardDisabled(admin, false)
            popups(false)
        }
    }

    /** Gives up device owner for good, so the app can be updated from scratch or uninstalled. */
    @Suppress("DEPRECATION")
    fun removeForGood() {
        if (!isOwner) return
        release()
        attempt("remove") { dpm.clearDeviceOwnerApp(c.packageName) }
    }

    fun screenOff(): Boolean = isOwner && attempt("screen off") { dpm.lockNow() }

    fun restart(): Boolean = isOwner && attempt("restart") { dpm.reboot(admin) }

    private fun popups(block: Boolean) {
        val names = mutableListOf(UserManager.DISALLOW_CREATE_WINDOWS)
        if (Build.VERSION.SDK_INT >= 28) names += UserManager.DISALLOW_SYSTEM_ERROR_DIALOGS
        for (n in names) if (block) dpm.addUserRestriction(admin, n) else dpm.clearUserRestriction(admin, n)
    }

    private fun attempt(what: String, f: () -> Unit): Boolean = try {
        f(); true
    } catch (e: Exception) {
        Log.w("NanLauncher", "Lock: $what failed", e)
        false
    }
}
