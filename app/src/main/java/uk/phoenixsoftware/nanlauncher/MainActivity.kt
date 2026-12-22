package uk.phoenixsoftware.nanlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The Nan Launcher by Phoenix Software.
 * Two big buttons: Sky Go or ITVX. Press Home to come back here.
 * Small Exit in the corner, behind a PIN (default 1234), for Aaron.
 */
class MainActivity : Activity() {

    private data class Target(val label: String, val sub: String, val pkg: String, val colour: Int, val textColour: Int)

    private val targets = listOf(
        Target("Sky Go", "Films, sport & Sky channels", "com.bskyb.skygo", Color.parseColor("#3B2E8F"), Color.WHITE),
        Target("ITVX", "ITV programmes & live TV", "air.ITVMobilePlayer", Color.parseColor("#FFD400"), Color.BLACK),
    )

    private fun rounded(colour: Int, radius: Float = 36f) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(colour)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val frame = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#EAF0FA"), Color.parseColor("#F7F8FA"))
            )
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 20, 40, 20)
        }

        root.addView(TextClock(this).apply {
            format24Hour = "HH:mm"
            textSize = 34f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#15171C"))
        })
        root.addView(TextView(this).apply {
            text = SimpleDateFormat("EEEE d MMMM", Locale.UK).format(Date())
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#5A6478"))
        })
        root.addView(TextView(this).apply {
            text = "Tap what you want to watch.\nPress Home to come back here."
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#3B4252"))
            setPadding(0, 10, 0, 18)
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
                text = t.label + "\n" + t.sub
                textSize = 30f
                typeface = Typeface.DEFAULT_BOLD
                isAllCaps = false
                setLineSpacing(6f, 1f)
                setTextColor(t.textColour)
                background = rounded(t.colour)
                elevation = 8f
                setOnClickListener { launch(t) }
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f
                ).apply { setMargins(14, 0, 14, 0) }
            })
        }
        root.addView(row)

        root.addView(Button(this).apply {
            text = "\u23FB  Turn off"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.parseColor("#C62828"), 28f)
            elevation = 6f
            setPadding(28, 18, 28, 18)
            setOnClickListener { turnOff() }
            layoutParams = LinearLayout.LayoutParams(460, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setMargins(0, 18, 0, 0)
            }
        })
        frame.addView(root)

        // Small, quiet exit hatch in the corner - PIN protected.
        frame.addView(Button(this).apply {
            text = "Exit"
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.parseColor("#8A93A6"))
            background = rounded(Color.parseColor("#E3E8F2"), 20f)
            setPadding(20, 8, 20, 8)
            setOnClickListener { askPin() }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply { setMargins(0, 14, 14, 0) }
        })
        setContentView(frame)
    }

    private fun prefs() = getSharedPreferences("nanlauncher", MODE_PRIVATE)
    private fun pin() = prefs().getString("pin", "1234") ?: "1234"

    private fun askPin() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "PIN"
            gravity = Gravity.CENTER
            textSize = 24f
        }
        AlertDialog.Builder(this)
            .setTitle("Exit")
            .setMessage("Enter the PIN to leave The Nan Launcher.")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                if (input.text.toString() == pin()) exitMenu()
                else AlertDialog.Builder(this)
                    .setTitle("Wrong PIN")
                    .setMessage("That PIN isn't right.")
                    .setPositiveButton("OK", null).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun exitMenu() {
        val options = arrayOf("Change Home app (exit launcher)", "Open tablet Settings", "Change PIN")
        AlertDialog.Builder(this)
            .setTitle("Exit The Nan Launcher")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                    1 -> startActivity(Intent(Settings.ACTION_SETTINGS))
                    2 -> changePin()
                }
            }
            .setNegativeButton("Stay here", null)
            .show()
    }

    private fun changePin() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "New PIN"
            gravity = Gravity.CENTER
            textSize = 24f
        }
        AlertDialog.Builder(this)
            .setTitle("Change PIN")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val newPin = input.text.toString()
                if (newPin.length >= 4) prefs().edit().putString("pin", newPin).apply()
            }
            .setNegativeButton("Cancel", null)
            .show()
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
