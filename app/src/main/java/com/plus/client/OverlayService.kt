package com.plus.client

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar
import kotlin.math.abs

private typealias Params = WindowManager.LayoutParams

class OverlayService : Service() {
    lateinit var prefs: Prefs
        private set
    private lateinit var wm: WindowManager
    private var panel: Panel? = null
    private var panelOpen = false
    private var panelParams: Params? = null
    private var bubble: View? = null
    private var crosshair: View? = null
    private var zoomButton: View? = null
    private val hud = HashMap<Int, Pair<TextView, Params>>()
    private var bubbleX = -1
    private var bubbleY = -1
    private var toast: Toast? = null
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            updateHudText()
            handler.postDelayed(this, 1000)
        }
    }

    private fun dp(v: Int) = Ui.dp(this, v)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra("open", false) == true && ::prefs.isInitialized) openPanel()
        return START_NOT_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("menu", "Menu", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "menu")
            .setContentTitle("Plus+ Client is running")
            .setSmallIcon(R.drawable.ic_logo)
            .build())
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        wm = getSystemService(WindowManager::class.java)
        prefs = Prefs(this)
        Core.load(prefs.core)
        syncHud()
        syncCrosshair()
        syncZoomButton()
        showBubble()
        Bridge.start()
        handler.post(ticker)
    }

    // ---- windows ----

    private fun screen(): Point {
        if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.currentWindowMetrics.bounds
            return Point(b.width(), b.height())
        }
        val m = resources.displayMetrics
        return Point(m.widthPixels, m.heightPixels)
    }

    private fun params(w: Int, h: Int, extraFlags: Int = 0): Params {
        val p = Params(w, h, Params.TYPE_APPLICATION_OVERLAY,
            Params.FLAG_NOT_FOCUSABLE or Params.FLAG_LAYOUT_IN_SCREEN or extraFlags,
            PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= 30) {
            p.fitInsetsTypes = 0
            p.layoutInDisplayCutoutMode = Params.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        return p
    }

    /** Drag moves the window; a tap without movement calls [tap]. */
    private fun draggable(view: View, p: Params, tap: () -> Unit, drop: () -> Unit) {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0
        var startY = 0
        var downX = 0f
        var downY = 0f
        var moved = false
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = p.x
                    startY = p.y
                    downX = e.rawX
                    downY = e.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) moved = true
                    if (moved) {
                        val s = screen()
                        p.x = (startX + dx.toInt()).coerceIn(0, maxOf(0, s.x - v.width))
                        p.y = (startY + dy.toInt()).coerceIn(0, maxOf(0, s.y - v.height))
                        wm.updateViewLayout(v, p)
                    }
                }
                MotionEvent.ACTION_UP -> if (moved) drop() else tap()
            }
            true
        }
    }

    private fun showBubble() {
        val size = dp(56)
        val p = params(size, size)
        p.x = if (bubbleX >= 0) bubbleX else if (prefs.place == 0) dp(16) else screen().x - size - dp(16)
        p.y = if (bubbleY >= 0) bubbleY else dp(16)
        val view = ImageView(this).apply {
            setImageResource(R.drawable.ic_logo)
            contentDescription = "Open panel"
            background = Ui.box(this@OverlayService, Ui.alpha(THEMES[prefs.theme].bg, 88), 20, THEMES[prefs.theme].accent)
        }
        draggable(view, p, tap = { openPanel() }, drop = {
            bubbleX = p.x
            bubbleY = p.y
        })
        wm.addView(view, p)
        bubble = view
    }

    // ---- panel ----

    fun panelWidthDp(): Int {
        val screenDp = (screen().x / resources.displayMetrics.density).toInt()
        return minOf(intArrayOf(280, 372, 480)[prefs.size], screenDp - 16)
    }

    private fun placePanel(p: Params) {
        val s = screen()
        val screenDp = (s.y / resources.displayMetrics.density).toInt()
        p.width = dp(panelWidthDp())
        p.height = dp(minOf(intArrayOf(320, 374, 374)[prefs.size], screenDp - 16))
        p.x = when (prefs.place) {
            0 -> dp(8)
            1 -> (s.x - p.width) / 2
            else -> s.x - p.width - dp(8)
        }
        p.y = maxOf(0, (s.y - p.height) / 2)
    }

    private fun openPanel() {
        if (panelOpen) return
        bubble?.let { wm.removeView(it) }
        bubble = null
        val current = panel ?: Panel(this).also { panel = it }
        val p = params(0, 0, Params.FLAG_NOT_TOUCH_MODAL)
        p.softInputMode = Params.SOFT_INPUT_ADJUST_NOTHING
        placePanel(p)
        panelParams = p
        panelOpen = true
        syncHud()
        current.render()
        wm.addView(current.view, p)
        if (prefs.animations) {
            current.view.alpha = 0f
            current.view.scaleX = 0.92f
            current.view.scaleY = 0.92f
            current.view.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).start()
        }
    }

    fun closePanel() {
        if (!panelOpen) return
        panel?.let {
            it.reset()
            wm.removeView(it.view)
        }
        panelOpen = false
        panelParams = null
        syncHud()
        showBubble()
    }

    /** Position or size changed: move the window and redraw. */
    fun applyLayout() {
        val p = panelParams ?: return
        val current = panel ?: return
        placePanel(p)
        wm.updateViewLayout(current.view, p)
        current.render()
        syncHud()
    }

    /** Overlay windows cannot take keyboard input unless they are focusable. */
    fun setKeyboard(enabled: Boolean) {
        val p = panelParams ?: return
        val view = panel?.view ?: return
        p.flags = if (enabled) p.flags and Params.FLAG_NOT_FOCUSABLE.inv()
        else p.flags or Params.FLAG_NOT_FOCUSABLE
        wm.updateViewLayout(view, p)
    }

    // ---- modules ----

    fun persist() {
        prefs.core = Core.save()
    }

    private fun say(message: String) {
        if (!prefs.notifications) return
        toast?.cancel()
        toast = Toast.makeText(this, message, Toast.LENGTH_SHORT).also { it.show() }
    }

    fun toggle(i: Int) {
        val on = Core.get(i, Core.ENABLED) == 0
        Core.set(i, Core.ENABLED, if (on) 1 else 0)
        persist()
        syncHud()
        syncCrosshair()
        syncZoomButton()
        Bridge.push()
        say("${Core.name(i)} ${if (on) "on" else "off"}")
    }

    fun allOff() {
        Core.allOff()
        persist()
        syncHud()
        syncCrosshair()
        syncZoomButton()
        Bridge.push()
        say("All mods turned off")
    }

    fun resetHud() {
        Core.resetHud()
        persist()
        syncHud()
        say("HUD layout reset")
    }

    // ---- HUD ----

    fun syncHud() {
        val screen = screen()
        var slot = 0
        for (i in 0 until Core.count()) {
            if (!Core.isHud(i)) continue
            if (Core.get(i, Core.ENABLED) == 0) {
                hud.remove(i)?.let { wm.removeView(it.first) }
                continue
            }
            val existing = hud[i]
            val view = existing?.first ?: TextView(this)
            val p = existing?.second ?: params(-2, -2)
            view.textSize = 12f * Core.get(i, Core.SIZE) / 100f
            view.setTextColor(HUD_COLORS[Core.get(i, Core.COLOR)].second)
            view.setPadding(dp(10), dp(6), dp(10), dp(6))
            view.background = Ui.box(this, Ui.alpha(Color.BLACK, Core.get(i, Core.BACKGROUND)), 10)

            // Default spot: a column on the side the panel is not using.
            val column = slot / 10
            val x = Core.get(i, Core.X)
            val y = Core.get(i, Core.Y)
            p.x = if (x >= 0) dp(x) else if (prefs.place == 0) screen.x - dp(120 + column * 112) else dp(14 + column * 112)
            p.y = if (y >= 0) dp(y) else dp(14 + slot % 10 * 32)
            slot++

            // While playing, labels let touches through (Android needs opacity <= 0.8 for that).
            p.flags = if (panelOpen) p.flags and Params.FLAG_NOT_TOUCHABLE.inv()
            else p.flags or Params.FLAG_NOT_TOUCHABLE
            p.alpha = if (panelOpen) 1f else 0.8f
            draggable(view, p, tap = {}, drop = {
                val density = resources.displayMetrics.density
                Core.set(i, Core.X, (p.x / density).toInt())
                Core.set(i, Core.Y, (p.y / density).toInt())
                persist()
            })
            if (existing == null) {
                hud[i] = view to p
                wm.addView(view, p)
            } else {
                wm.updateViewLayout(view, p)
            }
        }
        updateHudText()
    }

    private fun updateHudText() {
        if (hud.isEmpty()) return
        val now = Calendar.getInstance()
        val battery = getSystemService(BatteryManager::class.java)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        hud.forEach { (i, entry) ->
            val text = if (i == Bridge.FPS && Bridge.connected) "FPS ${Bridge.fps}"
            else Core.hudText(i, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), battery)
            if (entry.first.text.toString() != text) entry.first.text = text
        }
    }

    private fun syncCrosshair() {
        val on = (0 until Core.count()).any { Core.name(it) == "Crosshair" && Core.get(it, Core.ENABLED) == 1 }
        if (!on) {
            crosshair?.let { wm.removeView(it) }
            crosshair = null
            return
        }
        if (crosshair != null) return
        val p = params(dp(24), dp(24), Params.FLAG_NOT_TOUCHABLE)
        p.gravity = Gravity.CENTER
        p.alpha = 0.8f
        val view = Ui.icon(this, R.drawable.ic_m11, Color.WHITE)
        wm.addView(view, p)
        crosshair = view
    }

    /** Hold to zoom. Shown while the Zoom module is on. */
    private fun syncZoomButton() {
        if (Core.get(Bridge.ZOOM, Core.ENABLED) == 0) {
            zoomButton?.let { wm.removeView(it) }
            zoomButton = null
            Bridge.zoom(false)
            return
        }
        if (zoomButton != null) return
        val p = params(dp(52), dp(52))
        p.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        p.x = dp(24)
        p.y = dp(48)
        val view = Ui.icon(this, R.drawable.ic_m10, Color.WHITE, 14)
        view.contentDescription = "Hold to zoom"
        view.background = Ui.box(this, Ui.alpha(Color.BLACK, 45), 26, Ui.alpha(Color.WHITE, 30))
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.alpha = 0.6f
                    Bridge.zoom(true)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.alpha = 1f
                    Bridge.zoom(false)
                }
            }
            true
        }
        wm.addView(view, p)
        zoomButton = view
    }

    // ---- lifecycle ----

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!::prefs.isInitialized) return
        if (panelOpen) applyLayout() else {
            syncHud()
            bubbleX = -1
            bubble?.let { wm.removeView(it) }
            showBubble()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        Bridge.stop()
        if (::wm.isInitialized) {
            if (panelOpen) panel?.let { wm.removeView(it.view) }
            bubble?.let { wm.removeView(it) }
            crosshair?.let { wm.removeView(it) }
            zoomButton?.let { wm.removeView(it) }
            hud.values.forEach { wm.removeView(it.first) }
            hud.clear()
        }
        super.onDestroy()
    }
}
