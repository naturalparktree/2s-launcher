package com.tt990.launcher.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.tt990.launcher.data.AppEntry

/**
 * 2c Sidekick Carousel, Vintage LCD. Four shades only, a radial backlight, a faint
 * 3px pixel grid, 2px "ghosting" on text, dithering instead of gradients, and the
 * selected item inverted.
 */
class LcdTheme(fonts: Fonts) : PixelKit(fonts) {

    /** Current backlight colour. Setting it rebuilds the shaders. */
    var pal: LcdPalette = LcdPalette.ALL[0]
        set(v) { field = v; rebuild() }

    private var L0 = 0; private var L1 = 0; private var L2 = 0; private var INK = 0
    private var GHOST = 0; private var GRID = 0
    private var SHADES = IntArray(4)

    private val backlight = Paint()
    private val gridPaint = Paint()
    /** 2px checkerboard of L1/L0. */
    private val ditherPaint = Paint()

    init { rebuild() }

    private fun rebuild() {
        L0 = pal.l0; L1 = pal.l1; L2 = pal.l2; INK = pal.ink
        GHOST = Color.argb(41, Color.red(INK), Color.green(INK), Color.blue(INK))   // 16% ink
        GRID = Color.argb(20, Color.red(INK), Color.green(INK), Color.blue(INK))    // 8% ink
        SHADES = intArrayOf(INK, L2, L1, L0)
        backlight.shader = RadialGradient(160f, 192f, 300f, pal.back, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        val g = Bitmap.createBitmap(3, 3, Bitmap.Config.ARGB_8888)
        for (i in 0 until 3) { g.setPixel(i, 0, GRID); g.setPixel(0, i, GRID) }
        gridPaint.shader = BitmapShader(g, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        val d = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        for (y in 0 until 4) for (x in 0 until 4) d.setPixel(x, y, if ((x / 2 + y / 2) % 2 == 0) L1 else L0)
        ditherPaint.shader = BitmapShader(d, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    override val pixelKey get() = "lcd:${pal.name}:"

    /** Pixelated app icons are reduced to the 4 LCD shades. */
    override fun mapPixel(argb: Int): Int {
        if (Color.alpha(argb) < 128) return Color.TRANSPARENT
        val lum = 0.299 * Color.red(argb) + 0.587 * Color.green(argb) + 0.114 * Color.blue(argb)
        return SHADES[(lum / 256 * 4).toInt().coerceIn(0, 3)]
    }

    // ---- helpers ---------------------------------------------------------------------------

    /** Text with the LCD ghosting shadow. */
    private fun ghostText(c: Canvas, s: String, x: Float, y: Float, p: Paint) {
        val col = p.color
        p.color = GHOST; txt(c, s, x + 2, y + 2, p)
        p.color = col; txt(c, s, x, y, p)
    }

    /** Square box: hard L2 shadow, 2px ink border, [inside] fill. */
    private fun box(c: Canvas, r: RectF, shadow: Float, inside: Paint? = null) {
        crisp.color = L2
        if (shadow > 0) c.drawRect(r.left + shadow, r.top + shadow, r.right + shadow, r.bottom + shadow, crisp)
        crisp.color = INK; c.drawRect(r, crisp)
        val inner = RectF(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2)
        if (inside != null) c.drawRect(inner, inside)
        else { crisp.color = L0; c.drawRect(inner, crisp) }
    }

    /** Inverted label: ink box with light text. */
    private fun inverted(c: Canvas, cx: Float, cy: Float, s: String, size: Float, padX: Float, padY: Float) {
        val p = font(fonts.silkscreen, size, L0).apply { textAlign = Paint.Align.CENTER }
        val w = Math.round(p.measureText(s) + padX * 2).toFloat()
        val h = Math.round(size + padY * 2).toFloat()
        val l = Math.round(cx - w / 2).toFloat(); val t = Math.round(cy - h / 2).toFloat()
        crisp.color = INK; c.drawRect(l, t, l + w, t + h, crisp)
        txt(c, s, l + w / 2, capBaseline(p, t + h / 2), p)
    }

    // ---- CarouselTheme ---------------------------------------------------------------------

    override fun drawBackground(c: Canvas, r: RectF) { c.drawRect(r, backlight) }

    override fun drawOverlay(c: Canvas, r: RectF) { c.drawRect(r, gridPaint) }

    // Idle scenery (2c): a bird walks across under the strip, hopping, with an LCD ghosting trail.
    private val BIRD = PixelIcon.parse("M2 2h4v3h-4z M5 1h2v2h-2z M0 1h1v1h-1z M1 2h1v1h-1z M3 5h1v2h-1z M5 5h1v2h-1z")
    private val BIRD_BEAK = PixelIcon.parse("M7 2h1v1h-1z")
    private val BIRD_EYE = PixelIcon.parse("M6 1h1v1h-1z")

    override fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean {
        if (notifsShown) return false   // the clock band sits there
        val k = sz(3f, 2f)
        val f = r.width() / 340f
        val x = (-30f + 380f * stepped(phase(12000), 24)) * f
        val hop = if (stepped(phase(500), 2) >= 0.5f) -2f * k / 3 else 0f
        val y = r.top + sz(6f, 4f) + hop
        val ink = Color.argb(26, Color.red(INK), Color.green(INK), Color.blue(INK))
        val ink2 = Color.argb(51, Color.red(INK), Color.green(INK), Color.blue(INK))
        sprite(c, BIRD, x - 4 * k, y, k, ink)    // ghosting: two fading copies behind
        sprite(c, BIRD, x - 2 * k, y, k, ink2)
        sprite(c, BIRD, x, y, k, INK)
        sprite(c, BIRD_BEAK, x, y, k, L2)
        sprite(c, BIRD_EYE, x, y, k, L0)
        return true
    }

    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        crisp.color = INK; c.drawRect(r.left, r.top, r.right, r.bottom - 6, crisp)
        val cy = r.top + (r.height() - 6) / 2f
        val lx = r.left + sz(10f, 6f)
        pixelIcon(c, PixelIcons.spider, lx, Math.round(cy - 7).toFloat(), 2, L0, L0)
        icons.forEachIndexed { i, g -> pixelIcon(c, g, lx + sz(24f, 20f) + i * sz(18f, 16f), Math.round(cy - 7).toFloat(), 2, L0, INK) }
        val t = font(fonts.silkscreen, sz(12f, 10f), L0).apply { textAlign = Paint.Align.RIGHT }
        txt(c, dateTime, r.right - sz(10f, 6f), capBaseline(t, cy), t)
    }

    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        val cy = r.centerY() - 2
        val p = font(fonts.silkscreen, sz(13f, 11f), INK)
        val base = capBaseline(p, cy)
        val pad = sz(12f, 8f)
        ghostText(c, left, r.left + pad, base, p)
        p.textAlign = Paint.Align.RIGHT
        ghostText(c, right, r.right - pad, base, p)
        if (center.isNotEmpty()) inverted(c, r.centerX(), cy, center, sz(13f, 11f), sz(12f, 9f), sz(4f, 3f))
    }

    // The LCD has no clock card: the time sits straight on the screen.
    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float) = maxWidth

    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {
        val k = digitScale(time, r.width() - 24, sz(9, 7))
        val dy = sz(54f, 32f)
        drawDigits(c, time, r.centerX() + 2, r.top + dy + 2, k, GHOST)
        drawDigits(c, time, r.centerX(), r.top + dy, k, INK)
        val wp = font(fonts.silkscreen, sz(14f, 11f), INK).apply { textAlign = Paint.Align.CENTER }
        ghostText(c, weekday, r.centerX(), capBaseline(wp, r.top + sz(112f, 72f)), wp)
    }

    override fun drawSideBars(c: Canvas, x: Float, top: Float, filled: Int, rightSide: Boolean, glyph: PixelIcon) {
        for (i in 0 until 5) {
            val w = if (rightSide) 6f + 2 * i else 14f - 2 * i
            val rank = if (rightSide) 4 - i else i
            crisp.color = if (rank < filled) INK else L1
            val y = top + i * 9
            if (rightSide) c.drawRect(x - w, y, x, y + 6, crisp) else c.drawRect(x, y, x + w, y + 6, crisp)
        }
        pixelIcon(c, glyph, if (rightSide) x - 14 else x, top + 45, 2, INK, L0)
    }

    override fun drawHint(c: Canvas, cx: Float, cy: Float, text: String) =
        inverted(c, cx, cy, text, sz(13f, 11f), sz(10f, 8f), sz(5f, 3f))

    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) {
        val r = diameter / 2
        if (selected) {
            fill.color = INK; c.drawCircle(cx, cy, r + 5, fill)
            fill.color = L0; c.drawCircle(cx, cy, r + 3, fill)
            fill.color = INK; c.drawCircle(cx, cy, r, fill)
        } else {
            val shadow = if (diameter >= 46) 3f else 2f
            fill.color = L2; c.drawCircle(cx + shadow, cy + shadow, r, fill)
            fill.color = INK; c.drawCircle(cx, cy, r, fill)
            fill.color = L0; c.drawCircle(cx, cy, r - 2, fill)
        }
        val scale = if (diameter >= 60) 3 else 2
        val size = 12f * scale
        val x = Math.round(cx - size / 2).toFloat()
        val y = Math.round(cy - size / 2).toFloat()
        if (selected) appIcon(c, app, x, y, scale, L0, INK) else appIcon(c, app, x, y, scale, INK, L0)
    }

    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        val p = font(fonts.silkscreen, sz(10f, 9f), INK).apply { textAlign = Paint.Align.CENTER }
        var s = text
        val max = labelMax(78f, 58f)
        while (s.length > 3 && p.measureText(s) > max) s = s.dropLast(1)
        if (s != text) s = s.dropLast(1) + "."
        ghostText(c, s, cx, capBaseline(p, top + sz(6f, 5f)), p)
    }

    override fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String) {
        box(c, r, 4f)
        val cy = r.centerY()
        val k = sz(5, 4)
        val tx = r.left + sz(16f, 10f) + digitsWidth(time, k) / 2f
        drawDigits(c, time, tx + 2, cy + 2, k, GHOST)
        drawDigits(c, time, tx, cy, k, INK)
        val wp = font(fonts.silkscreen, sz(14f, 10f), INK).apply { textAlign = Paint.Align.RIGHT }
        ghostText(c, weekday, r.right - sz(16f, 10f), capBaseline(wp, cy), wp)
    }

    override fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int) {
        box(c, r, 4f)
        if (total > visible) {
            val x = r.right - 9
            val top = r.top + 10; val bottom = r.bottom - 10
            crisp.color = L1; c.drawRect(x, top, x + 3, bottom, crisp)
            val h = (bottom - top) * visible / total
            val y = top + (bottom - top - h) * first / (total - visible).coerceAtLeast(1)
            crisp.color = INK; c.drawRect(x, Math.round(y).toFloat(), x + 3, Math.round(y + h).toFloat(), crisp)
        }
    }

    override fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean) {
        val fg = if (selected) L0 else INK
        if (selected) { crisp.color = INK; c.drawRect(r, crisp) }
        val cy = r.centerY()
        if (app != null) drawAppCircle(c, r.left + sz(20f, 16f), cy - 1, sz(30f, 28f), app, false)
        val x = r.left + sz(42f, 34f)
        val tp = font(fonts.silkscreen, 8f, fg).apply { textAlign = Paint.Align.RIGHT }
        val tw = if (time.isEmpty()) 0f else tp.measureText(time) + 6
        txt(c, time, r.right - 8, capBaseline(tp, cy - sz(8f, 7f)), tp)
        val hp = font(fonts.pixelifyBold, sz(14f, 12f), fg)
        txt(c, ellipsize(hp, title, r.right - 8 - tw - x), x, capBaseline(hp, cy - sz(8f, 7f)), hp)
        if (text.isNotEmpty()) {
            val bp = font(fonts.pixelifyMedium, sz(13f, 11f), fg)
            txt(c, ellipsize(bp, text, r.right - 8 - x), x, capBaseline(bp, cy + sz(9f, 7f)), bp)
        }
    }

    override fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String) {
        crisp.color = L0; c.drawRect(cx - 200, cy - 17, cx + 200, cy + 17, crisp)
        inverted(c, cx, cy, text, 16f, 14f, 8f)
    }

    override fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean) {
        val fg = if (selected) L0 else INK
        if (selected) { crisp.color = INK; c.drawRect(r, crisp) }
        else { crisp.color = INK; c.drawRect(r.left, r.bottom - 2, r.right, r.bottom, crisp) }
        val cy = r.centerY()
        val lp = font(fonts.silkscreen, 11f, fg)
        txt(c, label, r.left + 10, capBaseline(lp, cy), lp)
        val vp = font(fonts.silkscreen, 13f, fg).apply { textAlign = Paint.Align.RIGHT }
        txt(c, value, r.right - 10, capBaseline(vp, cy), vp)
    }

    override fun drawPreviewFrame(c: Canvas, r: RectF) = box(c, r, 4f)

    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {
        val p = font(fonts.pixelifyBold, sz(26f, 20f), INK)
        while (p.measureText(text) > maxWidth && p.textSize > 10f) p.textSize -= 1f
        ghostText(c, text, left + 2, capBaseline(p, top + sz(16f, 13f)), p)
    }

    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {
        box(c, r, 4f, ditherPaint)
        val scale = sz(11, 8)
        val size = 12f * scale
        appIcon(c, app, Math.round(r.centerX() - size / 2).toFloat(), Math.round(r.centerY() - size / 2).toFloat(), scale, INK, L0)
    }

    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {
        val g = sz(24f, 12f)
        pixelIcon(c, PixelIcons.keypad, right - g, cy - g / 2, sz(2, 1), INK, L0)
        val p = font(fonts.silkscreen, sz(13f, 10f), INK).apply { textAlign = Paint.Align.RIGHT }
        ghostText(c, text, right - g - sz(8f, 5f), capBaseline(p, cy), p)
    }
}
