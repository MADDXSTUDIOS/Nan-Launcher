package uk.phoenixsoftware.nanlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView

/**
 * The Nan Launcher by Phoenix Software.
 * Two big buttons: Sky Go or ITVX. Press Home to come back here.
 * Set as the tablet's default Home app; no lock, nothing to get lost in.
 */
class MainActivity : Activity() {

    private data class Target(val label: String, val pkg: String, val colour: Int, val textColour: Int)

    private val targets = listOf(
        Target("Sky Go", "com.bskyb.skygo", Color.parseColor("#3B2E8F"), Color.WHITE),
        Target("ITVX", "air.ITVMobilePlayer", Color.parseColor("#FFD400"), Color.BLACK),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 16, 32, 16)
            setBackgroundColor(Color.parseColor("#F4F5F7"))
        }

        root.addView(TextClock(this).apply {
            format24Hour = "HH:mm"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#15171C"))
        })
        root.addView(TextView(this).apply {
            text = "Tap what you want to watch.\nPress Home to come back here."
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#3B4252"))
            setPadding(0, 4, 0, 16)
        })

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        for (t in targets) {
            row.addView(Button(this).apply {
                text = t.label
                textSize = 30f
                typeface = Typeface.DEFAULT_BOLD
                isAllCaps = false
                setTextColor(t.textColour)
                setBackgroundColor(t.colour)
                setOnClickListener { launch(t) }
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f
                ).apply { setMargins(16, 0, 16, 0) }
            })
        }
        root.addView(row)

        root.addView(Button(this).apply {
            text = "\u23FB  Turn off"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#C62828"))
            setPadding(24, 20, 24, 20)
            setOnClickListener { turnOff() }
            layoutParams = LinearLayout.LayoutParams(480, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setMargins(0, 16, 0, 0)
            }
        })
        setContentView(root)
    }

    private fun launch(t: Target) {
        val intent = packageManager.getLaunchIntentForPackage(t.pkg)
        if (intent == null) {
            AlertDialog.Builder(this)
                .setTitle(t.label + " isn't on this tablet")
                .setMessage("Ask Aaron to install it, then try again.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    private fun turnOff() {
        if (!PowerService.showPowerMenu()) {
            AlertDialog.Builder(this)
                .setTitle("Turn off needs switching on")
                .setMessage("Ask Aaron to switch on 'The Nan Launcher power button' in Accessibility settings, then this button will open the power menu.")
                .setPositiveButton("Open settings") { _, _ ->
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                .setNegativeButton("Not now", null)
                .show()
        }
    }

    // Back does nothing here: this is Home, there's nowhere to go back to.
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { /* stay put */ }
}
