package uk.phoenixsoftware.nanlauncher

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Drawing helpers. Sizes are in design units: the screens were drawn at 1280 x 800 and scale to fit any tablet. */
class Ui(private val c: Context) {
    private val scale: Float = c.resources.displayMetrics.let {
        val w = maxOf(it.widthPixels, it.heightPixels)
        val h = minOf(it.widthPixels, it.heightPixels)
        minOf(w / 1280f, h / 800f)
    }

    fun px(units: Int): Int = (units * scale).toInt()

    fun box(fill: Int, radius: Int, border: Int? = null, borderWidth: Int = 3): Drawable {
        val shape = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = px(radius).toFloat()
            if (border != null) setStroke(px(borderWidth), border)
        }
        val mask = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = px(radius).toFloat() }
        return RippleDrawable(ColorStateList.valueOf(0x40808080), shape, mask)
    }

    fun text(s: String, size: Int, colour: Int = Color.WHITE, bold: Boolean = false) = TextView(c).apply {
        text = s
        setTextSize(TypedValue.COMPLEX_UNIT_PX, size * scale)
        setTextColor(colour)
        includeFontPadding = false
        layoutParams = LinearLayout.LayoutParams(WRAP, WRAP) // a column would stretch it, off centre
        typeface = c.resources.getFont26(bold)
    }

    private fun android.content.res.Resources.getFont26(bold: Boolean) =
        if (android.os.Build.VERSION.SDK_INT >= 26) getFont(if (bold) R.font.hyper_bold else R.font.hyper_regular)
        else if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT

    fun icon(res: Int, size: Int) = ImageView(c).apply {
        setImageResource(res)
        layoutParams = LinearLayout.LayoutParams(px(size), px(size))
    }

    fun column(gravity: Int = Gravity.START) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        this.gravity = gravity
    }

    fun row(gravity: Int = Gravity.CENTER_VERTICAL) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        this.gravity = gravity
    }

    fun button(
        label: String, size: Int, fill: Int, colour: Int, radius: Int,
        bold: Boolean = true, border: Int? = null, onTap: () -> Unit,
    ) = text(label, size, colour, bold).apply {
        gravity = Gravity.CENTER
        background = box(fill, radius, border)
        setPadding(px(28), 0, px(28), 0)
        isClickable = true
        isFocusable = true
        setOnClickListener { onTap() }
    }

    fun lp(w: Int, h: Int, weight: Float = 0f, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0) =
        LinearLayout.LayoutParams(dim(w), dim(h), weight).apply { setMargins(px(l), px(t), px(r), px(b)) }

    private fun dim(v: Int) = if (v < 0) v else px(v)

    companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        val NAVY = Color.parseColor("#101C36")
        val PANEL = Color.parseColor("#22325A")
        val BLUE = Color.parseColor("#2457D6")
        val YELLOW = Color.parseColor("#FFD21F")
        val INK = Color.parseColor("#14161C")
        val RED = Color.parseColor("#A3211B")
        val PINK = Color.parseColor("#FF9C92")
        val SOFT = Color.parseColor("#C9D5EC")

        /** Hides the system bars; they peek in on a swipe and go away again. */
        @Suppress("DEPRECATION")
        fun fullScreen(a: Activity) {
            a.window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
    }
}
