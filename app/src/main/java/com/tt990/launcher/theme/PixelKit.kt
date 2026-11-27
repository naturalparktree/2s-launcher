package com.tt990.launcher.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.tt990.launcher.data.AppEntry
import com.tt990.launcher.data.Role

/** Shared drawing helpers for pixel-art themes (2b Pixel, 2c LCD, ...). */
abstract class PixelKit(protected val fonts: Fonts) : CarouselTheme {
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

    /** Hook to recolour pixelated app icons (e.g. to 4 LCD shades). Return the pixel unchanged by default. */
    protected open fun mapPixel(argb: Int): Int = argb
    /** Cache key part so themes with different [mapPixel] don't share bitmaps. */
    protected open val pixelKey: String get() = ""

    /** The app's own icon shrunk to 12x12, drawn back up with nearest-neighbour. */
    protected fun pixelatedIcon(app: AppEntry): Bitmap? {
        val d = app.icon ?: return null
        return pixelated.getOrPut(pixelKey + app.component.flattenToString()) {
            val b = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, 12, 12); d.draw(Canvas(b))
            for (y in 0 until 12) for (x in 0 until 12) b.setPixel(x, y, mapPixel(b.getPixel(x, y)))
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
