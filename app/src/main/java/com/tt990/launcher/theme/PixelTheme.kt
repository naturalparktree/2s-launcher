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
import kotlin.math.abs

/** 2b Sidekick Carousel, Pixel. */
open class PixelTheme(fonts: Fonts) : PixelKit(fonts) {

    /** Current colour variation. */
    var pal: PixelPalette = PixelPalette.ALL[0]

    open fun colorFor(app: AppEntry): Int = when (app.role) {
        Role.PHONE -> pal.apps[0]
        Role.TEXT -> pal.apps[1]
        Role.CONTACTS -> pal.apps[2]
        Role.CAMERA -> pal.apps[3]
        Role.MUSIC -> pal.apps[4]
        Role.MAPS -> pal.apps[5]
        Role.ALARM -> pal.apps[6]
        Role.CALENDAR -> pal.apps[2]
        Role.SETTINGS -> pal.apps[3]
        Role.TORCH -> pal.apps[2]
        Role.LAUNCHER -> pal.apps[4]
        Role.PALETTE -> pal.apps[6]
        Role.RINGER -> pal.apps[1]
        Role.FAVORITES -> pal.apps[0]
        null -> pal.apps[abs(app.component.packageName.hashCode()) % pal.apps.size]
    }

    // ---- primitives ----------------------------------------------------------------------

    /** White (or [color]) rounded panel with a 2px ink border and a hard shadow. */
    protected fun panel(c: Canvas, r: RectF, radius: Float, shadow: Float, color: Int = pal.panel) {
        fill.color = pal.shadow
        if (shadow > 0) c.drawRoundRect(r.left + shadow, r.top + shadow, r.right + shadow, r.bottom + shadow, radius, radius, fill)
        fill.color = pal.ink; c.drawRoundRect(r, radius, radius, fill)
        fill.color = color
        c.drawRoundRect(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2, radius - 2, radius - 2, fill)
    }

    protected fun drawIcon(c: Canvas, icon: PixelIcon, x: Float, y: Float, scale: Int, light: Int = Color.WHITE, dark: Int = pal.ink) =
        pixelIcon(c, icon, x, y, scale, dark, light)

    // ---- CarouselTheme -------------------------------------------------------------------

    override fun drawBackground(c: Canvas, r: RectF) { c.drawColor(pal.bg) }

    // Idle scenery (2b): three clouds drifting left, a plane climbing across every 12 s.
    private val CLOUD = PixelIcon.parse("M3 0h4v1h2v1h2v3h-11v-2h1v-1h2z")
    private val PLANE = PixelIcon.parse("M0 0h2v1h-2z M0 1h5v1h-5z M0 2h10v1h-10z M2 3h5v1h-5z M3 4h2v1h-2z")
    private val PLANE_STRIPE = PixelIcon.parse("M2 2h6v1h-6z")

    override fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean {
        // Mockup units: 340 wide, 410 tall content area.
        val fx = r.width() / 340f; val fy = r.height() / 410f
        val cloud = mix(pal.bg, Color.WHITE, 0.6f)
        // scale (px per cloud pixel), top, period, CSS delay as offset
        val clouds = arrayOf(floatArrayOf(6f, 18f, 26000f, 4000f), floatArrayOf(4f, 70f, 34000f, 20000f), floatArrayOf(5f, 250f, 30000f, 12000f))
        for (cl in clouds) {
            val k = if (compact) maxOf(2f, Math.round(cl[0] * 0.7f).toFloat()) else cl[0]
            val t = phase(cl[2].toLong(), cl[3].toLong())
            sprite(c, CLOUD, (380f - 500f * t) * fx, r.top + cl[1] * fy, k, cloud)
        }
        val t = phase(12000)
        if (animate && t < 0.6f) {
            val u = t / 0.6f
            val x = (-40f + 420f * u) * fx; val y = r.top + (150f - 120f * u) * fy
            val k = sz(3f, 2f)
            sprite(c, PLANE, x, y + 2, k, pal.ink)
            sprite(c, PLANE, x, y, k, Color.WHITE)
            sprite(c, PLANE_STRIPE, x, y, k, mix(pal.bg, pal.ink, 0.15f))
        }
        return true
    }

    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        fill.color = pal.strip; c.drawRect(r.left, r.top, r.right, r.bottom - 2, fill)
        fill.color = pal.shadow; c.drawRect(r.left, r.bottom - 2, r.right, r.bottom, fill)
        val cy = r.top + (r.height() - 2) / 2f

        // Logo badge: pixel spider.
        val lx = r.left + sz(10f, 6f)
        drawIcon(c, PixelIcons.spider, lx, Math.round(cy - 7).toFloat(), 2, dark = pal.onBg)
        icons.forEachIndexed { i, g -> drawIcon(c, g, lx + sz(24f, 20f) + i * sz(18f, 16f), Math.round(cy - 7).toFloat(), 2, light = pal.strip, dark = pal.onBg) }

        val t = font(fonts.silkscreen, sz(12f, 10f), pal.onBg).apply { textAlign = Paint.Align.RIGHT }
        txt(c, dateTime, r.right - sz(10f, 6f), capBaseline(t, cy), t)
    }

    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        fill.color = pal.softBar; c.drawRect(r, fill)
        val cy = r.centerY()
        val p = font(fonts.silkscreen, sz(13f, 11f), pal.softText)
        val base = capBaseline(p, cy)
        val pad = sz(12f, 8f)
        txt(c, left, r.left + pad, base, p)
        p.textAlign = Paint.Align.RIGHT
        txt(c, right, r.right - pad, base, p)

        if (center.isNotEmpty()) {
            p.textAlign = Paint.Align.CENTER
            val w = Math.round(p.measureText(center) + sz(24f, 16f)).toFloat()
            val ph = sz(12f, 9f)
            val pill = RectF(Math.round(r.centerX() - w / 2).toFloat(), cy - ph, 0f, cy + ph)
            pill.right = pill.left + w
            crisp.color = pal.softText; c.drawRect(pill, crisp)
            crisp.color = pal.accent; c.drawRect(pill.left + 2, pill.top + 2, pill.right - 2, pill.bottom - 2, crisp)
            p.color = pal.ink
            txt(c, center, pill.centerX(), base, p)
        }
    }

    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float): Float {
        val padX = sz(48f, 28f)
        val tw = digitsWidth(time, digitScale(time, maxWidth - padX, sz(8, 6)))
        val ww = font(fonts.silkscreen, sz(14f, 11f), pal.ink).measureText(weekday)
        return minOf(maxWidth, Math.round(maxOf(tw.toFloat(), ww) + padX).toFloat())
    }

    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {
        panel(c, r, sz(12f, 9f), sz(4f, 3f))
        if (compact) {
            // 84px card: digits (42px at scale 6) centred at 30, weekday at 66.
            drawDigits(c, time, r.centerX(), r.top + 30, digitScale(time, r.width() - 28, 6), pal.ink)
            val wp = font(fonts.silkscreen, 11f, pal.ink).apply { textAlign = Paint.Align.CENTER }
            txt(c, weekday, r.centerX(), capBaseline(wp, r.top + 66), wp)
            return
        }
        // Content box: 2px border + 14px padding top; time line is 80px, weekday line 16px.
        val top = r.top + 16
        drawDigits(c, time, r.centerX(), top + 40, digitScale(time, r.width() - 48, 8), pal.ink)
        val wp = font(fonts.silkscreen, 14f, pal.ink).apply { textAlign = Paint.Align.CENTER }
        txt(c, weekday, r.centerX(), capBaseline(wp, top + 80 + 8), wp)
    }

    override fun drawSideBars(c: Canvas, x: Float, top: Float, filled: Int, rightSide: Boolean, glyph: PixelIcon) {
        for (i in 0 until 5) {
            // Left: widths 14,12,10,8,6 (longest first). Right: 6,8,10,12,14.
            val w = if (rightSide) 6f + 2 * i else 14f - 2 * i
            val rank = if (rightSide) 4 - i else i  // 0 = longest bar
            crisp.color = if (rank < filled) pal.onBg else pal.dim
            val y = top + i * 9
            if (rightSide) c.drawRect(x - w, y, x, y + 6, crisp) else c.drawRect(x, y, x + w, y + 6, crisp)
        }
        val gy = top + 5 * 9
        drawIcon(c, glyph, if (rightSide) x - 14 else x, gy, 2, dark = pal.onBg)
    }

    override fun drawHint(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = font(fonts.pixelifyBold, sz(16f, 13f), pal.onBg).apply { textAlign = Paint.Align.CENTER }
        txt(c, text, cx, capBaseline(p, cy), p)
    }

    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) {
        val r = diameter / 2
        val shadow = if (selected) 4f else if (diameter >= 50) 3f else 2f
        fill.color = pal.shadow
        c.drawCircle(cx + shadow, cy + shadow, r, fill)
        fill.color = pal.ink; c.drawCircle(cx, cy, r, fill)
        fill.color = colorFor(app)
        c.drawCircle(cx, cy, r - 2, fill)
        if (selected) {
            fill.color = Color.WHITE; c.drawCircle(cx, cy, r - 3, fill)
            fill.color = colorFor(app); c.drawCircle(cx, cy, r - 6, fill)
        }

        val scale = if (diameter >= 60) 3 else 2
        val size = 12f * scale
        val x = Math.round(cx - size / 2).toFloat()
        val y = Math.round(cy - size / 2).toFloat()
        val role = app.role
        if (role != null) {
            drawIcon(c, iconFor(role), x, y, scale)
        } else {
            pixelatedIcon(app)?.let { c.drawBitmap(it, null, RectF(x, y, x + size, y + size), bmpPaint) }
        }
    }

    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        val p = font(fonts.silkscreen, sz(11f, 9f), pal.onBg).apply { textAlign = Paint.Align.CENTER }
        var s = text
        val max = labelMax(78f, 58f)
        while (s.length > 3 && p.measureText(s) > max) s = s.dropLast(1)
        if (s != text) s = s.dropLast(1) + "."
        txt(c, s, cx, capBaseline(p, top + sz(6f, 5f)), p)
    }

    override fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String) {
        panel(c, r, 12f, 4f)
        val cy = r.centerY()
        val k = sz(5, 4)
        drawDigits(c, time, r.left + sz(16f, 10f) + digitsWidth(time, k) / 2f, cy, k, pal.ink)
        val wp = font(fonts.silkscreen, sz(14f, 10f), pal.ink).apply { textAlign = Paint.Align.RIGHT }
        txt(c, weekday, r.right - sz(16f, 10f), capBaseline(wp, cy), wp)
    }

    override fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int) {
        panel(c, r, 12f, 4f)
        if (total > visible) {
            val x = r.right - 9
            val top = r.top + 10; val bottom = r.bottom - 10
            crisp.color = pal.dim; c.drawRect(x, top, x + 3, bottom, crisp)
            val h = (bottom - top) * visible / total
            val y = top + (bottom - top - h) * first / (total - visible).coerceAtLeast(1)
            crisp.color = pal.ink; c.drawRect(x, Math.round(y).toFloat(), x + 3, Math.round(y + h).toFloat(), crisp)
        }
    }

    override fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean) {
        if (selected) {
            fill.color = pal.ink; c.drawRoundRect(r, 8f, 8f, fill)
            fill.color = pal.accent; c.drawRoundRect(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2, 6f, 6f, fill)
        }
        val cy = r.centerY()
        if (app != null) drawAppCircle(c, r.left + sz(20f, 16f), cy - 1, sz(30f, 28f), app, false)
        val x = r.left + sz(42f, 34f)
        val tp = font(fonts.pixelifyMedium, sz(12f, 10f), pal.ink).apply { textAlign = Paint.Align.RIGHT }
        val tw = if (time.isEmpty()) 0f else tp.measureText(time) + 6
        txt(c, time, r.right - 8, capBaseline(tp, cy - sz(8f, 7f)), tp)
        val hp = font(fonts.pixelifyBold, sz(14f, 12f), pal.ink)
        txt(c, ellipsize(hp, title, r.right - 8 - tw - x), x, capBaseline(hp, cy - sz(8f, 7f)), hp)
        if (text.isNotEmpty()) {
            val bp = font(fonts.pixelifyMedium, sz(13f, 11f), pal.ink)
            txt(c, ellipsize(bp, text, r.right - 8 - x), x, capBaseline(bp, cy + sz(9f, 7f)), bp)
        }
    }

    override fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = font(fonts.pixelifyBold, 20f, pal.ink).apply { textAlign = Paint.Align.CENTER }
        val w = Math.round(p.measureText(text) + 32).toFloat()
        val r = RectF(Math.round(cx - w / 2).toFloat(), cy - 18, 0f, cy + 18).also { it.right = it.left + w }
        panel(c, r, 18f, 4f, pal.accent)
        txt(c, text, r.centerX(), capBaseline(p, cy), p)
    }

    override fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean) {
        panel(c, r, 10f, if (selected) 3f else 0f, if (selected) pal.accent else pal.panel)
        val cy = r.centerY()
        val lp = font(fonts.silkscreen, 11f, pal.ink)
        txt(c, label, r.left + 12, capBaseline(lp, cy), lp)
        val vp = font(fonts.pixelifyBold, 16f, pal.ink).apply { textAlign = Paint.Align.RIGHT }
        txt(c, value, r.right - 12, capBaseline(vp, cy), vp)
    }

    override fun drawPreviewFrame(c: Canvas, r: RectF) = panel(c, r, 4f, 4f)

    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {
        val pad = sz(36f, 24f); val h = sz(33f, 26f)
        val p = font(fonts.pixelifyBold, sz(24f, 18f), pal.ink)
        while (p.measureText(text) > maxWidth - pad && p.textSize > 10f) p.textSize -= 1f
        val w = Math.round(p.measureText(text) + pad).toFloat()
        val r = RectF(left, top, left + w, top + h)
        fill.color = pal.ink; c.drawRoundRect(r, h / 2, h / 2, fill)
        fill.color = pal.panel; c.drawRoundRect(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2, h / 2 - 2, h / 2 - 2, fill)
        p.textAlign = Paint.Align.CENTER
        txt(c, text, r.centerX(), capBaseline(p, r.centerY()), p)
    }

    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {
        panel(c, r, sz(16f, 12f), sz(5f, 4f))
        val scale = sz(11, 8)
        val size = 12f * scale
        val x = Math.round(r.centerX() - size / 2).toFloat()
        val y = Math.round(r.centerY() - size / 2).toFloat()
        val role = app.role
        if (role != null) {
            drawIcon(c, iconFor(role), x, y, scale, colorFor(app))
        } else {
            pixelatedIcon(app)?.let { c.drawBitmap(it, null, RectF(x, y, x + size, y + size), bmpPaint) }
        }
    }

    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {
        val glyph = sz(24f, 12f)
        drawIcon(c, PixelIcons.keypad, right - glyph, cy - glyph / 2, sz(2, 1), dark = pal.onBg)
        val p = font(fonts.pixelifyBold, sz(17f, 13f), pal.onBg).apply { textAlign = Paint.Align.RIGHT }
        txt(c, text, right - glyph - sz(8f, 5f), capBaseline(p, cy), p)
    }
}
