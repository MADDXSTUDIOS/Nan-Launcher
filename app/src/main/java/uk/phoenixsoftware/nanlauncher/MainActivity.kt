package uk.phoenixsoftware.nanlauncher

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class TvApp(val label: String, val pkg: String, val fill: Int, val ink: Int, val icon: Int) {
    companion object {
        val all = listOf(
            TvApp("Sky Go", "com.bskyb.skygo", Ui.BLUE, Color.WHITE, R.drawable.ic_play_white),
            TvApp("ITVX", "air.ITVMobilePlayer", Ui.YELLOW, Ui.INK, R.drawable.ic_play_dark),
        )
    }
}

/**
 * The Nan Launcher by Phoenix Software.
 * Two big buttons: Sky Go or ITVX. Everything else is behind the padlock:
 * hold it for three seconds, then enter the PIN.
 */
class MainActivity : Activity() {
    private enum class Screen { HOME, TURN_OFF, PIN, FAMILY }

    private lateinit var ui: Ui
    private lateinit var prefs: Prefs
    private lateinit var kiosk: Kiosk
    private lateinit var wifi: Wifi
    private val handler = Handler(Looper.getMainLooper())
    private var screen = Screen.HOME

    private var clock: TextView? = null
    private var day: TextView? = null
    private var date: TextView? = null
    private var hint: TextView? = null

    private var choosingPin = false
    private var firstPin: String? = null
    private var typed = ""
    private var wrongTries = 0
    private var pinBlockedUntil = 0L

    private val relock = Runnable { if (showing) kiosk.apply(this) }

    private val tick = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = refreshTime()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        ui = Ui(this)
        prefs = Prefs(this)
        kiosk = Kiosk(this)
        wifi = Wifi(this) { if (screen == Screen.HOME) render() }
        wifi.start()
        render()
    }

    override fun onDestroy() {
        wifi.stop()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(tick, IntentFilter(Intent.ACTION_TIME_TICK).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        })
    }

    override fun onStop() {
        unregisterReceiver(tick)
        if (screen != Screen.HOME) go(Screen.HOME) // never leave the family menu open behind an app
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        showing = true
        PowerService.instance?.hideHome()
        handler.removeCallbacks(relock)
        kiosk.apply(this)
        if (prefs.paused && leaving) {
            leaving = false
            handler.postDelayed({ startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }, 500)
        }
        render()
    }

    /** Home was pressed while already here: drop back to the two buttons. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (screen != Screen.HOME) go(Screen.HOME)
    }

    override fun onPause() {
        showing = false
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        Ui.fullScreen(this)
    }

    // Back never leaves: this is Home, there's nowhere to go back to.
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (screen != Screen.HOME) go(Screen.HOME) }

    private fun go(s: Screen) {
        screen = s
        render()
    }

    private fun render() {
        clock = null; day = null; date = null; hint = null
        val content = when (screen) {
            Screen.HOME -> if (wifi.blocked()) wifiNeeded() else home()
            Screen.TURN_OFF -> turnOff()
            Screen.PIN -> pinPad()
            Screen.FAMILY -> family()
        }
        content.setBackgroundColor(Ui.NAVY)
        setContentView(content)
        refreshTime()
    }

    // ---- Home ----

    private fun home(): View {
        val stacked = prefs.on(Prefs.STACKED)
        val root = page(36, 40)
        root.addView(header(), ui.lp(Ui.MATCH, 124, b = 28))

        val tiles = if (stacked) ui.column() else ui.row()
        TvApp.all.forEachIndexed { i, app ->
            val gap = if (i == 0) 0 else 32
            tiles.addView(
                tile(app, stacked),
                if (stacked) ui.lp(Ui.MATCH, 0, 1f, t = gap) else ui.lp(0, Ui.MATCH, 1f, l = gap),
            )
        }
        root.addView(tiles, ui.lp(Ui.MATCH, 0, 1f))

        root.addView(ui.row().apply {
            hint = ui.text("Tap what you want to watch", 36, Color.parseColor("#E3EAF8"))
            addView(hint, ui.lp(0, Ui.WRAP, 1f))
            addView(ui.row(Gravity.CENTER).apply {
                background = ui.box(Ui.RED, 48, Ui.PINK)
                setPadding(ui.px(40), 0, ui.px(40), 0)
                contentDescription = "Turn off"
                addView(ui.icon(R.drawable.ic_power, 42))
                addView(ui.text("Turn off", 38, bold = true), ui.lp(Ui.WRAP, Ui.WRAP, l = 20))
                setOnClickListener { go(Screen.TURN_OFF) }
            }, ui.lp(Ui.WRAP, 96))
        }, ui.lp(Ui.MATCH, 96, t = 28))
        return root
    }

    private fun header() = ui.row().apply {
        clock = ui.text("", 112, bold = true)
        day = ui.text("", 44, bold = true)
        date = ui.text("", 36, Ui.SOFT)
        addView(clock)
        addView(ui.column().apply {
            addView(day)
            addView(date, ui.lp(Ui.WRAP, Ui.WRAP, t = 6))
        }, ui.lp(0, Ui.WRAP, 1f, l = 36))
        addView(padlock(), ui.lp(80, 80).apply { gravity = Gravity.TOP })
    }

    private fun tile(app: TvApp, stacked: Boolean) = (if (stacked) ui.row(Gravity.CENTER) else ui.column(Gravity.CENTER)).apply {
        background = ui.box(app.fill, 40)
        contentDescription = app.label
        addView(ui.icon(app.icon, 132))
        addView(
            ui.text(app.label, 104, app.ink, bold = true),
            if (stacked) ui.lp(Ui.WRAP, Ui.WRAP, l = 48) else ui.lp(Ui.WRAP, Ui.WRAP, t = 28),
        )
        setOnClickListener { launch(app) }
    }

    /** Needs a three second hold, so a stray tap does nothing. */
    @SuppressLint("ClickableViewAccessibility")
    private fun padlock() = ui.row(Gravity.CENTER).apply {
        contentDescription = "Family menu, hold for three seconds"
        addView(ui.icon(R.drawable.ic_lock, 34))
        val open = Runnable { openPin(choosing = prefs.pin == null) }
        setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> handler.postDelayed(open, 3000)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> handler.removeCallbacks(open)
            }
            true
        }
    }

    private fun refreshTime() {
        val now = Date()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val part = when (hour) {
            in 0..4 -> ", early hours"
            in 5..11 -> " morning"
            in 12..17 -> " afternoon"
            in 18..21 -> " evening"
            else -> " night"
        }
        clock?.text = SimpleDateFormat("HH:mm", Locale.UK).format(now)
        day?.text = SimpleDateFormat("EEEE", Locale.UK).format(now) + part
        date?.text = SimpleDateFormat("d MMMM", Locale.UK).format(now)
        hint?.text = if (wifi.online()) "Tap what you want to watch" else "No internet. Ask someone to check the Wi-Fi."

        val night = hour >= 22 || hour < 7
        val brightness = if (night && prefs.on(Prefs.DIM)) 0.1f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (window.attributes.screenBrightness != brightness) {
            window.attributes = window.attributes.apply { screenBrightness = brightness }
        }
    }

    private fun launch(app: TvApp) {
        val intent = packageManager.getLaunchIntentForPackage(app.pkg)
        if (intent == null) {
            AlertDialog.Builder(this)
                .setTitle(app.label + " isn't on this tablet")
                .setMessage("Ask Aaron to install it, then try again.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---- Wi-Fi ----

    private fun wifiNeeded() = page(48, 56).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        addView(ui.row().apply {
            addView(View(context), ui.lp(0, 1, 1f))
            addView(padlock(), ui.lp(80, 80))
        }, ui.lp(Ui.MATCH, 80))
        addView(ui.icon(R.drawable.ic_wifi, 150))
        addView(ui.text("The Wi-Fi needs signing in", 80, bold = true), ui.lp(Ui.WRAP, Ui.WRAP, t = 32))
        addView(
            ui.text("Nothing is broken. Ask a visitor or a nurse to help.", 40, Color.parseColor("#E3EAF8")),
            ui.lp(Ui.WRAP, Ui.WRAP, t = 24),
        )
        addView(View(context), ui.lp(1, 0, 1f))
        addView(ui.button("Sign in to Wi-Fi", 80, Ui.YELLOW, Ui.INK, 40) { openSignIn() }, ui.lp(Ui.MATCH, 220))
    }

    private fun openSignIn() = startActivity(Intent(this, WifiSignInActivity::class.java))

    // ---- Turn off ----

    private fun turnOff() = page(72, 48).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        addView(ui.text("Finished watching?", 84, bold = true))
        addView(
            ui.text("The screen will go dark. Press the side button to wake it.", 40, Color.parseColor("#E3EAF8")),
            ui.lp(Ui.WRAP, Ui.WRAP, t = 24, b = 56),
        )
        addView(ui.row().apply {
            addView(ui.button("No, go back", 72, Color.WHITE, Ui.NAVY, 40) { go(Screen.HOME) }, ui.lp(0, Ui.MATCH, 1f))
            addView(ui.button("Yes, turn off", 72, Ui.RED, Color.WHITE, 40, border = Ui.PINK) { screenOff() }, ui.lp(0, Ui.MATCH, 1f, l = 32))
        }, ui.lp(Ui.MATCH, 0, 1f))
    }

    private fun screenOff() {
        go(Screen.HOME)
        val service = PowerService.instance
        if (kiosk.screenOff() || service?.screenOff() == true || service?.powerMenu() == true) return
        AlertDialog.Builder(this)
            .setTitle("Press the side button instead")
            .setMessage("Turn off isn't set up on this tablet yet. Aaron can do it from the padlock.")
            .setPositiveButton("OK", null)
            .show()
    }

    // ---- PIN ----

    private fun openPin(choosing: Boolean) {
        choosingPin = choosing
        firstPin = null
        typed = ""
        go(Screen.PIN)
    }

    private fun pinPad() = page(40, 40).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        val title = when {
            !choosingPin -> "Enter the PIN"
            firstPin == null -> "Choose a PIN (4 numbers or more)"
            else -> "Type it again to check"
        }
        val top = ui.text(title, 44, bold = true)
        val dots = ui.text("", 56, bold = true)
        fun show() { dots.text = if (typed.isEmpty()) " " else "\u2022 ".repeat(typed.length).trim() }
        show()
        addView(top)
        addView(dots, ui.lp(Ui.WRAP, 70, t = 12, b = 12))
        for (line in listOf("123", "456", "789")) addView(ui.row(Gravity.CENTER).apply {
            for (d in line) addView(key(d.toString()) { if (typed.length < 12) typed += d; show() }, ui.lp(220, 104, l = 8, r = 8))
        }, ui.lp(Ui.WRAP, 104, b = 14))
        addView(ui.row(Gravity.CENTER).apply {
            addView(key("Delete") { typed = typed.dropLast(1); show() }, ui.lp(220, 104, l = 8, r = 8))
            addView(key("0") { if (typed.length < 12) typed += "0"; show() }, ui.lp(220, 104, l = 8, r = 8))
            addView(ui.button("OK", 40, Color.WHITE, Ui.NAVY, 24) { pinDone(top); show() }, ui.lp(220, 104, l = 8, r = 8))
        }, ui.lp(Ui.WRAP, 104, b = 14))
        addView(ui.button("Go back", 30, Ui.NAVY, Color.WHITE, 36, border = Ui.SOFT) { go(Screen.HOME) }, ui.lp(Ui.WRAP, 72))
    }

    private fun key(label: String, onTap: () -> Unit) =
        ui.button(label, if (label.length > 1) 32 else 44, Ui.PANEL, Color.WHITE, 24, onTap = onTap)

    private fun pinDone(title: TextView) {
        val entry = typed
        typed = ""
        if (choosingPin) {
            when {
                entry.length < 4 -> title.text = "Too short. 4 numbers or more"
                firstPin == null -> { firstPin = entry; render() }
                firstPin != entry -> { firstPin = null; title.text = "They didn't match. Choose a PIN" }
                else -> { prefs.pin = entry; go(Screen.FAMILY) }
            }
            return
        }
        val now = SystemClock.elapsedRealtime()
        when {
            now < pinBlockedUntil -> title.text = "Too many tries. Wait a minute"
            entry == prefs.pin -> { wrongTries = 0; go(Screen.FAMILY) }
            else -> {
                wrongTries++
                title.text = "That PIN isn't right"
                if (wrongTries >= 5) { wrongTries = 0; pinBlockedUntil = now + 60_000 }
            }
        }
    }

    // ---- Family menu ----

    private fun family() = page(32, 32).apply {
        addView(ui.row().apply {
            addView(ui.text("Family menu", 48, bold = true), ui.lp(0, Ui.WRAP, 1f))
            addView(ui.button("Done", 26, Color.WHITE, Ui.NAVY, 32) { kiosk.apply(this@MainActivity); go(Screen.HOME) }, ui.lp(Ui.WRAP, 64))
        }, ui.lp(Ui.MATCH, 64, b = 20))

        val left = ui.column().apply {
            val heading = when {
                !kiosk.isOwner -> "Locks (need the one-off USB setup first)"
                prefs.paused -> "Locks (tablet is unlocked)"
                else -> "Locks"
            }
            addView(ui.text(heading, 26, Ui.SOFT, bold = true), ui.lp(Ui.WRAP, Ui.WRAP, b = 10))
            toggle(this, "Block notifications and pull-down bar", Prefs.NOTIFICATIONS, true)
            toggle(this, "Block recent apps", Prefs.RECENTS, true)
            toggle(this, "Block settings and other apps", Prefs.APPS, true)
            toggle(this, "Skip the lock screen", Prefs.SKIP_LOCK, true)
            toggle(this, "Block pop-ups from other apps", Prefs.POPUPS, true)
            addView(ui.text("Look", 26, Ui.SOFT, bold = true), ui.lp(Ui.WRAP, Ui.WRAP, t = 18, b = 6))
            toggle(this, "Dim this screen at night", Prefs.DIM, false)
            toggle(this, "Stack the two buttons", Prefs.STACKED, false)
        }
        val right = ui.column().apply {
            addView(ui.text("Fix things", 26, Ui.SOFT, bold = true), ui.lp(Ui.WRAP, Ui.WRAP, b = 10))
            item(this, "Wi-Fi and hospital sign-in page") {
                if (wifi.needsSignIn != null) openSignIn() else outside(Intent(Settings.ACTION_WIFI_SETTINGS))
            }
            item(this, "Tablet settings") { outside(Intent(Settings.ACTION_SETTINGS)) }
            if (PowerService.instance == null) {
                item(this, "Switch on the floating Home button") { outside(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            } else {
                item(this, "Home button: " + SPOTS[prefs.homeSpot] + " (tap to move)") {
                    prefs.homeSpot = (prefs.homeSpot + 1) % SPOTS.size
                    render()
                }
            }
            item(this, "Shut down or restart properly") { power() }
            item(this, "Change PIN") { openPin(choosing = true) }
            if (kiosk.isOwner && prefs.paused) {
                item(this, "Lock the tablet again") { prefs.paused = false; kiosk.apply(this@MainActivity); render() }
            } else {
                item(this, "Unlock tablet and exit launcher") { exit() }
            }
            if (kiosk.isOwner) item(this, "Remove the lock for good") { removeLock() }
        }
        addView(ui.row(Gravity.TOP).apply {
            addView(left, ui.lp(0, Ui.WRAP, 1f))
            addView(right, ui.lp(0, Ui.WRAP, 1f, l = 48))
        }, ui.lp(Ui.MATCH, 0, 1f))
    }

    private fun toggle(into: LinearLayout, label: String, key: String, isLock: Boolean) {
        val on = prefs.on(key)
        val live = !isLock || kiosk.isOwner
        into.addView(ui.row().apply {
            alpha = if (live) 1f else 0.6f
            contentDescription = label + if (on) ", on" else ", off"
            addView(ui.text(label, 27), ui.lp(0, Ui.WRAP, 1f))
            addView(ui.row(if (on) Gravity.END or Gravity.CENTER_VERTICAL else Gravity.CENTER_VERTICAL).apply {
                background = ui.box(Color.parseColor(if (on) "#3B78FF" else "#5A6785"), 24)
                setPadding(ui.px(5), 0, ui.px(5), 0)
                addView(View(context).apply { background = ui.box(Color.WHITE, 19) }, ui.lp(38, 38))
            }, ui.lp(84, 48, l = 24))
            setOnClickListener {
                prefs.set(key, !on)
                kiosk.apply(this@MainActivity)
                render()
            }
        }, ui.lp(Ui.MATCH, 72))
    }

    private fun item(into: LinearLayout, label: String, onTap: () -> Unit) {
        into.addView(
            ui.button(label, 27, Ui.PANEL, Color.WHITE, 22, bold = false, onTap = onTap)
                .apply { gravity = Gravity.CENTER_VERTICAL or Gravity.START },
            ui.lp(Ui.MATCH, 74, b = 12),
        )
    }

    /** Opens part of Android's settings. The lock tightens again when this screen comes back. */
    private fun outside(intent: Intent) {
        kiosk.loosen()
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    }

    private fun power() {
        val b = AlertDialog.Builder(this).setTitle("Shut down or restart").setNegativeButton("Cancel", null)
        if (kiosk.isOwner) b.setNeutralButton("Restart") { _, _ -> kiosk.restart() }
        if (PowerService.instance != null) b.setPositiveButton("Power menu") { _, _ ->
            kiosk.loosen()
            handler.postDelayed({ PowerService.instance?.powerMenu() }, 300)
            handler.postDelayed(relock, 20_000)
        }
        b.setMessage(
            if (PowerService.instance != null) "The power menu has Android's own shut down and restart buttons."
            else "Hold the side button to shut down, or switch on the floating Home button first and come back here."
        ).show()
    }

    private fun exit() {
        if (!kiosk.isOwner) { outside(Intent(Settings.ACTION_HOME_SETTINGS)); return }
        // Android rebuilds this activity as the lock comes off, so onResume finishes the job.
        prefs.paused = true
        leaving = true
        kiosk.release()
        handler.postDelayed({ if (leaving) { leaving = false; startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } }, 1500)
    }

    private fun removeLock() {
        AlertDialog.Builder(this)
            .setTitle("Remove the lock for good?")
            .setMessage("Do this before uninstalling. Locking it again will need the USB setup.")
            .setPositiveButton("Remove") { _, _ -> kiosk.removeForGood(); prefs.paused = false; render() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun page(top: Int, bottom: Int) = ui.column().apply {
        setPadding(ui.px(48), ui.px(top), ui.px(48), ui.px(bottom))
    }

    companion object {
        private val SPOTS = listOf("left", "right", "top left", "top right")

        /** True while the launcher is on screen, so the floating button stays off it. */
        var showing = false
            private set

        /** On the way out through "Unlock tablet". Kept here because it has to outlive the activity. */
        private var leaving = false
    }
}
