package com.tt990.launcher.theme

import android.graphics.Color

/** A backlight colour for the LCD theme: 4 shades plus the 3 backlight gradient stops. */
class LcdPalette(
    val name: String,
    l0: String, l1: String, l2: String, ink: String,
    back0: String, back1: String, back2: String,
) {
    val l0 = Color.parseColor(l0)
    val l1 = Color.parseColor(l1)
    val l2 = Color.parseColor(l2)
    val ink = Color.parseColor(ink)
    val back = intArrayOf(Color.parseColor(back0), Color.parseColor(back1), Color.parseColor(back2))

    companion object {
        val ALL = listOf(
            LcdPalette("Lavender", "#DCD8EA", "#ADA7CC", "#6F6896", "#2B2645", "#E8E5F3", "#D6D2E8", "#BDB7D6"),
            LcdPalette("Green", "#C7D59F", "#8FA36A", "#4F6B3A", "#1E3326", "#D6E2AC", "#C3D197", "#A6B57C"),
            LcdPalette("Amber", "#FFD9A0", "#E0A458", "#9A5C22", "#3D1E08", "#FFE6B8", "#FFD38F", "#E9B670"),
            LcdPalette("Blue", "#C6E2F5", "#86B4D8", "#3F6E9A", "#0E2440", "#D8EDFA", "#C2DEF2", "#A1C6E4"),
            LcdPalette("Grey", "#D4D6CF", "#A3A69C", "#62655C", "#25271F", "#E0E2DA", "#CDD0C6", "#B1B4A9"),
        )
    }
}
