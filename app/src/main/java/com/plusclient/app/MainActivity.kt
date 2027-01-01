package com.plusclient.app

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Theme(val name: String, val bg: Color, val s: Color, val s2: Color, val tx: Color, val on: Color, val ot: Color)
fun c(v: Long) = Color(0xFF000000 or v)
val THEMES = listOf(
    Theme("Gelap", c(0x17141f), c(0x26222f), c(0x37323f), Color.White, Color.White, c(0x14101c)),
    Theme("AMOLED", Color.Black, c(0x121214), c(0x26262b), Color.White, Color.White, Color.Black),
    Theme("Terang", c(0xf2f2f7), Color.White, c(0xdedee6), c(0x15121c), c(0x2a2533), Color.White),
    Theme("Ungu", c(0x241047), c(0x351a66), c(0x4b2a86), Color.White, c(0xe9dcff), c(0x241047))
)
val ACCENTS = listOf(c(0x8e3af0), c(0x0a84ff), c(0xff2d75), c(0x30a14e), c(0xe8710a))

class AppState {
    var screen by mutableStateOf("load")
    var cat by mutableStateOf("HUD")
    var theme by mutableStateOf(0)
    var accent by mutableStateOf(ACCENTS[0])
    var open by mutableStateOf(true)
    var editing by mutableStateOf(false)
    var float by mutableStateOf(true)
    var search by mutableStateOf(false)
    var query by mutableStateOf("")
    var detail by mutableStateOf<String?>(null)
    val on = mutableStateMapOf("FPS Counter" to true, "Koordinat" to true)
    val fav = mutableStateMapOf("FPS Counter" to true, "Zoom" to true)
    val size = mutableStateMapOf<String, Float>()
    val back = mutableStateMapOf<String, Float>()
    val pos = mutableStateMapOf<String, Offset>()
    val t get() = THEMES[theme]
    fun go(target: String, category: String = cat) {
        screen = target; cat = category; open = true; editing = false
        search = false; query = ""; detail = null
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Kunci landscape
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        // Isi sampai area kamera (notch / punch hole)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        setContent { App() }
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }
}

@Composable
fun App() {
    val a = remember { AppState() }
    BoxWithConstraints(Modifier.fillMaxSize().background(a.t.bg), Alignment.Center) {
        // Kanvas desain 844x390 yang diskalakan ke ukuran layar
        val scale = with(LocalDensity.current) { minOf(maxWidth.toPx() / 844f, maxHeight.toPx() / 390f) }
        CompositionLocalProvider(LocalDensity provides Density(scale, 1f)) {
            Box(Modifier.size(844.dp, 390.dp).clip(RoundedCornerShape(0.dp))) {
                when (a.screen) {
                    "load" -> Loading(a)
                    "home" -> Home(a)
                    else -> Game(a)
                }
            }
        }
    }
}

@Composable
fun Txt(text: String, color: Color, size: Int = 14, bold: Boolean = false) =
    Text(text, color = color, fontSize = size.sp, lineHeight = (size * 1.25f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

@Composable
fun Ico(name: String, color: Color, size: Int = 20) {
    val data = ICONS.getValue(name)
    val fill = remember(name) { PathParser().parsePathString(data.first).toPath() }
    val line = remember(name) { PathParser().parsePathString(data.second).toPath() }
    Canvas(Modifier.size(size.dp)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(fill, color, alpha = .35f)
            drawPath(line, color, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

fun Modifier.card(color: Color, radius: Int = 22) = clip(RoundedCornerShape(radius.dp)).background(color)

@Composable
fun Pill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier, click: () -> Unit) =
    Box(modifier.card(bg, 18).clickable(onClick = click).padding(horizontal = 18.dp, vertical = 11.dp), Alignment.Center) {
        Txt(text, fg, bold = true)
    }

@Composable
fun Round(icon: String, a: AppState, click: () -> Unit) =
    Box(Modifier.size(38.dp).card(a.t.s2, 19).clickable(onClick = click), Alignment.Center) { Ico(icon, a.t.tx) }

@Composable
fun Logo(size: Int) = Image(painterResource(R.drawable.icon), "Plus+", Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)))

@Composable
fun Loading(a: AppState) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2200)); a.go("home") }
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Logo(130)
        Txt("Plus+ Client", a.t.tx, 30, true)
        Spacer(Modifier.height(14.dp))
        Box(Modifier.width(240.dp).height(6.dp).card(a.t.s2, 3)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress.value).background(a.accent))
        }
        Txt("Menyiapkan menu…", a.t.tx, 12)
    }
}

@Composable
fun Home(a: AppState) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { delay(5000); now = Date() } }
    fun fmt(p: String) = SimpleDateFormat(p, Locale("id", "ID")).format(now)
    val hour = fmt("H").toInt()
    val greet = if (hour < 11) "pagi" else if (hour < 15) "siang" else if (hour < 18) "sore" else "malam"
    val tx = a.t.tx
    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 20.dp), Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column { Txt("Selamat $greet", tx, 12); Txt("Damz", tx, 18, true) }
            Logo(44)
        }
        Row(Modifier.height(228.dp), Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().card(a.accent, 24).padding(18.dp), Arrangement.Center) {
                Txt("Bedrock 26.71", Color.White, 12)
                Txt("Siap main,\nDamz?", Color.White, 30, true)
                Spacer(Modifier.height(20.dp))
                Pill("▶  Main Minecraft", Color.White, Color.Black) { a.go("game", "HUD") }
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) {
                Row(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight().card(a.t.s).padding(16.dp), Arrangement.Center) {
                        Txt(fmt("EEEE"), tx, 12); Txt(fmt("HH.mm"), tx, 30, true); Txt(fmt("d MMMM yyyy"), tx, 12)
                    }
                    Column(Modifier.weight(1f).fillMaxHeight().card(a.t.s).padding(16.dp), Arrangement.Center) {
                        Txt("${a.on.size}", tx, 30, true); Txt("Modul aktif", tx, 12)
                    }
                }
                Row(Modifier.fillMaxWidth().height(100.dp).card(a.t.s).clickable { a.float = !a.float }.padding(16.dp),
                    Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column { Txt("Menu melayang", tx, bold = true); Txt("Tombol P+ di dalam game", tx, 12) }
                    Box(Modifier.size(51.dp, 31.dp).card(if (a.float) c(0x34c759) else a.t.s2, 16).padding(2.dp),
                        if (a.float) Alignment.CenterEnd else Alignment.CenterStart) {
                        Box(Modifier.size(27.dp).card(Color.White, 14))
                    }
                }
            }
        }
        Row(Modifier.align(Alignment.CenterHorizontally).card(a.t.s, 26).padding(6.dp), Arrangement.spacedBy(4.dp)) {
            Pill("Beranda", a.accent, Color.White) {}
            Pill("Modul", a.t.s, tx) { a.go("game", "HUD") }
            Pill("Setting", a.t.s, tx) { a.go("game", "Setting") }
        }
    }
}

@Composable
fun Game(a: AppState) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().weight(.56f).background(c(0x79a9ee)))
        Box(Modifier.fillMaxWidth().weight(.08f).background(c(0x5d9447)))
        Box(Modifier.fillMaxWidth().weight(.36f).background(c(0x765138)))
    }
    MODS.filter { it.hud.isNotEmpty() && a.on[it.name] == true }.forEachIndexed { i, m ->
        val start = Offset(if (i % 2 == 0) 12f else 710f, 12f + (i / 2) * 40f)
        val p = a.pos[m.name] ?: start
        val k = (a.size[m.name] ?: 100f) / 100f
        Box(Modifier.offset(p.x.dp, p.y.dp)
            .card(Color.Black.copy(alpha = (a.back[m.name] ?: 55f) / 100f), 12)
            .pointerInput(m.name, a.editing) {
                if (a.editing) detectDragGestures { change, d ->
                    change.consume()
                    val n = (a.pos[m.name] ?: start) + d / density
                    a.pos[m.name] = Offset(n.x.coerceIn(0f, 780f), n.y.coerceIn(0f, 355f))
                }
            }.padding((12 * k).dp, (6 * k).dp)) { Txt(m.hud, Color.White, (14 * k).toInt(), true) }
    }
    when {
        a.editing -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.BottomCenter) {
            Pill("Selesai atur HUD", a.t.bg, a.t.tx) { a.editing = false; a.open = true }
        }
        a.open -> Panel(a)
        else -> Box(Modifier.fillMaxSize().padding(14.dp), if (a.float) Alignment.CenterEnd else Alignment.BottomEnd) {
            if (a.float) Box(Modifier.size(58.dp).card(a.t.bg, 20).clickable { a.open = true }, Alignment.Center) { Logo(44) }
            else Pill("Launcher", a.t.bg, a.t.tx) { a.go("home") }
        }
    }
    a.detail?.let { Detail(a, it) }
}

@Composable
fun Panel(a: AppState) {
    val t = a.t
    Row(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 12.dp).card(t.bg, 32).padding(10.dp),
        Arrangement.spacedBy(10.dp)) {
        Column(Modifier.width(150.dp).fillMaxHeight().card(t.s, 24).padding(10.dp), Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Logo(36); Txt("Plus+", t.tx, 16, true) }
            listOf("Favorit", "HUD", "Visual", "Gerak", "Setting").forEach { name ->
                val sel = a.cat == name
                val fg = if (sel) Color.White else t.tx
                Row(Modifier.fillMaxWidth().card(if (sel) a.accent else t.s, 13)
                    .clickable { a.cat = name; a.search = false; a.query = "" }.padding(10.dp, 8.dp),
                    Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico(name, fg); Txt(name, fg) }
            }
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Txt(a.cat, t.tx, 20, true) }
                Search(a)
                Round("edit", a) { a.open = false; a.editing = true }
                Round("close", a) { a.open = false }
            }
            if (a.cat == "Setting" && a.query.isEmpty()) Settings(a) else Modules(a)
        }
    }
}

@Composable
fun Search(a: AppState) {
    val width by animateDpAsState(if (a.search) 320.dp else 38.dp, label = "search")
    val focus = remember { FocusRequester() }
    // Kotak menempel di kanan, jadi melebarnya ke kiri
    Row(Modifier.width(width).height(38.dp).card(a.t.s2, 19), Arrangement.End, Alignment.CenterVertically) {
        if (a.search) {
            BasicTextField(a.query, { a.query = it }, Modifier.weight(1f).padding(start = 16.dp).focusRequester(focus),
                singleLine = true, textStyle = TextStyle(color = a.t.tx, fontSize = 14.sp),
                cursorBrush = SolidColor(a.accent))
            LaunchedEffect(Unit) { focus.requestFocus() }
        }
        Round("search", a) { a.search = !a.search; a.query = "" }
    }
}

@Composable
fun Modules(a: AppState) {
    val t = a.t
    val list = MODS.filter {
        if (a.query.isNotEmpty()) it.name.contains(a.query, true)
        else if (a.cat == "Favorit") a.fav[it.name] == true else it.cat == a.cat
    }
    if (list.isEmpty()) Txt("Belum ada modul di sini. Cari kata lain atau tambah favorit.", t.tx)
    LazyVerticalGrid(GridCells.Fixed(4), Modifier.clip(RoundedCornerShape(20.dp)),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(list, key = { it.name }) { m ->
            val on = a.on[m.name] == true
            val fg = if (on) t.ot else t.tx
            Box(Modifier.height(96.dp).card(if (on) t.on else t.s)
                .clickable { if (on) a.on.remove(m.name) else a.on.put(m.name, true) }) {
                Column(Modifier.fillMaxSize().padding(11.dp), Arrangement.SpaceBetween) {
                    Box(Modifier.size(36.dp).card(if (on) a.accent else t.s2, 18), Alignment.Center) {
                        Ico(m.name, if (on) Color.White else t.tx, 22)
                    }
                    Column { Txt(m.name, fg, 13, true); Txt(m.desc, fg.copy(alpha = .65f), 11) }
                }
                Box(Modifier.align(Alignment.TopEnd).size(42.dp).clickable { a.detail = m.name }, Alignment.Center) {
                    Txt("•••", fg.copy(alpha = .6f), bold = true)
                }
            }
        }
    }
}

@Composable
fun Settings(a: AppState) {
    val t = a.t
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Pill("Kembali ke launcher", t.s2, t.tx, Modifier.fillMaxWidth()) { a.go("home") }
        Txt("Tema", t.tx, bold = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            THEMES.forEachIndexed { i, th ->
                Pill(th.name, th.bg, th.tx, Modifier.weight(1f)
                    .border(2.dp, if (i == a.theme) a.accent else t.s2, RoundedCornerShape(18.dp))) { a.theme = i }
            }
        }
        Txt("Warna aksen", t.tx, bold = true)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ACCENTS.forEach { col -> Box(Modifier.size(40.dp).card(col, 20).clickable { a.accent = col }) }
        }
    }
}

@Composable
fun Detail(a: AppState, name: String) {
    val t = a.t
    Box(Modifier.fillMaxSize().padding(52.dp, 24.dp), Alignment.CenterEnd) {
        Column(Modifier.width(300.dp).fillMaxHeight().card(t.s, 28)
            .pointerInput(Unit) { detectTapGestures { } }.padding(18.dp), Arrangement.spacedBy(6.dp)) {
            Txt(name, t.tx, 20, true)
            Txt("Ukuran HUD", t.tx)
            Slider(a.size[name] ?: 100f, { a.size[name] = it }, valueRange = 70f..150f)
            Txt("Latar HUD", t.tx)
            Slider(a.back[name] ?: 55f, { a.back[name] = it }, valueRange = 0f..100f)
            Pill(if (a.fav[name] == true) "Hapus dari favorit" else "Tambah ke favorit", t.s2, t.tx, Modifier.fillMaxWidth()) {
                if (a.fav[name] == true) a.fav.remove(name) else a.fav.put(name, true)
            }
            Spacer(Modifier.weight(1f))
            Pill("Selesai", a.accent, Color.White, Modifier.fillMaxWidth()) { a.detail = null }
        }
    }
}
