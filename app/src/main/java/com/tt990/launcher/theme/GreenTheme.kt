package com.tt990.launcher.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.tt990.launcher.data.AppEntry

/**
 * 2f Sidekick Carousel, Handheld Green. A classic handheld console: four greens, an 8-bit font
 * (Press Start 2P, crisp at 8 and 16 px), RPG dialog boxes with a ▼, square app tiles with a ◀ cursor
 * on the pick, a dithered art panel and a faint 3px pixel grid.
 */
class GreenTheme(fonts: Fonts) : PixelKit(fonts) {

    var pal: GreenPalette = GreenPalette.ALL[0]
        set(v) { field = v; rebuild() }

    private var L0 = 0; private var L1 = 0; private var L2 = 0; private var INK = 0
    private var SHADES = IntArray(4)
    private val gridPaint = Paint()
    /** 2px checkerboard of L1/L0. */
    private val ditherPaint = Paint()
    private val path = Path()

    init { rebuild() }

    private fun rebuild() {
        L0 = pal.l0; L1 = pal.l1; L2 = pal.l2; INK = pal.ink
        SHADES = intArrayOf(INK, L2, L1, L0)
        val grid = Color.argb(20, Color.red(INK), Color.green(INK), Color.blue(INK))   // 8% ink
        val g = Bitmap.createBitmap(3, 3, Bitmap.Config.ARGB_8888)
        for (i in 0 until 3) { g.setPixel(i, 0, grid); g.setPixel(0, i, grid) }
        gridPaint.shader = BitmapShader(g, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        val d = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        for (y in 0 until 4) for (x in 0 until 4) d.setPixel(x, y, if ((x / 2 + y / 2) % 2 == 0) L1 else L0)
        ditherPaint.shader = BitmapShader(d, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    override val pixelKey get() = "green:${pal.name}:"

    /** Pixelated app icons are reduced to the 4 greens. */
    override fun mapPixel(argb: Int): Int {
        if (Color.alpha(argb) < 128) return Color.TRANSPARENT
        val lum = 0.299 * Color.red(argb) + 0.587 * Color.green(argb) + 0.114 * Color.blue(argb)
        return SHADES[(lum / 256 * 4).toInt().coerceIn(0, 3)]
    }

    // ---- helpers ---------------------------------------------------------------------------

    /** Press Start 2P: 8 px (small text) or 16 px (titles); other sizes blur its pixels. */
    private fun ps(size: Float, color: Int) = font(fonts.pressStart, size, color)

    /** RPG dialog box: 2px ink frame, a light gap, a 1px inner ink line, light inside. */
    private fun dialog(c: Canvas, r: RectF) {
        val l = Math.round(r.left).toFloat(); val t = Math.round(r.top).toFloat()
        val rr = Math.round(r.right).toFloat(); val b = Math.round(r.bottom).toFloat()
        crisp.color = INK; c.drawRect(l, t, rr, b, crisp)
        crisp.color = L0; c.drawRect(l + 2, t + 2, rr - 2, b - 2, crisp)
        crisp.color = INK; c.drawRect(l + 4, t + 4, rr - 4, b - 4, crisp)
        crisp.color = L0; c.drawRect(l + 5, t + 5, rr - 5, b - 5, crisp)
    }

    /** The ▼ "more" arrow of a dialog box, bottom right inside [r]. Blinks. */
    private fun moreArrow(c: Canvas, r: RectF) {
        if (!blinkOn) return
        val x = Math.round(r.right - 16).toFloat(); val y = Math.round(r.bottom - 11).toFloat()
        crisp.color = INK
        c.drawRect(x, y, x + 8, y + 2, crisp)
        c.drawRect(x + 2, y + 2, x + 6, y + 4, crisp)
    }

    /** Square box: hard L2 shadow, 2px ink border, [inside] fill (light by default). */
    private fun box(c: Canvas, r: RectF, shadow: Float, inside: Paint? = null) {
        crisp.color = L2
        if (shadow > 0) c.drawRect(r.left + shadow, r.top + shadow, r.right + shadow, r.bottom + shadow, crisp)
        crisp.color = INK; c.drawRect(r, crisp)
        val inner = RectF(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2)
        if (inside != null) c.drawRect(inner, inside) else { crisp.color = L0; c.drawRect(inner, crisp) }
    }

    /** Rounded square tile for an app, centred on (cx, cy). */
    private fun tile(c: Canvas, cx: Float, cy: Float, size: Float, face: Int, shadow: Float) {
        val h = Math.round(size / 2).toFloat()
        val l = Math.round(cx).toFloat() - h; val t = Math.round(cy).toFloat() - h
        val rad = if (size >= 40) 6f else 4f
        fill.color = L2; c.drawRoundRect(l + shadow, t + shadow, l + 2 * h + shadow, t + 2 * h + shadow, rad, rad, fill)
        fill.color = INK; c.drawRoundRect(l, t, l + 2 * h, t + 2 * h, rad, rad, fill)
        fill.color = face; c.drawRoundRect(l + 2, t + 2, l + 2 * h - 2, t + 2 * h - 2, rad - 2, rad - 2, fill)
    }

    private fun clip(p: Paint, s: String, max: Float): String {
        var t = s
        while (t.length > 3 && p.measureText(t) > max) t = t.dropLast(1)
        return if (t != s) t.dropLast(1) + "." else s
    }

    // ---- CarouselTheme ---------------------------------------------------------------------

    override val idleHintAboveDock get() = true

    /** ▼ and ◀ blink every 0.4 s (0.8 s cycle), as in the mockup. */
    override val blinkMs get() = 400L

    // Idle scenery (2f): a little hero walks along a ground line above the hint box and jumps a bush.
    private val BUSH = PixelIcon.parse("M3 0h5v1h2v2h1v3h-11v-3h1v-2h2z")
    private val BUSH_DOTS = PixelIcon.parse("M4 2h1v1h-1z M7 3h1v1h-1z M2 4h1v1h-1z")
    private val HERO = PixelIcon.parse("M2 0h4v1h-4z M1 1h6v1h-6z M5 2h1v1h-1z M2 4h4v3h-4z")
    private val HERO_FACE = PixelIcon.parse("M2 2h4v2h-4z")
    private val HERO_ARMS = PixelIcon.parse("M1 4h1v2h-1z M6 4h1v2h-1z")
    private val LEGS_A = PixelIcon.parse("M2 7h1v3h-1z M5 7h1v3h-1z")
    private val LEGS_B = PixelIcon.parse("M1 7h2v1h-2z M1 8h1v2h-1z M5 7h2v1h-2z M6 8h1v2h-1z")

    override fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean {
        if (notifsShown) return false
        val k = sz(3f, 2f)
        val f = r.width() / 340f
        // The hint box sits above the dock (see CarouselView): ground line just above the box.
        val hintTop = groundTop + 10 - sz(12f, 6f) - sz(40f, 28f)
        val ground = Math.round(hintTop - sz(6f, 4f)).toFloat()
        crisp.color = L2; c.drawRect(r.left, ground - 2, r.right, ground, crisp)
        val bx = 150f * f
        sprite(c, BUSH, bx, ground - 2 - 6 * k, k, L2)
        sprite(c, BUSH_DOTS, bx, ground - 2 - 6 * k, k, INK)
        // Walk 10 s in 40 steps; jump at 42-52% (over the bush).
        val t = phase(10000)
        val x = (10f + 296f * stepped(t, 40)) * f
        val jump = when {
            t < 0.38f || t > 0.56f -> 0f
            t < 0.42f -> (t - 0.38f) / 0.04f
            t <= 0.52f -> 1f
            else -> (0.56f - t) / 0.04f
        }
        val y = ground - 2 - 10 * k - jump * 20f * k / 3
        sprite(c, HERO, x, y, k, INK)
        sprite(c, HERO_FACE, x, y, k, L1)
        sprite(c, HERO_ARMS, x, y, k, L2)
        sprite(c, if (phase(400) < 0.5f) LEGS_A else LEGS_B, x, y, k, INK)
        return true
    }

    override fun drawBackground(c: Canvas, r: RectF) { crisp.color = L0; c.drawRect(r, crisp) }

    override fun drawOverlay(c: Canvas, r: RectF) { c.drawRect(r, gridPaint) }

    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        crisp.color = L1; c.drawRect(r.left, r.top, r.right, r.bottom - 2, crisp)
        crisp.color = INK; c.drawRect(r.left, r.bottom - 2, r.right, r.bottom, crisp)
        val cy = r.top + (r.height() - 2) / 2f
        val lx = r.left + sz(10f, 6f)
        pixelIcon(c, PixelIcons.spider, lx, Math.round(cy - 7).toFloat(), 2, INK, INK)
        // Small screens: the narrower Silkscreen for the date, and only the glyphs that fit before it.
        val t = (if (compact) font(fonts.silkscreen, 8f, INK) else ps(8f, INK)).apply { textAlign = Paint.Align.RIGHT }
        val text = dateTime.uppercase()
        val textLeft = r.right - sz(10f, 6f) - t.measureText(text)
        icons.forEachIndexed { i, g ->
            val x = lx + sz(24f, 20f) + i * sz(18f, 16f)
            if (x + 14 <= textLeft - 4) pixelIcon(c, g, x, Math.round(cy - 7).toFloat(), 2, INK, L1)
        }
        txt(c, text, r.right - sz(10f, 6f), capBaseline(t, cy), t)
    }

    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        crisp.color = INK; c.drawRect(r, crisp)
        val cy = r.centerY()
        val p = ps(8f, L0)
        val base = capBaseline(p, cy)
        val pad = sz(12f, 8f)
        txt(c, left.uppercase(), r.left + pad, base, p)
        p.textAlign = Paint.Align.RIGHT
        txt(c, right.uppercase(), r.right - pad, base, p)
        if (center.isNotEmpty()) {
            // Ⓐ badge, then the label.
            val label = center.uppercase()
            p.textAlign = Paint.Align.LEFT
            val badge = 16f; val gap = 6f
            val w = badge + gap + p.measureText(label)
            val x0 = Math.round(r.centerX() - w / 2).toFloat()
            fill.color = L0; c.drawCircle(x0 + badge / 2, cy, badge / 2, fill)
            val a = ps(8f, INK).apply { textAlign = Paint.Align.CENTER }
            c.drawText("A", x0 + badge / 2 + 0.5f, capBaseline(a, cy), a)
            val lp = ps(8f, L0)
            txt(c, label, x0 + badge + gap, base, lp)
        }
    }

    // No clock card: big digits with a light drop shadow, weekday under them.
    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float) = maxWidth

    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {
        val k = digitScale(time, r.width() - 24, sz(8, 6))
        val cy = r.top + sz(54f, 32f)
        val sh = sz(3f, 2f)
        drawDigits(c, time, r.centerX() + sh, cy + sh, k, L1)
        drawDigits(c, time, r.centerX(), cy, k, INK)
        val wp = ps(8f, INK).apply { textAlign = Paint.Align.CENTER }
        txt(c, weekday.uppercase(), r.centerX(), capBaseline(wp, r.top + sz(108f, 70f)), wp)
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

    /** Idle hint: a full-width dialog box (the layout puts it just above the dock). */
    override fun drawHint(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = ps(8f, INK).apply { textAlign = Paint.Align.CENTER }
        txt(c, clip(p, text, cx * 2 - 20), cx, capBaseline(p, cy), p)
    }

    override fun drawIdleHintBox(c: Canvas, cx: Float, cy: Float, text: String) {
        val h = sz(40f, 28f)
        val r = RectF(sz(12f, 8f), cy - h / 2, cx * 2 - sz(12f, 8f), cy + h / 2)
        dialog(c, r)
        val p = ps(8f, INK)
        txt(c, clip(p, text, r.width() - 40), r.left + sz(14f, 10f), capBaseline(p, cy - if (compact) 0f else 2f), p)
        if (!compact) moreArrow(c, r)
    }

    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) {
        val scale = if (diameter >= 60) 3 else 2
        val size = 12f * scale
        val x = Math.round(cx - size / 2).toFloat()
        val y = Math.round(cy - size / 2).toFloat()
        if (selected) {
            tile(c, cx, cy, diameter, INK, sz(4f, 3f))
            appIcon(c, app, x, y, scale, L0, INK)
            // ◀ cursor to the right of the pick (blinks).
            if (blinkOn) {
                val tx = Math.round(cx + diameter / 2 + sz(10f, 6f)).toFloat()
                val th = sz(14f, 10f)
                path.reset(); path.moveTo(tx, cy); path.lineTo(tx + th * 0.6f, cy - th / 2); path.lineTo(tx + th * 0.6f, cy + th / 2); path.close()
                crisp.color = INK; c.drawPath(path, crisp)
            }
        } else {
            tile(c, cx, cy, diameter, L1, if (diameter >= 46) 3f else 2f)
            appIcon(c, app, x, y, scale, INK, L1)
        }
    }

    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        val p = ps(8f, INK).apply { textAlign = Paint.Align.CENTER }
        txt(c, clip(p, text.uppercase(), labelMax(70f, 54f)), cx, capBaseline(p, top + sz(7f, 5f)), p)
    }

    override fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String) {
        dialog(c, r)
        val cy = r.centerY()
        val k = sz(5, 4)
        val tx = r.left + sz(16f, 10f) + digitsWidth(time, k) / 2f
        drawDigits(c, time, tx, cy, k, INK)
        val wp = ps(8f, INK).apply { textAlign = Paint.Align.RIGHT }
        txt(c, weekday.uppercase().take(if (compact) 3 else 9), r.right - sz(16f, 10f), capBaseline(wp, cy), wp)
    }

    override fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int) {
        dialog(c, r)
        if (total > visible) {
            val x = r.right - 11
            val top = r.top + 10; val bottom = r.bottom - 10
            crisp.color = L1; c.drawRect(x, top, x + 3, bottom, crisp)
            val h = (bottom - top) * visible / total
            val y = top + (bottom - top - h) * first / (total - visible).coerceAtLeast(1)
            crisp.color = INK; c.drawRect(x, Math.round(y).toFloat(), x + 3, Math.round(y + h).toFloat(), crisp)
        }
    }

    override fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean) {
        val fg = if (selected) L0 else INK
        val row = RectF(r.left + 2, r.top + 1, r.right, r.bottom - 1)
        if (selected) { crisp.color = INK; c.drawRect(row, crisp) }
        val cy = r.centerY()
        if (app != null) {
            val size = sz(30f, 26f)
            tile(c, r.left + sz(20f, 17f), cy, size, if (selected) L0 else L1, 0f)
            appIcon(c, app, Math.round(r.left + sz(20f, 17f) - 12).toFloat(), Math.round(cy - 12).toFloat(), 2, INK, if (selected) L0 else L1)
        }
        val x = r.left + sz(42f, 36f)
        val tp = ps(8f, fg).apply { textAlign = Paint.Align.RIGHT }
        val tw = if (time.isEmpty()) 0f else tp.measureText(time) + 6
        txt(c, time, r.right - 8, capBaseline(tp, cy - sz(8f, 7f)), tp)
        val hp = ps(8f, fg)
        txt(c, ellipsize(hp, title, r.right - 8 - tw - x), x, capBaseline(hp, cy - sz(8f, 7f)), hp)
        if (text.isNotEmpty()) {
            val bp = ps(8f, fg)
            txt(c, ellipsize(bp, text, r.right - 8 - x), x, capBaseline(bp, cy + sz(9f, 7f)), bp)
        }
    }

    override fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = ps(sz(16f, 8f), INK).apply { textAlign = Paint.Align.CENTER }
        val w = Math.round(p.measureText(text) + 40).toFloat()
        val h = sz(44f, 32f)
        val r = RectF(Math.round(cx - w / 2).toFloat(), cy - h / 2, 0f, cy + h / 2).also { it.right = it.left + w }
        dialog(c, r)
        txt(c, text, r.centerX(), capBaseline(p, cy), p)
    }

    override fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean) {
        val fg = if (selected) L0 else INK
        if (selected) { crisp.color = INK; c.drawRect(r, crisp) }
        else { crisp.color = INK; c.drawRect(r.left, r.bottom - 2, r.right, r.bottom, crisp) }
        val cy = r.centerY()
        val lp = ps(8f, fg)
        txt(c, label.uppercase(), r.left + 10, capBaseline(lp, cy), lp)
        val vp = ps(8f, fg).apply { textAlign = Paint.Align.RIGHT }
        txt(c, value, r.right - 10, capBaseline(vp, cy), vp)
    }

    override fun drawPreviewFrame(c: Canvas, r: RectF) = box(c, r, 4f)

    /** App name in a dialog box, centred over the art panel. */
    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {
        val s = text.uppercase()
        var p = ps(16f, INK)
        if (p.measureText(s) > maxWidth - 28) p = ps(8f, INK)
        val shown = clip(p, s, maxWidth - 28)
        val w = Math.round(p.measureText(shown) + 28).toFloat()
        val h = sz(36f, 28f)
        val l = Math.round(left + (maxWidth - w) / 2).toFloat()
        val r = RectF(l, top, l + w, top + h)
        dialog(c, r)
        p.textAlign = Paint.Align.CENTER
        txt(c, shown, r.centerX(), capBaseline(p, r.centerY()), p)
    }

    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {
        box(c, r, sz(5f, 4f), ditherPaint)
        val scale = sz(11, 8)
        val size = 12f * scale
        appIcon(c, app, Math.round(r.centerX() - size / 2).toFloat(), Math.round(r.centerY() - size / 2).toFloat(), scale, INK, L0)
    }

    /** Menu hint: a dialog box ending at [right], text right-aligned, with the ▼. */
    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {
        val p = ps(8f, INK).apply { textAlign = Paint.Align.RIGHT }
        val h = sz(40f, 28f)
        val w = maxOf(p.measureText(text) + 44, sz(220f, 150f))
        val r = RectF(Math.round(right - w).toFloat(), cy - h / 2, right, cy + h / 2)
        dialog(c, r)
        txt(c, text, r.right - sz(22f, 12f), capBaseline(p, cy - if (compact) 0f else 2f), p)
        if (!compact) moreArrow(c, r)
    }
}
