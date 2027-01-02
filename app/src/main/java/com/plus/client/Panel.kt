package com.plus.client

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Space
import android.widget.Switch

private enum class Screen { HOME, THEMES, SETTINGS, DETAIL }

class Panel(private val host: OverlayService) {
    private val c: Context = host
    private val prefs = host.prefs
    val view = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

    private var screen = Screen.HOME
    private var detail = 0
    private var category = "All"
    private var query = ""
    private var searchOpen = false
    private var scroll: ScrollView? = null
    private var arrow: ImageView? = null
    private var content: LinearLayout? = null

    private val theme get() = THEMES[prefs.theme]
    private fun dp(v: Int) = Ui.dp(c, v)
    private fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

    fun render() {
        val t = theme
        view.removeAllViews()
        view.setPadding(dp(12), dp(12), dp(12), dp(12))
        view.background = Ui.box(c, Ui.alpha(t.bg, prefs.opacity), 30, t.line)
        view.addView(if (screen == Screen.HOME) homeHeader() else subHeader(), lp(-1, dp(44)))
        if (screen == Screen.HOME) view.addView(chips(), lp(-1, dp(34)).apply { topMargin = dp(8) })

        val sv = LayoutInflater.from(c).inflate(R.layout.panel_scroll, view, false) as ScrollView
        if (android.os.Build.VERSION.SDK_INT >= 29) sv.verticalScrollbarThumbDrawable = Ui.box(c, t.accent, 3)
        val inner = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        sv.addView(inner)
        view.addView(sv, lp(-1, 0, 1f).apply { topMargin = dp(10) })
        scroll = sv
        content = inner

        val down = Ui.icon(c, R.drawable.ic_down, t.fg, 6).apply {
            background = Ui.box(c, t.soft, 16)
            setOnClickListener {
                val y = if (sv.canScrollVertically(1)) sv.scrollY + dp(180) else 0
                if (prefs.animations) sv.smoothScrollTo(0, y) else sv.scrollTo(0, y)
            }
        }
        arrow = down
        view.addView(down, lp(-1, dp(32)).apply { topMargin = dp(4) })
        sv.setOnScrollChangeListener { _, _, _, _, _ -> updateArrow() }
        sv.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> sv.post { updateArrow() } }
        fill()
    }

    private fun updateArrow() {
        val sv = scroll ?: return
        val button = arrow ?: return
        val more = sv.canScrollVertically(1)
        val visibility = if (more || sv.canScrollVertically(-1)) View.VISIBLE else View.INVISIBLE
        if (button.visibility != visibility) button.visibility = visibility
        button.setImageResource(if (more) R.drawable.ic_down else R.drawable.ic_up)
        button.contentDescription = if (more) "Scroll down" else "Back to top"
    }

    private fun fill() {
        val box = content ?: return
        box.removeAllViews()
        when (screen) {
            Screen.HOME -> grid(box)
            Screen.THEMES -> themes(box)
            Screen.SETTINGS -> settings(box)
            Screen.DETAIL -> details(box)
        }
        scroll?.post { updateArrow() }
    }

    private fun go(next: Screen) {
        if (searchOpen) {
            keyboard(view, false)
            host.setKeyboard(false)
        }
        searchOpen = false
        query = ""
        screen = next
        render()
    }

    /** Called when the panel window is removed. */
    fun reset() {
        keyboard(view, false)
        searchOpen = false
        query = ""
        screen = Screen.HOME
    }

    private fun keyboard(target: View, show: Boolean) {
        val imm = c.getSystemService(InputMethodManager::class.java)
        if (show) imm.showSoftInput(target, 0) else imm.hideSoftInputFromWindow(target.windowToken, 0)
    }

    // ---- headers ----

    private fun round(icon: Int, label: String, action: () -> Unit) =
        Ui.icon(c, icon, theme.fg, 12).apply {
            background = Ui.box(c, theme.soft, 22)
            contentDescription = label
            setOnClickListener { action() }
        }

    private fun homeHeader(): View {
        val frame = FrameLayout(c)
        frame.addView(ImageView(c).apply {
            setImageResource(R.drawable.ic_logo)
            contentDescription = "Plus+ Client"
        }, FrameLayout.LayoutParams(dp(44), dp(44), Gravity.START))
        val right = LinearLayout(c)
        fun slot() = lp(dp(44), dp(44)).apply { marginStart = dp(6) }
        right.addView(round(R.drawable.ic_palette, "Themes") { go(Screen.THEMES) }, slot())
        right.addView(round(R.drawable.ic_sliders, "Settings") { go(Screen.SETTINGS) }, slot())
        right.addView(Space(c), slot())
        right.addView(round(R.drawable.ic_close, "Close panel") { host.closePanel() }, slot())
        frame.addView(right, FrameLayout.LayoutParams(-2, -2, Gravity.END))
        frame.addView(searchPill(), FrameLayout.LayoutParams(dp(44), dp(44), Gravity.END).apply { marginEnd = dp(50) })
        return frame
    }

    /** A magnifier that grows to the left into a search field. */
    private fun searchPill(): View {
        val t = theme
        val solid = if (t.name == "Light") Color.parseColor("#E3E3EA") else Color.parseColor("#2C2834")
        val pill = LinearLayout(c).apply { background = Ui.box(c, t.soft, 22) }
        val input = EditText(c).apply {
            hint = "Search mods"
            setHintTextColor(t.sub)
            setTextColor(t.fg)
            textSize = 15f
            background = null
            setSingleLine()
            imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN or
                EditorInfo.IME_ACTION_DONE
            isEnabled = false
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    query = s?.toString()?.trim() ?: ""
                    fill()
                }
            })
        }
        val close = Ui.icon(c, R.drawable.ic_close, t.fg, 14).apply {
            contentDescription = "Close search"
            visibility = View.GONE
        }
        val glass = Ui.icon(c, R.drawable.ic_search, t.fg, 12).apply { contentDescription = "Search mods" }

        fun resize(to: Int) {
            val params = pill.layoutParams
            if (!prefs.animations) {
                params.width = to
                pill.layoutParams = params
                return
            }
            ValueAnimator.ofInt(pill.width, to).apply {
                duration = 260
                addUpdateListener {
                    params.width = it.animatedValue as Int
                    pill.layoutParams = params
                }
                start()
            }
        }

        glass.setOnClickListener {
            searchOpen = true
            host.setKeyboard(true)
            pill.background = Ui.box(c, solid, 22)
            input.isEnabled = true
            close.visibility = View.VISIBLE
            resize(dp(host.panelWidthDp() - 76))
            // The window needs a moment to become focusable before the keyboard can open.
            input.postDelayed({
                input.requestFocus()
                keyboard(input, true)
            }, 150)
        }
        close.setOnClickListener {
            searchOpen = false
            input.setText("")
            keyboard(input, false)
            host.setKeyboard(false)
            input.isEnabled = false
            close.visibility = View.GONE
            pill.background = Ui.box(c, t.soft, 22)
            resize(dp(44))
        }
        pill.addView(glass, lp(dp(44), dp(44)))
        pill.addView(input, lp(0, dp(44), 1f))
        pill.addView(close, lp(dp(44), dp(44)))
        return pill
    }

    private fun subHeader(): View {
        val row = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL }
        val title = when (screen) {
            Screen.THEMES -> "Themes"
            Screen.SETTINGS -> "Settings"
            else -> Core.name(detail)
        }
        row.addView(round(R.drawable.ic_back, "Back") { go(Screen.HOME) }, lp(dp(44), dp(44)))
        row.addView(Ui.text(c, title, 18f, theme.fg, true).apply { setPadding(dp(10), 0, 0, 0) }, lp(0, -2, 1f))
        row.addView(round(R.drawable.ic_close, "Close panel") { host.closePanel() }, lp(dp(44), dp(44)))
        return row
    }

    // ---- home ----

    private fun chips(): View {
        val t = theme
        val row = LinearLayout(c)
        val labels = listOf("All", "Favs", "HUD", "Visual", "Move")
        fun paint() {
            for (i in 0 until row.childCount) {
                val chip = row.getChildAt(i) as android.widget.TextView
                val on = labels[i] == category
                chip.background = Ui.box(c, if (on) t.fg else t.soft, 17)
                chip.setTextColor(if (on) t.bg else t.fg)
                chip.isSelected = on
            }
        }
        labels.forEach { label ->
            row.addView(Ui.text(c, label, 12f, t.fg, true).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                setOnClickListener {
                    category = label
                    paint()
                    fill()
                    scroll?.scrollTo(0, 0)
                }
            }, lp(0, -1, 1f).apply { marginEnd = dp(4) })
        }
        paint()
        return row
    }

    private fun grid(box: LinearLayout) {
        val shown = (0 until Core.count()).filter {
            when {
                query.isNotEmpty() -> Core.name(it).contains(query, ignoreCase = true)
                category == "All" -> true
                category == "Favs" -> Core.get(it, Core.FAVORITE) == 1
                else -> Core.category(it) == category
            }
        }
        if (shown.isEmpty()) {
            val message = if (query.isNotEmpty()) "No mods match \"$query\"" else "No favorites yet. Tap ••• on a mod."
            box.addView(Ui.text(c, message, 14f, theme.fg).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(48), 0, dp(48))
            }, lp(-1, -2))
            return
        }
        val columns = intArrayOf(2, 3, 4)[prefs.size]
        shown.chunked(columns).forEach { items ->
            val row = LinearLayout(c)
            for (n in 0 until columns) {
                val cell = if (n < items.size) tile(items[n]) else Space(c)
                row.addView(cell, lp(0, dp(82), 1f).apply { if (n > 0) marginStart = dp(8) })
            }
            box.addView(row, lp(-1, -2).apply { bottomMargin = dp(8) })
        }
    }

    private fun tile(i: Int): View {
        val t = theme
        val tile = FrameLayout(c)
        val icon = Ui.icon(c, MODULE_ICONS[i], t.fg)
        val name = Ui.text(c, Core.name(i), 12f, t.fg, true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val dots = Ui.text(c, "•••", 14f, t.sub, true).apply {
            gravity = Gravity.CENTER
            contentDescription = "Options for ${Core.name(i)}"
            setOnClickListener {
                detail = i
                go(Screen.DETAIL)
            }
        }
        fun paint() {
            val on = Core.get(i, Core.ENABLED) == 1
            val fg = if (on) Color.WHITE else t.fg
            tile.background = Ui.box(c, if (on) t.accent else t.soft, 20)
            icon.setColorFilter(fg)
            name.setTextColor(fg)
            dots.setTextColor(if (on) Color.WHITE else t.sub)
            tile.contentDescription = "${Core.name(i)} ${if (on) "on" else "off"}"
        }
        tile.addView(icon, FrameLayout.LayoutParams(dp(24), dp(24)).apply {
            leftMargin = dp(10)
            topMargin = dp(12)
        })
        tile.addView(name, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            setMargins(dp(10), 0, dp(6), dp(10))
        })
        tile.addView(dots, FrameLayout.LayoutParams(dp(44), dp(40), Gravity.END))
        tile.setOnClickListener {
            host.toggle(i)
            paint()
        }
        paint()
        return tile
    }

    // ---- shared controls ----

    private fun switchRow(label: String, on: Boolean, change: (Boolean) -> Unit): View {
        val t = theme
        return Switch(c).apply {
            text = label
            textSize = 14f
            setTextColor(t.fg)
            isChecked = on
            setPadding(dp(16), 0, dp(10), 0)
            background = Ui.box(c, t.soft, 14)
            val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
            thumbTintList = ColorStateList(states, intArrayOf(Color.WHITE, Color.parseColor("#D1D1D6")))
            trackTintList = ColorStateList(states, intArrayOf(t.accent, Color.parseColor("#8E8E93")))
            setOnCheckedChangeListener { _, checked -> change(checked) }
        }
    }

    private fun addRow(box: LinearLayout, row: View, height: Int = 48) =
        box.addView(row, lp(-1, dp(height)).apply { bottomMargin = dp(6) })

    private fun button(label: String, action: () -> Unit) =
        Ui.text(c, label, 14f, theme.fg, true).apply {
            gravity = Gravity.CENTER
            background = Ui.box(c, theme.soft, 14)
            setOnClickListener { action() }
        }

    private fun slider(box: LinearLayout, label: String, min: Int, max: Int, value: Int, change: (Int) -> Unit) {
        val title = Ui.text(c, "$label $value%", 13f, theme.fg, true)
        val bar = SeekBar(c).apply {
            this.max = max - min
            progress = value - min
            contentDescription = label
            progressTintList = ColorStateList.valueOf(theme.accent)
            thumbTintList = ColorStateList.valueOf(theme.accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    title.text = "$label ${progress + min}%"
                    change(progress + min)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        box.addView(title, lp(-1, -2).apply { topMargin = dp(6) })
        box.addView(bar, lp(-1, dp(40)))
    }

    // ---- themes ----

    private fun themes(box: LinearLayout) {
        val columns = if (prefs.size == 0) 2 else 3
        THEMES.indices.chunked(columns).forEach { items ->
            val row = LinearLayout(c)
            items.forEachIndexed { n, index ->
                val t = THEMES[index]
                val selected = index == prefs.theme
                val card = Ui.text(c, if (selected) "✓ ${t.name}" else t.name, 13f, t.fg, true).apply {
                    gravity = Gravity.CENTER
                    background = Ui.box(c, t.bg, 20, t.accent).apply { setStroke(dp(if (selected) 4 else 1), t.accent) }
                    setOnClickListener {
                        prefs.theme = index
                        render()
                    }
                }
                row.addView(card, lp(0, dp(72), 1f).apply { if (n > 0) marginStart = dp(8) })
            }
            repeat(columns - items.size) { row.addView(Space(c), lp(0, 1, 1f)) }
            box.addView(row, lp(-1, -2).apply { bottomMargin = dp(8) })
        }
        slider(box, "Panel opacity", 60, 100, prefs.opacity) {
            prefs.opacity = it
            view.background = Ui.box(c, Ui.alpha(theme.bg, it), 30, theme.line)
        }
    }

    // ---- settings ----

    private fun segmented(box: LinearLayout, title: String, options: List<String>, selected: Int, pick: (Int) -> Unit) {
        val t = theme
        box.addView(Ui.text(c, title, 12f, t.fg, true), lp(-1, -2).apply { bottomMargin = dp(4) })
        val row = LinearLayout(c).apply {
            background = Ui.box(c, t.soft, 14)
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        options.forEachIndexed { n, label ->
            row.addView(Ui.text(c, label, 13f, if (n == selected) Color.WHITE else t.fg, true).apply {
                gravity = Gravity.CENTER
                isSelected = n == selected
                if (n == selected) background = Ui.box(c, t.accent, 11)
                setOnClickListener { pick(n) }
            }, lp(0, -1, 1f))
        }
        addRow(box, row, 46)
    }

    private fun settings(box: LinearLayout) {
        segmented(box, "Panel position", listOf("Left", "Center", "Right"), prefs.place) {
            prefs.place = it
            host.applyLayout()
            fill()
        }
        segmented(box, "Panel size", listOf("Small", "Medium", "Large"), prefs.size) {
            prefs.size = it
            host.applyLayout()
            fill()
        }
        addRow(box, switchRow("Animations", prefs.animations) { prefs.animations = it })
        addRow(box, switchRow("Notifications", prefs.notifications) { prefs.notifications = it })
        addRow(box, button("Reset HUD layout") { host.resetHud() })
        addRow(box, button("Turn off all mods") { host.allOff() })
    }

    // ---- one module ----

    private fun details(box: LinearLayout) {
        val i = detail
        val status = Bridge.status(i)
            ?: if (Core.isWorking(i)) null else "Not connected to Minecraft yet. Settings are saved."
        if (status != null) {
            box.addView(Ui.text(c, status, 12f, theme.sub),
                lp(-1, -2).apply { bottomMargin = dp(8) })
        }
        addRow(box, switchRow("Enabled", Core.get(i, Core.ENABLED) == 1) {
            if ((Core.get(i, Core.ENABLED) == 1) != it) host.toggle(i)
        })
        addRow(box, switchRow("Favorite", Core.get(i, Core.FAVORITE) == 1) {
            Core.set(i, Core.FAVORITE, if (it) 1 else 0)
            host.persist()
        })
        fun save(field: Int, value: Int) {
            Core.set(i, field, value)
            host.persist()
            host.syncHud()
        }
        if (Core.isHud(i)) {
            slider(box, "Size", 80, 160, Core.get(i, Core.SIZE)) { save(Core.SIZE, it) }
            slider(box, "Background", 0, 100, Core.get(i, Core.BACKGROUND)) { save(Core.BACKGROUND, it) }
            val row = LinearLayout(c)
            HUD_COLORS.forEachIndexed { n, (label, color) ->
                val selected = Core.get(i, Core.COLOR) == n
                val dot = View(c).apply {
                    background = Ui.box(c, color, 16).apply { if (selected) setStroke(dp(3), theme.accent) }
                }
                val cell = FrameLayout(c).apply {
                    contentDescription = label
                    isSelected = selected
                    addView(dot, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
                    setOnClickListener {
                        save(Core.COLOR, n)
                        fill()
                    }
                }
                row.addView(cell, lp(0, dp(44), 1f))
            }
            box.addView(row, lp(-1, -2))
        } else {
            slider(box, "Strength", 0, 100, Core.get(i, Core.STRENGTH)) { save(Core.STRENGTH, it) }
        }
    }
}
