package com.plus.client

import android.content.Context

class Prefs(context: Context) {
    private val p = context.getSharedPreferences("plus", Context.MODE_PRIVATE)
    private fun put(key: String, value: Int) = p.edit().putInt(key, value).apply()

    var theme: Int
        get() = p.getInt("theme", 0).coerceIn(0, THEMES.lastIndex)
        set(v) = put("theme", v)
    var place: Int // 0 left, 1 center, 2 right
        get() = p.getInt("place", 2)
        set(v) = put("place", v)
    var size: Int // 0 small, 1 medium, 2 large
        get() = p.getInt("size", 1)
        set(v) = put("size", v)
    var opacity: Int
        get() = p.getInt("opacity", 94)
        set(v) = put("opacity", v)
    var animations: Boolean
        get() = p.getBoolean("animations", true)
        set(v) = p.edit().putBoolean("animations", v).apply()
    var notifications: Boolean
        get() = p.getBoolean("notifications", true)
        set(v) = p.edit().putBoolean("notifications", v).apply()
    var name: String // greeted on the launcher
        get() = p.getString("name", "Damz") ?: "Damz"
        set(v) = p.edit().putString("name", v).apply()
    var floating: Boolean
        get() = p.getBoolean("floating", true)
        set(v) = p.edit().putBoolean("floating", v).apply()
    var core: String
        get() = p.getString("core", "") ?: ""
        set(v) = p.edit().putString("core", v).apply()
}
