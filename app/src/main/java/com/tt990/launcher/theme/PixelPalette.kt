package com.tt990.launcher.theme

import android.graphics.Color

/**
 * A colour variation of the Pixel theme.
 * - onBg: text, bars and glyphs drawn straight on the background.
 * - ink: borders and text on panels and app circles; also the dark layer of pixel icons.
 * - shadow: hard shadows and the status strip line.
 * - apps: pink, peach, butter, sky, lilac, mint, aqua (app circle colours).
 */
class PixelPalette(
    val name: String,
    bg: String, strip: String, onBg: String, dim: String,
    ink: String, shadow: String, panel: String, accent: String,
    softBar: String, softText: String,
    apps: List<String> = PASTELS,
) {
    val bg = c(bg); val strip = c(strip); val onBg = c(onBg); val dim = c(dim)
    val ink = c(ink); val shadow = c(shadow); val panel = c(panel); val accent = c(accent)
    val softBar = c(softBar); val softText = c(softText)
    val apps = apps.map(::c).toIntArray()

    companion object {
        private fun c(s: String) = Color.parseColor(s)
        private val PASTELS = listOf("#FFB8D2", "#FFCDAE", "#FFE7A0", "#B8DCFF", "#DCC6FF", "#B8F0D2", "#AEEDEF")

        val ALL = listOf(
            PixelPalette("Lavender", "#CFCBF7", "#E6E3FC", "#1A1446", "#A9A1EC",
                "#1A1446", "#1A1446", "#FFFFFF", "#FFB8D2", "#1A1446", "#FFFFFF"),
            PixelPalette("Mint", "#BDEBD4", "#DDF6EA", "#103A2B", "#86CDAA",
                "#103A2B", "#103A2B", "#FFFFFF", "#FFCDAE", "#103A2B", "#FFFFFF"),
            PixelPalette("Peach", "#FFD5BE", "#FFEBDF", "#4A1D18", "#EFA585",
                "#4A1D18", "#4A1D18", "#FFFFFF", "#B8DCFF", "#4A1D18", "#FFFFFF"),
            PixelPalette("Sky", "#BCDCF8", "#DFEEFC", "#11304C", "#88B6E2",
                "#11304C", "#11304C", "#FFFFFF", "#FFE7A0", "#11304C", "#FFFFFF"),
            PixelPalette("Night", "#221D45", "#2E2858", "#E6E3FC", "#4B4488",
                "#1A1446", "#0C0A22", "#F1EFFF", "#FFB8D2", "#0C0A22", "#E6E3FC"),
        )
    }
}
