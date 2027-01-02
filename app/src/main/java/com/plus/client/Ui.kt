package com.plus.client

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView
import android.widget.TextView

class Theme(val name: String, bg: String, fg: String, sub: String, accent: String) {
    val bg = Color.parseColor(bg)
    val fg = Color.parseColor(fg)
    val sub = Color.parseColor(sub)
    val accent = Color.parseColor(accent)
    private val light = name == "Light"
    val soft = if (light) Color.argb(15, 0, 0, 0) else Color.argb(23, 255, 255, 255)
    val line = if (light) Color.argb(26, 0, 0, 0) else Color.argb(26, 255, 255, 255)
}

val THEMES = listOf(
    Theme("Purple", "#17131F", "#FFFFFF", "#B4ADC2", "#8E3AF0"),
    Theme("Blue", "#0E1626", "#FFFFFF", "#A8B6CC", "#0A66D6"),
    Theme("Pink", "#221019", "#FFFFFF", "#CCAAB9", "#C2256E"),
    Theme("Green", "#0F1B15", "#FFFFFF", "#A6C2B1", "#1F7A3D"),
    Theme("AMOLED", "#000000", "#FFFFFF", "#A1A1AA", "#7A2BD9"),
    Theme("Light", "#F2F2F7", "#15121C", "#55525F", "#7A2BD9")
)

// Index matches the COLOR field in the Rust core.
val HUD_COLORS = listOf("White" to "#FFFFFF", "Purple" to "#C79BFF", "Blue" to "#7CC4FF",
    "Green" to "#7EE29A", "Yellow" to "#FFE27A").map { it.first to Color.parseColor(it.second) }

// Order matches the module list in rust/src/lib.rs.
val MODULE_ICONS = intArrayOf(
    R.drawable.ic_m0, R.drawable.ic_m1, R.drawable.ic_m2, R.drawable.ic_m3, R.drawable.ic_m4,
    R.drawable.ic_m5, R.drawable.ic_m6, R.drawable.ic_m7, R.drawable.ic_m8, R.drawable.ic_m9,
    R.drawable.ic_m10, R.drawable.ic_m11, R.drawable.ic_m12, R.drawable.ic_m13, R.drawable.ic_m14,
    R.drawable.ic_m15, R.drawable.ic_m16, R.drawable.ic_m17
)

object Ui {
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun alpha(color: Int, percent: Int) =
        Color.argb(percent * 255 / 100, Color.red(color), Color.green(color), Color.blue(color))

    fun box(c: Context, color: Int, radius: Int = 12, stroke: Int? = null) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(c, radius).toFloat()
            if (stroke != null) setStroke(dp(c, 1), stroke)
        }

    fun text(c: Context, s: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) =
        TextView(c).apply {
            text = s
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    fun icon(c: Context, res: Int, color: Int, padding: Int = 0) =
        ImageView(c).apply {
            setImageResource(res)
            setColorFilter(color)
            val p = dp(c, padding)
            setPadding(p, p, p, p)
        }
}
