package com.tt990.launcher.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.tt990.launcher.data.AppEntry
import com.tt990.launcher.data.Role
import kotlin.math.abs

/**
 * 2a Sidekick Carousel, Gloss. Pastel gel bars (hard stop at 50%), silver gel strip and
 * soft keys, glass orbs with a white highlight, line icons, pixel clock with a white shadow.
 */
class GlossTheme(fonts: Fonts) : PixelKit(fonts) {

    var pal: GlossPalette = GlossPalette.ALL[0]

    private val shaded = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val smooth = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // Silver gel (status strip, soft keys).
    private val SILVER = intArrayOf(c("#FFFFFF"), c("#DDE2EA"), c("#C6CDD8"), c("#E6EAF0"))
    private val SILVER_LINE = c("#8C96A4")

    /** Orb colours: light, base, dark, border (pink, peach, butter, sky, lilac, mint, aqua). */
    private val ORBS = listOf(
        listOf("#FFE3EE", "#F9B8D0", "#D98AAA", "#C77A99"),
        listOf("#FFE8D9", "#FFC9A6", "#E09A70", "#C98A66"),
        listOf("#FFF6D6", "#FFE39A", "#D9B45A", "#C9A24A"),
        listOf("#E3F2FF", "#AED6F7", "#7AAEDC", "#6A9CC9"),
        listOf("#F5E8FF", "#DDBDF5", "#A985D0", "#9C78C4"),
        listOf("#E3FAEE", "#AEE8CB", "#7CC4A0", "#6AAE8C"),
        listOf("#E0FAFA", "#AEEDEF", "#6CC4C8", "#5AB0B4"),
    ).map { o -> o.map(::c).toIntArray() }

    private fun c(s: String) = Color.parseColor(s)

    private fun orbFor(app: AppEntry): IntArray = ORBS[when (app.role) {
        Role.PHONE -> 0; Role.TEXT -> 1; Role.CONTACTS -> 2; Role.CAMERA -> 3; Role.MUSIC -> 4
        Role.MAPS -> 5; Role.ALARM -> 6; Role.CALENDAR -> 2; Role.SETTINGS -> 3; Role.TORCH -> 2
        Role.LAUNCHER -> 4; Role.PALETTE -> 6; Role.RINGER -> 1; Role.FAVORITES -> 0
        null -> abs(app.component.packageName.hashCode()) % ORBS.size
    }]

    // ---- line icons (24x24, stroke 2.2) ----

    private val ICONS: Map<Role, Path> = mapOf(
        Role.PHONE to "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z",
        Role.TEXT to "M4 5h16v11H9l-5 4z",
        Role.CONTACTS to "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M4 21v-1a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v1",
        Role.CAMERA to "M3 9a2 2 0 0 1 2-2h2l2-3h6l2 3h2a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z M12 17a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7z",
        Role.MUSIC to "M9 18V5l11-2v13 M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0z M20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
        Role.MAPS to "M9 4 3 6v14l6-2 6 2 6-2V4l-6 2z M9 4v14 M15 6v14",
        Role.ALARM to "M12 21a8 8 0 1 0 0-16 8 8 0 0 0 0 16z M12 9v4l2 2 M5 3 2 6 M22 6l-3-3",
        Role.CALENDAR to "M3 6a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z M16 2v4 M8 2v4 M3 10h18",
        Role.SETTINGS to "M4 6h16 M4 12h16 M4 18h16 M8 4v4 M16 10v4 M10 16v4",
        Role.TORCH to "M7 3h10v4l-2 3v11H9V10L7 7z M7 7h10 M12 13v2",
        Role.LAUNCHER to "M4 6h16 M4 12h16 M4 18h16 M8 4v4 M16 10v4 M10 16v4",
        Role.PALETTE to "M12 3a9 9 0 1 0 0 18c1.5 0 2-1 2-2s-1-2 0-3h3a4 4 0 0 0 4-4c0-5-4-9-9-9z M7.5 11.5h.5 M10 7.5h.5 M15 7.5h.5",
        Role.RINGER to "M6 16v-5a6 6 0 0 1 12 0v5l2 2H4z M10 20a2 2 0 0 0 4 0",
        Role.FAVORITES to "M12 3L14.6 8.6L20.7 9.3L16.2 13.5L17.4 19.5L12 16.6L6.6 19.5L7.8 13.5L3.3 9.3L9.4 8.6z",
    ).mapValues { Svg.parse(it.value) }

    private fun lineIcon(c: Canvas, role: Role, cx: Float, cy: Float, size: Float, color: Int = pal.ink) {
        val path = ICONS[role] ?: return
        c.save()
        c.translate(cx - size / 2, cy - size / 2)
        c.scale(size / 24f, size / 24f)
        iconPaint.color = color; iconPaint.strokeWidth = 2.2f
        c.drawPath(path, iconPaint)
        c.restore()
    }

    // ---- primitives ----

    /** Gel fill: [top] to [base] in the upper half, hard stop, [low] to [base2] below. */
    private fun gel(c: Canvas, r: RectF, radius: Float, top: Int, base: Int, low: Int, base2: Int, border: Int?) {
        shaded.shader = LinearGradient(0f, r.top, 0f, r.bottom, intArrayOf(top, base, low, base2),
            floatArrayOf(0f, 0.5f, 0.51f, 1f), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, radius, radius, shaded)
        shaded.shader = null
        if (border != null) {
            stroke.color = border; stroke.strokeWidth = 1f
            c.drawRoundRect(r.left + 0.5f, r.top + 0.5f, r.right - 0.5f, r.bottom - 0.5f, radius, radius, stroke)
        }
    }

    private fun accentGel(c: Canvas, r: RectF, radius: Float) =
        gel(c, r, radius, pal.gelTop, pal.gelBase, pal.gelLow, pal.gelBase, pal.gelBorder)

    private fun silverGel(c: Canvas, r: RectF) =
        gel(c, r, 0f, SILVER[0], SILVER[1], SILVER[2], SILVER[3], null)

    private fun bold(size: Float, color: Int = pal.ink) = font(fonts.sansBold, size, color)

    /** Text with a 1px white shadow below-right. */
    private fun shadowText(c: Canvas, s: String, x: Float, y: Float, p: Paint, off: Float = 1f) {
        val col = p.color
        p.color = Color.WHITE; c.drawText(s, x + off, y + off, p)
        p.color = col; c.drawText(s, x, y, p)
    }

    /** Glass orb centred on (cx, cy). */
    private fun orb(c: Canvas, cx: Float, cy: Float, d: Float, o: IntArray, selected: Boolean) {
        val r = d / 2
        if (selected) {
            fill.color = pal.gelBorder; c.drawCircle(cx, cy, r + 7, fill)
            fill.color = Color.WHITE; c.drawCircle(cx, cy, r + 5, fill)
        } else {
            fill.color = Color.argb(204, 255, 255, 255); c.drawCircle(cx, cy, r + 2, fill)
        }
        // Soft drop shadow.
        fill.color = Color.argb(60, 46, 37, 80); c.drawCircle(cx, cy + 3, r, fill)
        // Body: radial gradient from below (CSS "circle at 50% 115%").
        val gy = cy + 1.3f * r
        shaded.shader = RadialGradient(cx, gy, 2.51f * r, intArrayOf(o[0], o[1], o[2]), floatArrayOf(0f, 0.58f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, shaded)
        shaded.shader = null
        stroke.color = o[3]; stroke.strokeWidth = 1f
        c.drawCircle(cx, cy, r - 0.5f, stroke)
    }

    /** White highlight in the top part of an orb. */
    private fun shine(c: Canvas, cx: Float, cy: Float, d: Float) {
        val top = cy - d / 2 + d * 0.054f
        val hr = RectF(cx - d * 0.34f, top, cx + d * 0.34f, top + d * 0.39f)
        shaded.shader = LinearGradient(0f, hr.top, 0f, hr.bottom, Color.argb(242, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawOval(hr, shaded)
        shaded.shader = null
    }

    private fun orbIcon(c: Canvas, app: AppEntry, cx: Float, cy: Float, d: Float) {
        val role = app.role
        if (role != null) lineIcon(c, role, cx, cy, d * 0.46f)
        else app.icon?.let {
            val s = (d * 0.62f).toInt()
            it.setBounds((cx - s / 2).toInt(), (cy - s / 2).toInt(), (cx + s / 2).toInt(), (cy + s / 2).toInt())
            it.draw(c)
        }
    }

    // ---- CarouselTheme ----

    override fun drawBackground(c: Canvas, r: RectF) {
        shaded.shader = LinearGradient(0f, r.top, 0f, r.bottom, pal.bg, floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(r, shaded)
        shaded.shader = null
        // Baby-blue swooshes (two white ellipse rings low on the screen).
        stroke.color = Color.argb(115, 255, 255, 255); stroke.strokeWidth = 16f
        c.drawOval(RectF(-99f, 230f, 379f, 418f), stroke)
        stroke.color = Color.argb(178, 255, 255, 255); stroke.strokeWidth = 5f
        c.drawOval(RectF(-50f, 270f, 362f, 433f), stroke)
    }

    override fun drawMenuBackground(c: Canvas, r: RectF) {
        val cy = r.top + r.height() * 0.45f
        shaded.shader = RadialGradient(r.centerX(), cy, 300f, pal.menu, floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(r, shaded)
        shaded.shader = null
    }

    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        silverGel(c, RectF(r.left, r.top, r.right, r.bottom - 1))
        fill.color = SILVER_LINE; c.drawRect(r.left, r.bottom - 1, r.right, r.bottom, fill)
        val cy = r.top + (r.height() - 1) / 2f
        val lx = r.left + sz(10f, 6f)
        pixelIcon(c, PixelIcons.spider, lx, Math.round(cy - 7).toFloat(), 2, pal.ink, pal.ink)
        icons.forEachIndexed { i, g -> pixelIcon(c, g, lx + sz(24f, 20f) + i * sz(18f, 16f), Math.round(cy - 7).toFloat(), 2, pal.ink, SILVER[1]) }
        val t = bold(sz(13f, 11f)).apply { textAlign = Paint.Align.RIGHT }
        shadowText(c, dateTime, r.right - sz(10f, 6f), capBaseline(t, cy), t)
    }

    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        silverGel(c, RectF(r.left, r.top + 1, r.right, r.bottom))
        fill.color = SILVER_LINE; c.drawRect(r.left, r.top, r.right, r.top + 1, fill)
        val cy = r.centerY()
        val p = bold(sz(14f, 12f))
        val base = capBaseline(p, cy)
        val pad = sz(14f, 8f)
        c.drawText(left, r.left + pad, base, p)
        p.textAlign = Paint.Align.RIGHT
        c.drawText(right, r.right - pad, base, p)
        if (center.isNotEmpty()) {
            p.textAlign = Paint.Align.CENTER
            val w = p.measureText(center) + sz(26f, 20f)
            val ph = sz(11f, 9f)
            val pill = RectF(r.centerX() - w / 2, cy - ph, r.centerX() + w / 2, cy + ph)
            accentGel(c, pill, ph - 1)
            c.drawText(center, r.centerX(), base, p)
        }
    }

    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float) = maxWidth

    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {
        val k = digitScale(time, r.width(), sz(9, 7))
        val dy = sz(44f, 28f); val sh = sz(3f, 2f)
        drawDigits(c, time, r.centerX() + sh, r.top + dy + sh, k, Color.WHITE)
        drawDigits(c, time, r.centerX(), r.top + dy, k, pal.ink)
        datePill(c, r.centerX(), r.top + sz(103f, 70f), weekday)
    }

    private fun datePill(c: Canvas, cx: Float, cy: Float, s: String) {
        val p = bold(sz(14f, 11f)).apply { textAlign = Paint.Align.CENTER }
        val w = p.measureText(s) + sz(24f, 18f)
        val hh = sz(11f, 9f)
        val pr = RectF(cx - w / 2, cy - hh, cx + w / 2, cy + hh)
        fill.color = Color.argb(178, 255, 255, 255); c.drawRoundRect(pr, 10f, 10f, fill)
        stroke.color = Color.WHITE; stroke.strokeWidth = 1f; c.drawRoundRect(pr, 10f, 10f, stroke)
        c.drawText(s, cx, capBaseline(p, cy), p)
    }

    override fun drawSideBars(c: Canvas, x: Float, top: Float, filled: Int, rightSide: Boolean, glyph: PixelIcon) {
        for (i in 0 until 5) {
            val w = if (rightSide) 6f + 2 * i else 14f - 2 * i
            val rank = if (rightSide) 4 - i else i
            crisp.color = if (rank < filled) pal.ink else pal.dim
            val y = top + i * 9
            if (rightSide) c.drawRect(x - w, y, x, y + 6, crisp) else c.drawRect(x, y, x + w, y + 6, crisp)
        }
        pixelIcon(c, glyph, if (rightSide) x - 14 else x, top + 45, 2, pal.ink, Color.WHITE)
    }

    override fun drawHint(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = bold(sz(14f, 12f)).apply { textAlign = Paint.Align.CENTER }
        shadowText(c, text, cx, capBaseline(p, cy), p)
    }

    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) {
        orb(c, cx, cy, diameter, orbFor(app), selected)
        orbIcon(c, app, cx, cy, diameter)
        shine(c, cx, cy, diameter)
        if (onIdle && !selected) glint(c, cx, cy, diameter)
    }

    private val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(217, 255, 255, 255) }
    private val orbClip = android.graphics.Path()

    /**
     * Idle (2a): a white glint sweeps across each dock orb every 5 s, one after the other
     * (0.15 s apart). Mockup orb 56 px: bar 12 x 84, tilted 25 degrees, from left -34 to 70.
     */
    private fun glint(c: Canvas, cx: Float, cy: Float, d: Float) {
        if (!animate) return
        val slot = (cx / sz(320f, 240f) * 4).toInt()       // dock position, 0..3 left to right
        val t = phase(5000, -150L * slot)
        if (t < 0.75f) return
        val f = d / 56f
        val left = cx - d / 2 + (-34f + 104f * ease((t - 0.75f) / 0.25f)) * f
        val top = cy - d / 2 - 14f * f
        orbClip.reset(); orbClip.addCircle(cx, cy, d / 2, android.graphics.Path.Direction.CW)
        c.save(); c.clipPath(orbClip)
        c.rotate(25f, left + 6f * f, top + 42f * f)
        c.drawRect(left, top, left + 12f * f, top + 84f * f, glintPaint)
        c.restore()
    }

    override fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean = true

    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        val p = bold(sz(11f, 9f)).apply { textAlign = Paint.Align.CENTER }
        var s = text
        val max = labelMax(78f, 58f)
        while (s.length > 3 && p.measureText(s) > max) s = s.dropLast(1)
        if (s != text) s = s.dropLast(1) + "."
        shadowText(c, s, cx, capBaseline(p, top + sz(6f, 5f)), p)
    }

    override fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String) {
        fill.color = Color.argb(150, 255, 255, 255); c.drawRoundRect(r, 14f, 14f, fill)
        stroke.color = Color.WHITE; stroke.strokeWidth = 1.5f; c.drawRoundRect(r, 14f, 14f, stroke)
        val cy = r.centerY()
        val k = sz(5, 4)
        val tx = r.left + sz(16f, 10f) + digitsWidth(time, k) / 2f
        drawDigits(c, time, tx + 2, cy + 2, k, Color.WHITE)
        drawDigits(c, time, tx, cy, k, pal.ink)
        val wp = bold(sz(14f, 11f)).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(weekday, r.right - sz(16f, 10f), capBaseline(wp, cy), wp)
    }

    override fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int) {
        fill.color = Color.argb(190, 255, 255, 255); c.drawRoundRect(r, 14f, 14f, fill)
        stroke.color = pal.gelBorder; stroke.strokeWidth = 1f; c.drawRoundRect(r, 14f, 14f, stroke)
        if (total > visible) {
            val x = r.right - 10
            val top = r.top + 10; val bottom = r.bottom - 10
            fill.color = pal.dim; c.drawRoundRect(x, top, x + 5, bottom, 2.5f, 2.5f, fill)
            val h = (bottom - top) * visible / total
            val y = top + (bottom - top - h) * first / (total - visible).coerceAtLeast(1)
            accentGel(c, RectF(x - 1, y, x + 6, y + h), 3f)
        }
    }

    override fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean) {
        if (selected) accentGel(c, r, 10f)
        val cy = r.centerY()
        if (app != null) drawAppCircle(c, r.left + sz(20f, 16f), cy - 1, sz(30f, 28f), app, false)
        val x = r.left + sz(42f, 34f)
        val tp = font(fonts.sans, sz(11f, 9f), pal.ink).apply { textAlign = Paint.Align.RIGHT }
        val tw = if (time.isEmpty()) 0f else tp.measureText(time) + 6
        c.drawText(time, r.right - 8, capBaseline(tp, cy - sz(8f, 7f)), tp)
        val hp = bold(sz(13f, 11f))
        c.drawText(ellipsize(hp, title, r.right - 8 - tw - x), x, capBaseline(hp, cy - sz(8f, 7f)), hp)
        if (text.isNotEmpty()) {
            val bp = font(fonts.sans, sz(12f, 10f), pal.ink)
            c.drawText(ellipsize(bp, text, r.right - 8 - x), x, capBaseline(bp, cy + sz(9f, 7f)), bp)
        }
    }

    override fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = bold(17f).apply { textAlign = Paint.Align.CENTER }
        val w = p.measureText(text) + 36
        val r = RectF(cx - w / 2, cy - 18, cx + w / 2, cy + 18)
        fill.color = Color.argb(70, 46, 37, 80); c.drawRoundRect(r.left, r.top + 3, r.right, r.bottom + 3, 18f, 18f, fill)
        accentGel(c, r, 18f)
        shadowText(c, text, cx, capBaseline(p, cy), p)
    }

    override fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean) {
        if (selected) accentGel(c, r, 10f)
        else {
            fill.color = Color.argb(178, 255, 255, 255); c.drawRoundRect(r, 10f, 10f, fill)
            stroke.color = SILVER_LINE; stroke.strokeWidth = 1f; c.drawRoundRect(r, 10f, 10f, stroke)
        }
        val cy = r.centerY()
        val lp = font(fonts.sans, 12f, pal.ink)
        c.drawText(label, r.left + 12, capBaseline(lp, cy), lp)
        val vp = bold(14f).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(ellipsize(vp, value, r.width() * 0.6f), r.right - 12, capBaseline(vp, cy), vp)
    }

    override fun drawPreviewFrame(c: Canvas, r: RectF) {
        fill.color = Color.argb(60, 46, 37, 80); c.drawRoundRect(r.left, r.top + 3, r.right, r.bottom + 3, 6f, 6f, fill)
        fill.color = Color.WHITE; c.drawRoundRect(r, 6f, 6f, fill)
        stroke.color = SILVER_LINE; stroke.strokeWidth = 1f; c.drawRoundRect(r, 6f, 6f, stroke)
    }

    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {
        val pad = sz(30f, 22f); val h = sz(34f, 26f)
        val p = bold(sz(20f, 15f))
        while (p.measureText(text) > maxWidth - pad && p.textSize > 10f) p.textSize -= 1f
        val w = p.measureText(text) + pad
        val r = RectF(left, top, left + w, top + h)
        accentGel(c, r, h / 2)
        p.textAlign = Paint.Align.CENTER
        shadowText(c, text, r.centerX(), capBaseline(p, r.centerY()), p)
    }

    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {
        val d = minOf(r.width(), r.height()) - 24
        val cx = r.centerX(); val cy = r.centerY()
        fill.color = Color.argb(70, 46, 37, 80); c.drawCircle(cx, cy + 8, d / 2 + 4, fill)
        orb(c, cx, cy, d, orbFor(app), true)
        val role = app.role
        if (role != null) lineIcon(c, role, cx, cy, d * 0.44f)
        else app.icon?.let {
            val s = (d * 0.56f).toInt()
            it.setBounds((cx - s / 2).toInt(), (cy - s / 2).toInt(), (cx + s / 2).toInt(), (cy + s / 2).toInt())
            it.draw(c)
        }
        shine(c, cx, cy, d)
    }

    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {
        val p = bold(sz(14f, 11f)).apply { textAlign = Paint.Align.CENTER }
        val w = p.measureText(text) + sz(28f, 20f)
        val hh = sz(13f, 10f)
        val r = RectF(right - w, cy - hh, right, cy + hh)
        fill.color = pal.gelBorder; c.drawRoundRect(r.left, r.top + 2, r.right, r.bottom + 2, 12f, 12f, fill)
        fill.color = Color.WHITE; c.drawRoundRect(r, 12f, 12f, fill)
        stroke.color = pal.gelBorder; stroke.strokeWidth = 1f; c.drawRoundRect(r, 12f, 12f, stroke)
        c.drawText(text, r.centerX(), capBaseline(p, cy), p)
    }

}
