package com.tt990.launcher.theme

import android.graphics.Color

/**
 * Colours for the Neon Arcade theme: a dark sky gradient ([top] to [bottom]), three neon tubes
 * ([hot] for picks and attract text, [cool] for rings and labels, [warm] for the clock and scores),
 * [glow] around the clock, [text] for plain words and [line] for dividers.
 */
class NeonPalette(
    val name: String, top: String, bottom: String,
    hot: String, cool: String, warm: String, glow: String, text: String, line: String,
) {
    val top = Color.parseColor(top)
    val bottom = Color.parseColor(bottom)
    val hot = Color.parseColor(hot)
    val cool = Color.parseColor(cool)
    val warm = Color.parseColor(warm)
    val glow = Color.parseColor(glow)
    val text = Color.parseColor(text)
    val line = Color.parseColor(line)

    companion object {
        val ALL = listOf(
            // From the 2h design.
            NeonPalette("Arcade", "#120B24", "#2A0D33", "#FF3E9A", "#2DE2E6", "#FFD319", "#FF8A00", "#ECE8F5", "#3A2258"),
            NeonPalette("Outrun", "#1A0B2E", "#3D0A3F", "#FF2E88", "#B967FF", "#FF9E3D", "#FF4E00", "#F5E9FF", "#4B2A6B"),
            NeonPalette("Toxic", "#04120A", "#0B2617", "#39FF14", "#00E5FF", "#F7FF3C", "#9DFF00", "#E6FFE9", "#1D4A2B"),
        )
    }
}
