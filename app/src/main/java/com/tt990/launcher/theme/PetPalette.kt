package com.tt990.launcher.theme

import android.graphics.Color

/** Pocket Pet colours: the egg shell (with its speckles), the bezel, and the LCD. */
class PetPalette(
    val name: String, shell: String, outline: String, speckA: String, speckB: String,
    bezel: String, lcd: String, ink: String,
) {
    val shell = Color.parseColor(shell)
    val outline = Color.parseColor(outline)
    val speckA = Color.parseColor(speckA)
    val speckB = Color.parseColor(speckB)
    val bezel = Color.parseColor(bezel)
    val lcd = Color.parseColor(lcd)
    val ink = Color.parseColor(ink)

    companion object {
        val ALL = listOf(
            // From the 2i design.
            PetPalette("Lilac", "#E6D9FA", "#6E5BA8", "#FFFFFF", "#FFC4DD", "#8B7FC0", "#C9D4B5", "#2A2D24"),
            PetPalette("Peach", "#FFE3D1", "#B8664A", "#FFFFFF", "#FFC2A8", "#D08A6E", "#D2D8B8", "#2B2A22"),
            PetPalette("Mint", "#D6F3E4", "#3F8A6C", "#FFFFFF", "#A8E6C9", "#6DB596", "#CCD8C0", "#232B26"),
        )
    }
}
