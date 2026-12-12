package com.tt990.launcher.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.tt990.launcher.data.AppEntry
import com.tt990.launcher.data.Role

/** Shared drawing helpers for pixel-art themes (2b Pixel, 2c LCD, ...). */
abstract class PixelKit(protected val fonts: Fonts) : CarouselTheme {
    override var compact = false
    override var tall = false
    override var frameTime = 0L
    override var animate = false
    override var onIdle = false
    override var notifsShown = false

    /** Blinking parts are shown when this is true (always, when not animating). */
    protected val blinkOn: Boolean get() = !animate || blinkMs <= 0L || (frameTime / blinkMs) % 2 == 0L

    // ---- animation helpers (CSS-like; frozen at time 0 when not animating) ----

    /** Animation clock: the frame time, or 0 when things may not move (a fixed still frame). */
    protected val animTime: Long get() = if (animate) frameTime else 0L

    /** 0..1 through a loop of [periodMs]; [offsetMs] shifts it (a CSS delay of -d is offset +d). */
    protected fun phase(periodMs: Long, offsetMs: Long = 0L): Float =
        Math.floorMod(animTime + offsetMs, periodMs).toFloat() / periodMs

    /** CSS "infinite alternate": 0..1 in [periodMs], then back to 0. */
    protected fun pingPong(periodMs: Long, offsetMs: Long = 0L): Float {
        val t = phase(2 * periodMs, offsetMs) * 2
        return if (t <= 1f) t else 2f - t
    }

    /** CSS steps([n]). */
    protected fun stepped(t: Float, n: Int): Float = Math.floor((t * n).toDouble()).toFloat() / n

    /** Close to CSS ease-in-out. */
    protected fun ease(t: Float): Float = t * t * (3 - 2 * t)

    /** Mixes colour [a] towards [b] by [t] (0..1). */
    protected fun mix(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())

    /** Draws pixel-art path [path] (SVG-style, 1 unit = 1 pixel) at (x, y), [k] screen pixels per unit. */
    protected fun sprite(c: Canvas, path: android.graphics.Path, x: Float, y: Float, k: Float, color: Int, paint: Paint = crisp) {
        c.save()
        c.translate(Math.round(x).toFloat(), Math.round(y).toFloat())
        c.scale(k, k)
        paint.color = color
        c.drawPath(path, paint)
        c.restore()
    }

    /** [large] on the TT990, [small] on compact screens. */
    protected fun sz(large: Float, small: Float) = if (compact) small else large
    /** Widest app label: the keypad's "1 Contacts" labels get the whole column on tall screens. */
    protected fun labelMax(large: Float, small: Float) = if (tall) 100f else sz(large, small)
    protected fun sz(large: Int, small: Int) = if (compact) small else large

    protected val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val crisp = Paint().apply { isAntiAlias = false }
    protected val bmpPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { isSubpixelText = false }
    private val tmp = Rect()
    private val pixelated = HashMap<String, Bitmap>()

    protected fun font(tf: Typeface, size: Float, color: Int): Paint = text.apply {
        typeface = tf; textSize = size; this.color = color; textAlign = Paint.Align.LEFT
    }

    /** Baseline that puts the cap height of [p] centred on [cy]. */
    protected fun capBaseline(p: Paint, cy: Float): Float {
        p.getTextBounds("H", 0, 1, tmp)
        return Math.round(cy + tmp.height() / 2f).toFloat()
    }

    protected fun ellipsize(p: Paint, s: String, max: Float): String {
        if (p.measureText(s) <= max) return s
        var t = s
        while (t.isNotEmpty() && p.measureText("$t...") > max) t = t.dropLast(1)
        return t.trimEnd() + "..."
    }

    /** Draws a pixel icon: dark layer, light layer, then key layer in [dark]. */
    protected fun pixelIcon(c: Canvas, icon: PixelIcon, x: Float, y: Float, scale: Int, dark: Int, light: Int) {
        c.save()
        c.translate(Math.round(x).toFloat(), Math.round(y).toFloat())
        c.scale(scale.toFloat(), scale.toFloat())
        crisp.color = dark; c.drawPath(icon.dark, crisp)
        crisp.color = light; c.drawPath(icon.light, crisp)
        crisp.color = dark; c.drawPath(icon.key, crisp)
        c.restore()
    }

    protected fun iconFor(role: Role): PixelIcon = when (role) {
        Role.PHONE -> PixelIcons.phone
        Role.TEXT -> PixelIcons.text
        Role.CONTACTS -> PixelIcons.contacts
        Role.CAMERA -> PixelIcons.camera
        Role.MUSIC -> PixelIcons.music
        Role.MAPS -> PixelIcons.map
        Role.ALARM -> PixelIcons.alarm
        Role.CALENDAR -> PixelIcons.calendar
        Role.SETTINGS -> PixelIcons.settings
        Role.TORCH -> PixelIcons.torch
        Role.LAUNCHER -> PixelIcons.settings
        Role.PALETTE -> PixelIcons.palette
        Role.RINGER -> PixelIcons.bell12
        Role.FAVORITES -> PixelIcons.star12
    }

    // ---- clock digits: classic 5x7 pixel digits (Pixelify's 5 reads like an S) ----

    private val DIGITS = mapOf(
        '0' to "01110100011000110001100011000101110",
        '1' to "00100011000010000100001000010001110",
        '2' to "01110100010000100010001000100011111",
        '3' to "11111000100010000010000011000101110",
        '4' to "00010001100101010010111110001000010",
        '5' to "11111100001111000001000011000101110",
        '6' to "00110010001000011110100011000101110",
        '7' to "11111000010001000100010000100001000",
        '8' to "01110100011000101110100011000101110",
        '9' to "01110100011000101111000010001001100",
    )

    /** Width in cells: 5 per digit, 1 for ':', 1 gap between characters. */
    private fun digitCells(s: String): Int =
        s.sumOf { if (it == ':') 1 else if (it in DIGITS) 5 else 3 }.toInt() + (s.length - 1).coerceAtLeast(0)

    protected fun digitsWidth(s: String, scale: Int) = digitCells(s) * scale

    /** Largest whole-pixel scale (<= [maxScale]) at which [s] fits in [maxWidth]. */
    protected fun digitScale(s: String, maxWidth: Float, maxScale: Int): Int {
        var k = maxScale
        while (k > 2 && digitsWidth(s, k) > maxWidth) k--
        return k
    }

    /** Draws [s] in pixel digits, centred on (cx, cy). Height is 7 * scale. */
    protected fun drawDigits(c: Canvas, s: String, cx: Float, cy: Float, scale: Int, color: Int) {
        var x = Math.round(cx - digitsWidth(s, scale) / 2f).toFloat()
        val y = Math.round(cy - 7 * scale / 2f).toFloat()
        val k = scale.toFloat()
        crisp.color = color
        for (ch in s) {
            val bits = DIGITS[ch]
            when {
                bits != null -> {
                    for (i in 0 until 35) if (bits[i] == '1') {
                        val px = x + (i % 5) * k; val py = y + (i / 5) * k
                        c.drawRect(px, py, px + k, py + k, crisp)
                    }
                    x += 6 * k
                }
                ch == ':' -> {
                    c.drawRect(x, y + 2 * k, x + k, y + 3 * k, crisp)
                    c.drawRect(x, y + 4 * k, x + k, y + 5 * k, crisp)
                    x += 2 * k
                }
                else -> x += 4 * k
            }
        }
    }

    /**
     * Draws text like Canvas.drawText. In Pixelify, only "2" and "5" are replaced: the font's own 2 (bottom
     * curl) and 5 (S-like) read as 8s at small sizes. The replacements sit on Pixelify's pixel grid
     * (91 units, 7 cells tall), use the same anti-aliased paint and stroke weight, and keep the glyph's
     * advance, so widths, alignment and ellipsizing don't change. Other fonts and digits are untouched.
     */
    protected fun txt(c: Canvas, s: String, x: Float, y: Float, p: Paint) {
        val tf = p.typeface
        if ((tf !== fonts.pixelifyBold && tf !== fonts.pixelifyMedium) || s.none { it == '2' || it == '5' }) {
            c.drawText(s, x, y, p); return
        }
        val align = p.textAlign
        var cx = when (align) { Paint.Align.RIGHT -> x - p.measureText(s); Paint.Align.CENTER -> x - p.measureText(s) / 2; else -> x }
        p.textAlign = Paint.Align.LEFT
        val k = p.textSize * 0.0915f                     // one font pixel (91.5 / 1000 em)
        // Stroke growth with weight: 0 at 400, about a third of a pixel at 700.
        val grow = if (tf === fonts.pixelifyBold) k * 0.3f else k * 0.1f
        fill.color = p.color
        var i = 0
        while (i < s.length) {
            var j = i
            val special = s[i] == '2' || s[i] == '5'
            while (j < s.length && (s[j] == '2' || s[j] == '5') == special) j++
            val run = s.substring(i, j)
            if (!special) { c.drawText(run, cx, y, p); cx += p.measureText(run) }
            else for (ch in run) {
                val adv = p.measureText(ch.toString())
                val x0 = cx + 0.06f * p.textSize          // Pixelify's left bearing (60 units)
                val top = y - 7 * k + 0.012f * p.textSize  // glyph spans -12..631 units
                val rows = if (ch == '2') TWO else FIVE
                for (row in 0 until 7) for (col in 0 until 5) if (rows[row][col] == '#') {
                    val l = x0 + col * k - grow / 2; val t = top + row * k - grow / 2
                    c.drawRect(l, t, l + k + grow, t + k + grow, fill)
                }
                cx += adv
            }
            i = j
        }
        p.textAlign = align
    }

    private val TWO = listOf(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####")
    private val FIVE = listOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###.")

    /** Hook to recolour pixelated app icons (e.g. to 4 LCD shades). Return the pixel unchanged by default. */
    protected open fun mapPixel(argb: Int): Int = argb
    /** Hook to recolour a whole 12x12 pixelated icon; by default each pixel goes through [mapPixel]. */
    protected open fun mapIcon(b: Bitmap) {
        for (y in 0 until 12) for (x in 0 until 12) b.setPixel(x, y, mapPixel(b.getPixel(x, y)))
    }
    /**
     * Which pixels of a 12x12 icon are its glyph (for one-colour themes). Drops the icon's background
     * (its most common colour, if it covers a quarter of the icon). If that leaves almost nothing or
     * almost everything (gradient or dark-on-dark icons), splits the opaque pixels by brightness and
     * keeps the smaller group.
     */
    protected fun glyphMask(px: IntArray): BooleanArray {
        val opaque = BooleanArray(px.size) { Color.alpha(px[it]) >= 128 }
        val bg = px.indices.filter { opaque[it] }.groupingBy { px[it] and 0xF0F0F0 }.eachCount()
            .maxByOrNull { it.value }?.takeIf { it.value >= 36 }?.key
        fun near(a: Int, b: Int): Boolean {
            val dr = Color.red(a) - Color.red(b); val dg = Color.green(a) - Color.green(b); val db = Color.blue(a) - Color.blue(b)
            return dr * dr + dg * dg + db * db < 40 * 40
        }
        val mask = BooleanArray(px.size) { opaque[it] && (bg == null || !near(px[it], bg)) }
        val n = mask.count { it }
        if (n in 8..100) return mask
        fun lum(c: Int) = 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)
        val idx = px.indices.filter { opaque[it] }
        if (idx.isEmpty()) return mask
        val mean = idx.sumOf { lum(px[it]) } / idx.size
        val light = BooleanArray(px.size) { opaque[it] && lum(px[it]) > mean + 12 }
        val dark = BooleanArray(px.size) { opaque[it] && lum(px[it]) < mean - 12 }
        val nl = light.count { it }; val nd = dark.count { it }
        return when {
            nl in 4..nd -> light
            nd >= 4 && (nd < nl || nl < 4) -> dark
            n > 0 -> mask
            else -> opaque
        }
    }

    /** Cache key part so themes with different [mapPixel] don't share bitmaps. */
    protected open val pixelKey: String get() = ""

    /** The app's own icon shrunk to 12x12, drawn back up with nearest-neighbour. */
    protected fun pixelatedIcon(app: AppEntry): Bitmap? {
        val d = app.icon ?: return null
        return pixelated.getOrPut(pixelKey + app.component.flattenToString()) {
            val b = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, 12, 12); d.draw(Canvas(b))
            mapIcon(b)
            b
        }
    }

    /** Draws [app]'s icon (pixel art for roles, pixelated app icon otherwise) in a size x size box. */
    protected fun appIcon(c: Canvas, app: AppEntry, x: Float, y: Float, scale: Int, dark: Int, light: Int) {
        val role = app.role
        if (role != null) pixelIcon(c, iconFor(role), x, y, scale, dark, light)
        else {
            val size = 12f * scale
            pixelatedIcon(app)?.let { c.drawBitmap(it, null, RectF(x, y, x + size, y + size), bmpPaint) }
        }
    }
}
