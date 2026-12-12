package com.tt990.launcher.theme

import android.graphics.Color

/** The 8 teletext colours (black background plus 7). Variants remap them. */
class TeletextPalette(
    val name: String, black: String, red: String, green: String, yellow: String,
    blue: String, magenta: String, cyan: String, white: String,
) {
    val black = Color.parseColor(black)
    val red = Color.parseColor(red)
    val green = Color.parseColor(green)
    val yellow = Color.parseColor(yellow)
    val blue = Color.parseColor(blue)
    val magenta = Color.parseColor(magenta)
    val cyan = Color.parseColor(cyan)
    val white = Color.parseColor(white)

    companion object {
        val ALL = listOf(
            // From the 2g design: the broadcast set.
            TeletextPalette("Broadcast", "#000000", "#FF0000", "#00FF00", "#FFFF00", "#0000FF", "#FF00FF", "#00FFFF", "#FFFFFF"),
            // Amber terminal: every colour is a shade of amber.
            TeletextPalette("Amber", "#000000", "#FF5A00", "#FFB000", "#FFD24A", "#5A2A00", "#FF8418", "#FFC23A", "#FFE9B8"),
            // Softer, less saturated set for bright rooms.
            TeletextPalette("Soft", "#101018", "#E8504A", "#5CD26A", "#F2DA4C", "#2F45C8", "#D25ACB", "#55D0D8", "#F2F2F2"),
        )
    }
}
