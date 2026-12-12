package com.tt990.launcher.theme

import android.graphics.Path

/**
 * A pixel icon on a small square grid (12x12 for apps, 7x7 for status glyphs).
 * Drawn as layers: [dark] in ink, then [light] in the light colour, then [key] in ink on top.
 */
class PixelIcon(val grid: Int, dark: String, light: String = "", key: String = "") {
    val dark: Path = parse(dark)
    val light: Path = parse(light)
    val key: Path = parse(key)

    companion object {
        private val TOKEN = Regex("[MmHhVvZz]|-?\\d+(?:\\.\\d+)?")

        /** Parses the subset of SVG path syntax the icons use: M, h, v, z (plus H, V, m). */
        fun parse(d: String): Path {
            val p = Path()
            if (d.isBlank()) return p
            val t = TOKEN.findAll(d).map { it.value }.toList()
            var i = 0
            var x = 0f; var y = 0f; var sx = 0f; var sy = 0f
            fun num() = t[i++].toFloat()
            while (i < t.size) {
                when (t[i++]) {
                    "M" -> { x = num(); y = num(); sx = x; sy = y; p.moveTo(x, y) }
                    "m" -> { x += num(); y += num(); sx = x; sy = y; p.moveTo(x, y) }
                    "h" -> { x += num(); p.lineTo(x, y) }
                    "H" -> { x = num(); p.lineTo(x, y) }
                    "v" -> { y += num(); p.lineTo(x, y) }
                    "V" -> { y = num(); p.lineTo(x, y) }
                    "z", "Z" -> { p.close(); x = sx; y = sy }
                }
            }
            return p
        }
    }
}

object PixelIcons {
    val phone = PixelIcon(12, "M3 1h6v10h-6z",
        "M4 2h4v3h-4z M4 6h1v1h-1z M7 6h1v1h-1z M4 8h1v1h-1z M7 8h1v1h-1z")
    val text = PixelIcon(12, "M1 3h10v1h-10z M1 9h10v1h-10z M1 3h1v7h-1z M10 3h1v7h-1z M2 4h1v1h-1z M3 5h1v1h-1z M4 6h1v1h-1z M5 7h2v1h-2z M7 6h1v1h-1z M8 5h1v1h-1z M9 4h1v1h-1z")
    val contacts = PixelIcon(12, "M4 1h4v1h1v3h-1v1h-4v-1h-1v-3h1z M2 7h8v1h1v3h-10v-3h1z",
        "M5 3h1v1h-1z M7 3h1v1h-1z")
    val camera = PixelIcon(12, "M4 2h4v1h3v8h-10v-8h3z",
        "M5 4h2v1h1v2h-1v1h-2v-1h-1v-2h1z", "M5 5h2v2h-2z")
    val music = PixelIcon(12, "M5 1h6v2h-5v6h-1z M10 3h1v5h-1z M2 8h4v3h-4z M7 7h4v3h-4z")
    val map = PixelIcon(12, "M4 1h4v1h1v1h1v4h-1v1h-1v1h-1v2h-2v-2h-1v-1h-1v-1h-1v-4h1v-1h1z",
        "M5 3h2v2h-2z")
    val alarm = PixelIcon(12, "M4 1h4v1h2v2h1v4h-1v2h-2v1h-4v-1h-2v-2h-1v-4h1v-2h2z",
        "M4 3h4v1h1v4h-1v1h-4v-1h-1v-4h1z", "M6 4h1v3h-1z M7 6h1v1h-1z")
    val calendar = PixelIcon(12, "M1 2h10v9h-10z", "M2 5h8v5h-8z",
        "M3 1h1v2h-1z M8 1h1v2h-1z M3 6h1v1h-1z M5 6h1v1h-1z M7 6h1v1h-1z M3 8h1v1h-1z M5 8h1v1h-1z")
    val settings = PixelIcon(12, "M1 2h10v1h-10z M1 6h10v1h-10z M1 10h10v1h-10z M3 1h2v3h-2z M7 5h2v3h-2z M4 9h2v3h-2z")
    val torch = PixelIcon(12, "M2 1h8v3h-1v1h-1v6h-4v-6h-1v-1h-1z",
        "M3 2h6v1h-6z M5 6h2v2h-2z")
    val palette = PixelIcon(12, "M3 1h6v1h2v2h1v5h-2v-1h-2v2h1v2h-6v-1h-2v-2h-1v-6h1v-1h2z",
        "M3 4h2v2h-2z M7 3h2v2h-2z M3 7h2v2h-2z")
    val star12 = PixelIcon(12, "M5 1h2v2h-2z M4 3h4v1h-4z M0 4h12v1h-12z M1 5h10v1h-10z M2 6h8v1h-8z M3 7h6v2h-6z M2 9h3v1h-3z M7 9h3v1h-3z M1 10h3v1h-3z M8 10h3v1h-3z")
    val bell12 = PixelIcon(12, "M5 1h2v1h2v1h1v5h1v1h-10v-1h1v-5h1v-1h2z M5 10h2v1h-2z")
    val keypad = PixelIcon(12, "M1 1h2v2h-2z M5 1h2v2h-2z M9 1h2v2h-2z M1 5h2v2h-2z M5 5h2v2h-2z M9 5h2v2h-2z M1 9h2v2h-2z M5 9h2v2h-2z M9 9h2v2h-2z")

    /** 2s launcher logo: an 8x7 pixel spider. */
    val spider = PixelIcon(8,
        "M0 0h1v1h-1z M7 0h1v1h-1z M1 1h1v1h-1z M3 1h2v1h-2z M6 1h1v1h-1z " +
        "M0 2h1v1h-1z M2 2h4v1h-4z M7 2h1v1h-1z M1 3h6v1h-6z " +
        "M0 4h1v1h-1z M2 4h4v1h-4z M7 4h1v1h-1z M1 5h1v1h-1z M3 5h2v1h-2z M6 5h1v1h-1z " +
        "M0 6h1v1h-1z M7 6h1v1h-1z")

    // Ringer mode glyphs (7x7). Mute = bell with a light slash.
    val bell = PixelIcon(7, "M3 0h1v1h-1z M2 1h3v1h-3z M1 2h5v3h-5z M0 5h7v1h-7z M3 6h1v1h-1z")
    val vibrate = PixelIcon(7, "M2 0h3v7h-3z M0 2h1v3h-1z M6 2h1v3h-1z", "M3 1h1v4h-1z")
    val mute = PixelIcon(7, "M3 0h1v1h-1z M2 1h3v1h-3z M1 2h5v3h-5z M0 5h7v1h-7z M3 6h1v1h-1z",
        "M1 1h1v1h-1z M2 2h1v1h-1z M3 3h1v1h-1z M4 4h1v1h-1z M5 5h1v1h-1z")

    // Status strip glyphs (7x7).
    val wifi = PixelIcon(7, "M1 0h5v1h-5z M0 1h1v1h-1z M6 1h1v1h-1z M2 2h3v1h-3z M1 3h1v1h-1z M5 3h1v1h-1z M2 5h3v2h-3z")
    val bluetooth = PixelIcon(7, "M3 0h1v7h-1z M4 0h1v1h-1z M5 1h1v1h-1z M4 2h1v1h-1z M4 4h1v1h-1z M5 5h1v1h-1z " +
        "M4 6h1v1h-1z M1 1h1v1h-1z M2 2h1v1h-1z M2 4h1v1h-1z M1 5h1v1h-1z")
    val bolt = PixelIcon(7, "M4 0h2v1h-2z M3 1h2v1h-2z M2 2h2v1h-2z M1 3h5v1h-5z M3 4h2v1h-2z M2 5h2v1h-2z M1 6h2v1h-2z")

    val antenna = PixelIcon(7, "M3 0h1v7h-1z M0 0h7v1h-7z M1 1h1v1h-1z M5 1h1v1h-1z")
    val battery = PixelIcon(7, "M2 0h3v1h1v6h-5v-6h1z")

    /** Status-strip battery: the outline with 0-4 filled rows (1-25% = 1 row ... 76-100% = 4). */
    private val batteryLevels = (0..4).map { n ->
        PixelIcon(7, "M2 0h3v1h1v6h-5v-6h1z", if (n < 4) "M2 2h3v${4 - n}h-3z" else "")
    }
    fun batteryLevel(pct: Int) = batteryLevels[((pct + 24) / 25).coerceIn(0, 4)]
}
