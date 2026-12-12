package com.tt990.launcher.theme

import android.content.Context
import android.graphics.Typeface

/** Bundled OFL fonts (assets/fonts). Never downloaded at runtime. */
class Fonts(ctx: Context) {
    private val am = ctx.assets

    val pixelifyBold: Typeface = Typeface.Builder(am, "fonts/PixelifySans.ttf")
        .setFontVariationSettings("'wght' 700").build()
    val pixelifyMedium: Typeface = Typeface.Builder(am, "fonts/PixelifySans.ttf")
        .setFontVariationSettings("'wght' 500").build()
    val silkscreen: Typeface = Typeface.createFromAsset(am, "fonts/Silkscreen-Regular.ttf")
    val silkscreenBold: Typeface = Typeface.createFromAsset(am, "fonts/Silkscreen-Bold.ttf")
    val sniglet: Typeface by lazy { Typeface.createFromAsset(am, "fonts/Sniglet-Regular.ttf") }
    val comicNeue: Typeface by lazy { Typeface.createFromAsset(am, "fonts/ComicNeue-Regular.ttf") }
    val snigletBold: Typeface by lazy { Typeface.createFromAsset(am, "fonts/Sniglet-ExtraBold.ttf") }
    /** 8-bit font (Handheld Green, Neon Arcade). Crisp at multiples of 8 px. */
    val pressStart: Typeface by lazy { Typeface.createFromAsset(am, "fonts/PressStart2P-Regular.ttf") }
    /** Terminal font (Teletext). */
    val vt323: Typeface by lazy { Typeface.createFromAsset(am, "fonts/VT323-Regular.ttf") }

    /** System sans for the Gloss theme (the mockup's Verdana/Tahoma); built into Android, not downloaded. */
    val sans: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    val sansBold: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
}
