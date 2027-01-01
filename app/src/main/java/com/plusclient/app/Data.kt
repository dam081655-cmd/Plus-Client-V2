package com.plusclient.app

data class Mod(val name: String, val desc: String, val cat: String, val hud: String)

val MODS = listOf(
    Mod("FPS Counter", "Lihat FPS", "HUD", "60 FPS"),
    Mod("CPS Counter", "Klik per detik", "HUD", "0 CPS"),
    Mod("Keystrokes", "Tombol ditekan", "HUD", "W A S D"),
    Mod("Koordinat", "Posisi XYZ", "HUD", "XYZ 0 64 0"),
    Mod("Kompas", "Arah hadap", "HUD", "N · 0°"),
    Mod("Jam", "Waktu HP", "HUD", "18:09"),
    Mod("Ping", "Delay server", "HUD", "0 ms"),
    Mod("Baterai", "Sisa baterai", "HUD", "Baterai 100%"),
    Mod("Armor HUD", "Durability armor", "HUD", "Armor 100%"),
    Mod("Potion HUD", "Efek aktif", "HUD", "Speed 1:30"),
    Mod("Zoom", "Perbesar layar", "Visual", ""),
    Mod("Crosshair", "Titik bidik", "Visual", ""),
    Mod("Fullbright", "Layar terang", "Visual", ""),
    Mod("Motion Blur", "Gerakan halus", "Visual", ""),
    Mod("Low Fire", "Api lebih rendah", "Visual", ""),
    Mod("No Hurt Cam", "Layar anti goyang", "Visual", ""),
    Mod("Toggle Sprint", "Lari terus", "Gerak", "Sprint ON"),
    Mod("Toggle Sneak", "Jongkok terus", "Gerak", "Sneak ON"),
)

// Ikon: (isian tipis, garis), ukuran 24x24
val ICONS = mapOf(
    "FPS Counter" to ("M3 17a9 9 0 0 1 18 0z" to "M3 17a9 9 0 0 1 18 0M12 17l4-5M3 17h18"),
    "CPS Counter" to ("M10 10l10 4-4.500 1.500L14 20z" to "M10 10l10 4-4.500 1.500L14 20zM9 3v3M3 9h3M4.800 4.800L7 7M13.500 5L12 7M5 13.500L7 12"),
    "Keystrokes" to ("M11 3h2a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2zM4 13h2a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2zM11 13h2a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2zM18 13h2a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2z" to "M11 3h2a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2zM4 13h2a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2zM11 13h2a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2zM18 13h2a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-3a2 2 0 0 1 2 -2z"),
    "Koordinat" to ("M12 22s7-6.500 7-12a7 7 0 0 0-14 0c0 5.500 7 12 7 12z" to "M12 22s7-6.500 7-12a7 7 0 0 0-14 0c0 5.500 7 12 7 12zM9.5 10a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0z"),
    "Kompas" to ("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z" to "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0zM16 8l-2.500 5.500L8 16l2.500-5.500z"),
    "Jam" to ("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z" to "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0zM12 7v5l3.500 2"),
    "Ping" to ("M10.5 19a1.5 1.5 0 1 0 3.0 0a1.5 1.5 0 1 0 -3.0 0z" to "M10.5 19a1.5 1.5 0 1 0 3.0 0a1.5 1.5 0 1 0 -3.0 0zM8.500 15.500a5 5 0 0 1 7 0M5.500 12a9.500 9.500 0 0 1 13 0M2.500 8.500a14 14 0 0 1 19 0"),
    "Baterai" to ("M6 10h7a1 1 0 0 1 1 1v2a1 1 0 0 1 -1 1h-7a1 1 0 0 1 -1 -1v-2a1 1 0 0 1 1 -1z" to "M5 7h11a3 3 0 0 1 3 3v4a3 3 0 0 1 -3 3h-11a3 3 0 0 1 -3 -3v-4a3 3 0 0 1 3 -3zM22 11v2"),
    "Armor HUD" to ("M12 3l8 3v5c0 5-3.5 8.5-8 10-4.500-1.500-8-5-8-10V6z" to "M12 3l8 3v5c0 5-3.5 8.5-8 10-4.500-1.500-8-5-8-10V6zM9 12l2 2 4-4"),
    "Potion HUD" to ("M7 15h10l2 3.500a1.700 1.700 0 0 1-1.500 2.500h-11A1.700 1.700 0 0 1 5 18.500z" to "M9 3h6M10 3v6l-5 9.500a1.700 1.700 0 0 0 1.500 2.500h11a1.700 1.700 0 0 0 1.500-2.500L14 9V3M7.500 14h9"),
    "Zoom" to ("M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0z" to "M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0zM16 16l5 5M8 11h6M11 8v6"),
    "Crosshair" to ("M5 12a7 7 0 1 0 14 0a7 7 0 1 0 -14 0z" to "M5 12a7 7 0 1 0 14 0a7 7 0 1 0 -14 0zM12 2v6M12 16v6M2 12h6M16 12h6"),
    "Fullbright" to ("M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z" to "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0zM12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.500 1.500M17.500 17.500L19 19M5 19l1.500-1.500M17.500 6.500L19 5"),
    "Motion Blur" to ("M11 12a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z" to "M11 12a5 5 0 1 0 10 0a5 5 0 1 0 -10 0zM2 8h7M3 12h5M2 16h7"),
    "Low Fire" to ("M12 3c1 4 6 6 6 11a6 6 0 0 1-12 0c0-3 2-4 3-6 1 1 1 2 1 3 2-2 3-5 2-8z" to "M12 3c1 4 6 6 6 11a6 6 0 0 1-12 0c0-3 2-4 3-6 1 1 1 2 1 3 2-2 3-5 2-8z"),
    "No Hurt Cam" to ("M5 6h7a3 3 0 0 1 3 3v6a3 3 0 0 1 -3 3h-7a3 3 0 0 1 -3 -3v-6a3 3 0 0 1 3 -3z" to "M5 6h7a3 3 0 0 1 3 3v6a3 3 0 0 1 -3 3h-7a3 3 0 0 1 -3 -3v-6a3 3 0 0 1 3 -3zM15 10l7-3v10l-7-3"),
    "Toggle Sprint" to ("M13 4a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z" to "M13 4a2 2 0 1 0 4 0a2 2 0 1 0 -4 0zM13 8l-2 6 4 3v5M11 14l-3 6H4M13 8l3 4h4M13 8L8 9l-2 4"),
    "Toggle Sneak" to ("M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z" to "M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0zM12 10l-4 4 6 2-2 5M8 14l-3 7M12 10l3 4h4"),
    "Favorit" to ("M12 3l2.700 5.600 6.100.8-4.500 4.200 1.100 6.100L12 16.800l-5.400 2.900 1.100-6.100-4.500-4.200 6.100-.8z" to "M12 3l2.700 5.600 6.100.8-4.500 4.200 1.100 6.100L12 16.800l-5.400 2.900 1.100-6.100-4.500-4.200 6.100-.8z"),
    "HUD" to ("M5 4h4a2 2 0 0 1 2 2v1a2 2 0 0 1 -2 2h-4a2 2 0 0 1 -2 -2v-1a2 2 0 0 1 2 -2z" to "M6 3h12a4 4 0 0 1 4 4v10a4 4 0 0 1 -4 4h-12a4 4 0 0 1 -4 -4v-10a4 4 0 0 1 4 -4zM7 7h3a1 1 0 0 1 1 1v1a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-1a1 1 0 0 1 1 -1zM14 17h4"),
    "Visual" to ("M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z" to "M2 12s3.500-7 10-7 10 7 10 7-3.500 7-10 7S2 12 2 12zM9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z"),
    "Gerak" to ("M13 2L4 14h7l-1 8 9-12h-7z" to "M13 2L4 14h7l-1 8 9-12h-7z"),
    "Setting" to ("M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z" to "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM10.5 2h3l.5 3 2 1 2.700-1.500 2 2L19.200 9.200l.8 2 2 .8v3l-3 .5-1 2 1.500 2.700-2 2-2.700-1.500-2 .8-.8 2h-3l-.5-3-2-1-2.700 1.500-2-2L5.300 16l-.8-2-2.500-.5v-3l3-.5 1-2-1.500-2.700 2-2L9.200 4.800l.8-.8z"),
    "search" to ("" to "M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14zM16 16l5 5"),
    "edit" to ("" to "M4 20l1-5L16 4a2.800 2.800 0 0 1 4 4L9 19zM14 6l4 4"),
    "close" to ("" to "M6 6l12 12M18 6L6 18"),
)
