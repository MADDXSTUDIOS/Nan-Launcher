package uk.phoenixsoftware.nanlauncher

import android.content.Context

/** Everything the family menu can change. */
class Prefs(c: Context) {
    private val p = c.getSharedPreferences("nanlauncher", Context.MODE_PRIVATE)

    var pin: String?
        get() = p.getString("pin", null)
        set(v) = p.edit().putString("pin", v).apply()

    /** 0 left, 1 right, 2 top left, 3 top right. */
    var homeSpot: Int
        get() = p.getInt("homeSpot", 0)
        set(v) = p.edit().putInt("homeSpot", v).apply()

    /** Unlocked from the family menu until someone locks it again. */
    var paused: Boolean
        get() = p.getBoolean("paused", false)
        set(v) = p.edit().putBoolean("paused", v).apply()

    fun on(key: String): Boolean = p.getBoolean(key, key != STACKED)
    fun set(key: String, v: Boolean) = p.edit().putBoolean(key, v).apply()

    companion object {
        const val NOTIFICATIONS = "blockNotifications"
        const val RECENTS = "blockRecents"
        const val APPS = "blockApps"
        const val SKIP_LOCK = "skipLock"
        const val POPUPS = "blockPopups"
        const val DIM = "dimNight"
        const val STACKED = "stacked"
    }
}
