package com.plus.client

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputFilter
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

private enum class Step { LOAD, HELLO, HOME }

private val GREY = Color.parseColor("#A1A1AA")
private val DIM = Color.parseColor("#8E8E93")
private val CARD = Color.parseColor("#1C1C1E")
private val FIELD = Color.parseColor("#2C2C2E")

// Swatches on the launcher are the first four panel themes; these are their dark gradient ends.
private val DARKS = listOf("#3B1278", "#082F63", "#5C1236", "#0C3A1C").map { Color.parseColor(it) }

/** Launcher: loading, welcome, home. Everything is laid out on an 844x390 landscape canvas. */
class MainActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var root: FrameLayout
    private val handler = Handler(Looper.getMainLooper())
    private val loops = ArrayList<ValueAnimator>()
    private var step = Step.LOAD
    private var shown: Step? = null
    private var k = 1f // pixels per design unit
    private var builtWidth = 0
    private var builtHeight = 0
    private var sheet: View? = null
    private var waitingPermission = false

    private val accent get() = THEMES[prefs.theme].accent
    private val dark get() = DARKS.getOrElse(prefs.theme) { DARKS[0] }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            clipChildren = false
        }
        root.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            if (right - left != builtWidth || bottom - top != builtHeight) root.post { render() }
        }
        setContentView(root)
        if (prefs.animations && savedInstanceState == null) intro() else step = Step.HOME
    }

    override fun onResume() {
        super.onResume()
        if (waitingPermission && Settings.canDrawOverlays(this)) {
            waitingPermission = false
            if (prefs.floating) startMenu(false)
        }
        // Theme or permission may have changed while we were away.
        if (step == Step.HOME && sheet == null) render()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        @Suppress("DEPRECATION")
        if (hasFocus) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopLoops()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (sheet != null) closeSheet() else super.onBackPressed()
    }

    private fun intro() {
        handler.removeCallbacksAndMessages(null)
        step = Step.LOAD
        shown = null
        render()
        handler.postDelayed({
            step = Step.HELLO
            render()
        }, 2100)
        handler.postDelayed({
            step = Step.HOME
            render()
        }, 4100)
    }

    // ---- drawing helpers ----

    private fun u(v: Int) = (v * k).toInt()

    private fun stopLoops() {
        loops.forEach { it.cancel() }
        loops.clear()
    }

    private fun put(parent: FrameLayout, view: View, x: Int, y: Int, w: Int, h: Int) {
        parent.addView(view, FrameLayout.LayoutParams(if (w < 0) w else u(w), if (h < 0) h else u(h)).apply {
            leftMargin = u(x)
            topMargin = u(y)
        })
    }

    private fun group() = FrameLayout(this).apply {
        clipChildren = false
        clipToPadding = false
    }

    private fun fill(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = u(radius).toFloat()
    }

    private fun gradient(radius: Int) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(accent, dark)).apply {
            cornerRadius = u(radius).toFloat()
        }

    private fun label(s: String, size: Int, color: Int = Color.WHITE, weight: Int = 400, spacing: Float = 0f) =
        TextView(this).apply {
            text = s
            setTextSize(TypedValue.COMPLEX_UNIT_PX, size * k)
            setTextColor(color)
            typeface = if (Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.DEFAULT, weight, false)
            else if (weight >= 600) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            letterSpacing = spacing / size
            includeFontPadding = false
            maxLines = 1
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun tap(view: View, description: String? = null, action: () -> Unit) {
        if (description != null) view.contentDescription = description
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.alpha = 0.7f
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.alpha = 1f
            }
            false
        }
        view.setOnClickListener { action() }
    }

    private fun rise(view: View, delay: Long) {
        view.alpha = 0f
        view.translationY = u(22).toFloat()
        view.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(500)
            .setInterpolator(OvershootInterpolator(1.1f)).start()
    }

    // ---- screens ----

    private fun render() {
        val width = root.width
        val height = root.height
        if (width == 0 || height == 0) return
        builtWidth = width
        builtHeight = height
        k = minOf(width / 844f, height / 390f)
        val animate = prefs.animations && shown != step
        shown = step
        stopLoops()
        root.removeAllViews()
        sheet = null
        val stage = group()
        root.addView(stage, FrameLayout.LayoutParams(u(844), u(390), Gravity.CENTER))
        when (step) {
            Step.LOAD -> loading(stage, animate)
            Step.HELLO -> hello(stage, animate)
            Step.HOME -> home(stage, animate)
        }
    }

    private fun loading(stage: FrameLayout, animate: Boolean) {
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_logo)
            contentDescription = "Plus+ Client logo"
        }
        put(stage, logo, 357, 110, 130, 130)
        val track = group().apply {
            background = fill(FIELD, 3)
            clipToOutline = true
        }
        val bar = View(this).apply {
            setBackgroundColor(Color.WHITE)
            pivotX = 0f
        }
        track.addView(bar, FrameLayout.LayoutParams(-1, -1))
        put(stage, track, 332, 274, 180, 5)
        if (!animate) return
        logo.alpha = 0f
        logo.scaleX = 0.7f
        logo.scaleY = 0.7f
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(700)
            .setInterpolator(OvershootInterpolator(1.6f)).start()
        bar.scaleX = 0f
        bar.animate().scaleX(1f).setStartDelay(200).setDuration(1700).start()
    }

    private fun hello(stage: FrameLayout, animate: Boolean) {
        val title = label("Hello, ${prefs.name}", 56, weight = 700, spacing = -2f).apply { gravity = Gravity.CENTER }
        val sub = label("${greeting()}. Ready to play?", 17, GREY).apply { gravity = Gravity.CENTER }
        put(stage, title, 0, 148, 844, 72)
        put(stage, sub, 0, 226, 844, 24)
        if (animate) {
            rise(title, 0)
            rise(sub, 250)
        }
    }

    private fun greeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 4 -> "Good evening"
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    private fun home(stage: FrameLayout, animate: Boolean) {
        val header = group()
        put(header, label(greeting(), 13, GREY, 600), 0, 0, 600, 18)
        put(header, label(prefs.name, 34, weight = 800, spacing = -1.2f), 0, 19, 600, 42)
        put(stage, header, 28, 16, 600, 64)

        val avatar = label(prefs.name.take(1).uppercase(), 20, weight = 800).apply {
            gravity = Gravity.CENTER
            background = gradient(25)
        }
        tap(avatar, "Change account name") { openSheet() }
        put(stage, avatar, 766, 20, 50, 50)

        val hero = hero()
        put(stage, hero, 28, 86, 482, 280)
        val side = side()
        put(stage, side, 524, 86, 292, 272)

        if (animate) {
            rise(header, 0)
            rise(hero, 80)
            rise(side, 160)
        }
    }

    private fun hero(): View {
        val hero = group().apply {
            background = gradient(30)
            clipToOutline = true
        }
        val art = CubeArt(this, accent, dark)
        put(hero, art, 242, 26, 220, 204)
        if (prefs.animations) {
            ObjectAnimator.ofFloat(art, View.TRANSLATION_Y, 0f, -u(8).toFloat()).apply {
                duration = 2500
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                start()
                loops.add(this)
            }
        }
        put(hero, ImageView(this).apply {
            setImageResource(R.drawable.ic_logo)
            setColorFilter(Color.WHITE)
        }, 24, 22, 34, 34)
        put(hero, label("Plus+ Client v2", 14, weight = 800), 66, 22, 200, 34)
        put(hero, label("Minecraft", 38, weight = 800, spacing = -1.4f), 24, 82, 300, 44)
        put(hero, label("Bedrock", 38, weight = 800, spacing = -1.4f), 24, 122, 300, 46)
        put(hero, label("Version 26.71", 13, weight = 600), 24, 172, 200, 18)

        val button = label("▶  Play", 17, Color.parseColor("#120C1C"), 800).apply {
            gravity = Gravity.CENTER
            background = fill(Color.WHITE, 26)
        }
        tap(button, "Play Minecraft") { play() }
        put(hero, button, 24, 206, 170, 52)
        return hero
    }

    private fun side(): View {
        val side = group()
        val card = group().apply {
            background = fill(CARD, 22)
            clipToOutline = true
        }
        put(side, card, 0, 0, 292, 224)

        fun row(index: Int, name: String): FrameLayout {
            val row = group()
            put(row, label(name, 15, weight = 600), 18, 0, 140, 56)
            if (index < 3) put(row, View(this).apply { setBackgroundColor(Color.parseColor("#2F2F33")) }, 0, 55, 292, 1)
            put(card, row, 0, index * 56, 292, 56)
            return row
        }

        fun chevron(row: FrameLayout) = put(row, label("›", 22, DIM), 262, 0, 16, 54)

        // Floating menu switch
        val floating = row(0, "Floating menu")
        var on = prefs.floating && Settings.canDrawOverlays(this)
        val track = View(this).apply { background = fill(if (on) accent else Color.parseColor("#48484A"), 16) }
        val knob = View(this).apply {
            background = fill(Color.WHITE, 14)
            translationX = if (on) u(20).toFloat() else 0f
        }
        put(floating, track, 229, 13, 51, 31)
        put(floating, knob, 231, 15, 27, 27)
        fun description() = "Floating menu " + (if (on) "on" else "off")
        floating.contentDescription = description()
        floating.setOnClickListener {
            on = !on
            prefs.floating = on
            if (on && !Settings.canDrawOverlays(this)) {
                prefs.floating = true
                on = false
                askPermission()
                return@setOnClickListener
            }
            if (on) startMenu(false) else stopService(Intent(this, OverlayService::class.java))
            track.background = fill(if (on) accent else Color.parseColor("#48484A"), 16)
            knob.animate().translationX(if (on) u(20).toFloat() else 0f)
                .setDuration(if (prefs.animations) 300L else 0L)
                .setInterpolator(OvershootInterpolator(1.4f)).start()
            floating.contentDescription = description()
        }

        val panel = row(1, "Mod panel")
        chevron(panel)
        tap(panel, "Mod panel") { startMenu(true) }

        val account = row(2, "Account")
        put(account, label(prefs.name, 15, GREY).apply { gravity = Gravity.CENTER_VERTICAL or Gravity.END },
            110, 0, 142, 56)
        chevron(account)
        tap(account, "Account ${prefs.name}") { openSheet() }

        val color = row(3, "Color")
        for (i in DARKS.indices) {
            val cell = group()
            if (prefs.theme == i) {
                put(cell, View(this).apply { background = fill(Color.WHITE, 16) }, 6, 6, 32, 32)
                put(cell, View(this).apply { background = fill(CARD, 14) }, 8, 8, 28, 28)
            }
            put(cell, View(this).apply { background = fill(THEMES[i].accent, 12) }, 10, 10, 24, 24)
            cell.isSelected = prefs.theme == i
            tap(cell, THEMES[i].name) {
                prefs.theme = i
                render()
            }
            put(color, cell, 108 + i * 44, 6, 44, 44)
        }

        put(side, label("Free · No ads · Open source", 11, DIM), 6, 230, 210, 40)
        val replay = label("Replay", 11, Color.parseColor("#C79BFF"), 700).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
        }
        tap(replay) { intro() }
        put(side, replay, 226, 230, 60, 40)
        return side
    }

    // ---- account sheet ----

    private fun openSheet() {
        if (sheet != null) return
        val shade = group().apply {
            setBackgroundColor(Color.argb(166, 0, 0, 0))
            isClickable = true
        }
        val stage = group()
        shade.addView(stage, FrameLayout.LayoutParams(u(844), u(390), Gravity.CENTER))

        val box = group().apply {
            background = GradientDrawable().apply {
                setColor(CARD)
                val r = u(30).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
        }
        put(box, label("Minecraft account", 20, weight = 800), 24, 18, 372, 26)
        put(box, label("The name we greet you with", 12, GREY), 24, 54, 372, 18)
        val input = EditText(this).apply {
            setText(prefs.name)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 17 * k)
            setTextColor(Color.WHITE)
            setSingleLine()
            filters = arrayOf<InputFilter>(InputFilter.LengthFilter(16))
            imeOptions = EditorInfo.IME_ACTION_DONE
            background = fill(FIELD, 14)
            includeFontPadding = false
            setPadding(u(16), 0, u(16), 0)
            contentDescription = "Account name"
        }
        put(box, input, 24, 82, 372, 48)

        val cancel = label("Cancel", 15, weight = 600).apply {
            gravity = Gravity.CENTER
            background = fill(FIELD, 23)
        }
        tap(cancel) { closeSheet() }
        put(box, cancel, 24, 170, 181, 46)
        val save = label("Save", 15, weight = 700).apply {
            gravity = Gravity.CENTER
            background = fill(accent, 23)
        }
        tap(save) {
            prefs.name = input.text.toString().trim().ifEmpty { "Player" }
            closeSheet()
        }
        put(box, save, 215, 170, 181, 46)
        put(stage, box, 212, 154, 420, 236)

        root.addView(shade, FrameLayout.LayoutParams(-1, -1))
        sheet = shade
        if (prefs.animations) {
            box.translationY = u(260).toFloat()
            box.animate().translationY(0f).setDuration(400).setInterpolator(OvershootInterpolator(0.9f)).start()
        }
    }

    private fun closeSheet() {
        val view = sheet ?: return
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(view.windowToken, 0)
        sheet = null
        render()
    }

    // ---- actions ----

    private fun askPermission() {
        waitingPermission = true
        toast("Allow \"display over other apps\" for Plus+ Client")
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun startMenu(openPanel: Boolean) {
        if (!Settings.canDrawOverlays(this)) {
            askPermission()
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java).putExtra("open", openPanel))
        if (openPanel && !prefs.floating) {
            prefs.floating = true
            render()
        }
    }

    private fun play() {
        // LeviLauncher first: the PlusClient mod only loads when the game starts from there.
        val game = packageManager.getLaunchIntentForPackage("org.levimc.launcher")
            ?: packageManager.getLaunchIntentForPackage("com.mojang.minecraftpe")
        if (game == null) {
            toast("Minecraft is not installed")
            return
        }
        if (prefs.floating) {
            if (!Settings.canDrawOverlays(this)) {
                askPermission()
                return
            }
            startMenu(false)
        }
        startActivity(game)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
