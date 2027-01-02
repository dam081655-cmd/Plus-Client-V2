package com.plus.client

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        root.addView(ImageView(this).apply { setImageResource(R.drawable.ic_logo) },
            LinearLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 160)))
        root.addView(Ui.text(this, "Plus+ Client v2", 24f, bold = true))
        root.addView(Ui.text(this, "Minecraft Bedrock 26.71", 13f, THEMES[0].sub))
        root.addView(button("Open menu") { openOverlay() })
        root.addView(button("Play Minecraft") { openMinecraft() })
        root.addView(button("Close menu") { stopService(Intent(this, OverlayService::class.java)) })
        setContentView(root)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        setTextColor(Color.WHITE)
        background = Ui.box(context, THEMES[0].accent)
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(Ui.dp(context, 240), Ui.dp(context, 48))
            .apply { topMargin = Ui.dp(context, 12) }
    }

    private fun openOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            toast("Allow \"display over other apps\" first")
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java))
    }

    private fun openMinecraft() {
        val game = packageManager.getLaunchIntentForPackage("com.mojang.minecraftpe")
        if (game != null) startActivity(game) else toast("Minecraft is not installed")
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
