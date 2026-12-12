package com.tt990.launcher.theme

import android.graphics.Color

/** Four shades for the Handheld Green theme, lightest to darkest. */
class GreenPalette(val name: String, l0: String, l1: String, l2: String, ink: String) {
    val l0 = Color.parseColor(l0)
    val l1 = Color.parseColor(l1)
    val l2 = Color.parseColor(l2)
    val ink = Color.parseColor(ink)

    companion object {
        val ALL = listOf(
            // From the 2f design.
            GreenPalette("Classic", "#9BBC0F", "#8BAC0F", "#306230", "#0F380F"),
            GreenPalette("Pocket", "#C5CAA4", "#9BA083", "#5C604B", "#22231C"),
            GreenPalette("Ice", "#C8E4F0", "#8FC0D8", "#3B6A88", "#102436"),
        )
    }
}
