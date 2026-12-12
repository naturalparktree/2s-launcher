package com.tt990.launcher.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.tt990.launcher.data.AppEntry
import com.tt990.launcher.data.Role
import kotlin.math.abs

/**
 * 2di Y2K Desktop. Win98 grey bevels on a striped desktop, gradient title bars, starfield
 * panes, a marquee, glitter text (Sniglet with glow), glossy hearts and candy orbs with
 * pixel icons. Chrome text in Pixelify Sans.
 */
class Y2kTheme(fonts: Fonts) : PixelKit(fonts) {

    var pal: Y2kPalette = Y2kPalette.ALL[0]

    private val GREY = Color.parseColor("#C0C0C0")
    private val DARK = Color.parseColor("#404040")
    private val WHITE = Color.WHITE
    private val BLACK = Color.BLACK
    private val ICON_LIGHT = Color.parseColor("#3A0A4A")
    private val TOOLTIP = Color.parseColor("#FFFFE1")

    private val shaded = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)

    private val HEART = Svg.parse("M12 21S2 14.5 2 7.5A5 5 0 0 1 12 5a5 5 0 0 1 10 2.5C22 14.5 12 21 12 21z")
    private val SPARKLE = Svg.parse("M12 0 14 10 24 12 14 14 12 24 10 14 0 12 10 10z")

    /** Candy orb colours: light, base, dark. */
    private val ORBS = listOf(
        listOf("#FFD0F0", "#FF5FB8", "#9A0F5C"), listOf("#C8FFFF", "#2BB0B8", "#0E5A60"),
        listOf("#E8D0FF", "#8A3FD1", "#3E1470"), listOf("#FFC2E4", "#E0359E", "#7A0A4C"),
        listOf("#D8F2FF", "#5FB8F0", "#1E5A8A"), listOf("#FFF4B8", "#F2C230", "#8A6400"),
        listOf("#FFD8F4", "#FF8AD1", "#A0306E"),
    ).map { o -> o.map(Color::parseColor).toIntArray() }

    private fun orbFor(app: AppEntry): IntArray = ORBS[when (app.role) {
        Role.PHONE -> 3; Role.TEXT -> 2; Role.CONTACTS -> 4; Role.CAMERA -> 5; Role.MUSIC -> 6
        Role.MAPS -> 1; Role.ALARM -> 0; Role.CALENDAR -> 4; Role.SETTINGS -> 2; Role.TORCH -> 5
        Role.LAUNCHER -> 0; Role.PALETTE -> 6; Role.RINGER -> 3; Role.FAVORITES -> 0
        null -> abs(app.component.packageName.hashCode()) % ORBS.size
    }]

    // ---- Win98 primitives ----

    /** Raised bevel: white top-left, dark bottom-right, grey face. */
    private fun raised(c: Canvas, r: RectF, face: Int = GREY) {
        crisp.color = DARK; c.drawRect(r, crisp)
        crisp.color = WHITE; c.drawRect(r.left, r.top, r.right - 2, r.bottom - 2, crisp)
        crisp.color = face; c.drawRect(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2, crisp)
    }

    /** Sunken bevel around [r]; returns the inner rect. */
    private fun sunken(c: Canvas, r: RectF): RectF {
        crisp.color = WHITE; c.drawRect(r, crisp)
        crisp.color = DARK; c.drawRect(r.left, r.top, r.right - 2, r.bottom - 2, crisp)
        return RectF(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2)
    }

    private fun titleGradient(r: RectF) =
        LinearGradient(r.left, 0f, r.right, 0f, pal.title1, pal.title2, Shader.TileMode.CLAMP)

    /** Title bar with [text] and a little "x" button. */
    private fun titleBar(c: Canvas, r: RectF, text: String) {
        shaded.shader = titleGradient(r); c.drawRect(r, shaded); shaded.shader = null
        val p = font(fonts.pixelifyBold, 11f, WHITE)
        txt(c, text, r.left + 4, capBaseline(p, r.centerY()), p)
        val b = RectF(r.right - 16, r.centerY() - 6, r.right - 2, r.centerY() + 6)
        raised(c, b)
        val xp = font(fonts.pixelifyBold, 9f, BLACK).apply { textAlign = Paint.Align.CENTER }
        txt(c, "x", b.centerX(), capBaseline(xp, b.centerY()), xp)
    }

    /** Night sky with two grids of stars. */
    private fun starfield(c: Canvas, r: RectF) {
        crisp.color = pal.space; c.drawRect(r, crisp)
        c.save(); c.clipRect(r)
        fill.color = WHITE
        var y = r.top + 1
        while (y < r.bottom) { var x = r.left + 1; while (x < r.right) { c.drawCircle(x, y, 1f, fill); x += 33 }; y += 36 }
        fill.color = pal.star
        y = r.top + 21
        while (y < r.bottom) { var x = r.left + 17; while (x < r.right) { c.drawCircle(x, y, 1f, fill); x += 47 }; y += 42 }
        c.restore()
    }

    private fun sparkle(c: Canvas, cx: Float, cy: Float, size: Float, color: Int) {
        c.save(); c.translate(cx - size / 2, cy - size / 2); c.scale(size / 24f, size / 24f)
        fill.color = color; c.drawPath(SPARKLE, fill)
        c.restore()
    }

    /** Glossy heart, [w] wide (24x22 artwork), top-left at (x, y). */
    private fun heart(c: Canvas, x: Float, y: Float, w: Float) {
        val k = w / 24f
        c.save(); c.translate(x, y); c.scale(k, k)
        shaded.shader = RadialGradient(8.4f, 6.6f, 19f, intArrayOf(WHITE, pal.heartLight, pal.heartDark),
            floatArrayOf(0f, 0.3f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(HEART, shaded); shaded.shader = null
        c.restore()
    }

    // Idle (2di): a glossy heart bounces round the desktop like a DVD logo, three sparkles twinkle.
    // Drawn in the overlay so they sit on top, as in the mockup.
    private val star = android.graphics.Path().apply {
        val pts = floatArrayOf(12f, 0f, 14f, 10f, 24f, 12f, 14f, 14f, 12f, 24f, 10f, 14f, 0f, 12f, 10f, 10f)
        moveTo(pts[0], pts[1]); var i = 2
        while (i < pts.size) { lineTo(pts[i], pts[i + 1]); i += 2 }
        close()
    }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean = !notifsShown

    override fun drawOverlay(c: Canvas, r: RectF) {
        if (!onIdle || notifsShown) return
        val top = sz(34f, 24f) + 8; val bottom = r.bottom - sz(36f, 26f) - 8
        val left = r.left + 8; val right = r.right - 8
        // Sparkles: size, x, y in mockup units (340 x 410), period, offset.
        val fx = (right - left) / 340f; val fy = (bottom - top) / 410f
        val sparkles = arrayOf(floatArrayOf(14f, 40f, 300f, 2200f, 0f), floatArrayOf(12f, 250f, 190f, 2800f, 1000f), floatArrayOf(10f, 170f, 350f, 2000f, 600f))
        for (sp in sparkles) {
            val w = (1 - Math.cos(2 * Math.PI * phase(sp[3].toLong(), sp[4].toLong()))).toFloat() / 2   // 0..1..0
            val k = sp[0] * sz(1f, 0.75f) / 24f * (0.6f + 0.4f * w)
            starPaint.color = Color.argb((255 * (0.15f + 0.85f * w)).toInt(), 255, 255, 255)
            c.save(); c.translate(left + sp[1] * fx, top + sp[2] * fy); c.scale(k, k); c.translate(-12f, -12f)
            c.drawPath(star, starPaint); c.restore()
        }
        val hw = sz(34f, 26f); val hh = hw * 22f / 24f
        val x = left + pingPong(7300) * (right - left - hw)
        val y = top + pingPong(5100) * (bottom - top - hh)
        shaded.setShadowLayer(6f, 0f, 0f, Color.argb(204, 255, 255, 255))
        heart(c, x, y, hw)
        shaded.clearShadowLayer()
    }

    /** Sniglet text with a pink/purple glow. */
    private fun glitter(c: Canvas, s: String, x: Float, y: Float, size: Float, align: Paint.Align, color: Int = pal.glitter) {
        glow.typeface = fonts.snigletBold; glow.textSize = size; glow.textAlign = align
        glow.color = color
        glow.setShadowLayer(size * 0.28f, 0f, 0f, pal.glow2); txt(c, s, x, y, glow)
        glow.setShadowLayer(size * 0.16f, 0f, 0f, pal.glow1); txt(c, s, x, y, glow)
        glow.setShadowLayer(size * 0.05f, 0f, 0f, WHITE); txt(c, s, x, y, glow)
        glow.clearShadowLayer()
    }

    private fun capBase(size: Float, tfSnig: Boolean, cy: Float): Float {
        val p = if (tfSnig) font(fonts.snigletBold, size, 0) else font(fonts.pixelifyBold, size, 0)
        return capBaseline(p, cy)
    }

    /** Magenta marquee strip with right-aligned text. */
    private fun marquee(c: Canvas, r: RectF, text: String, size: Float = 11f) {
        crisp.color = pal.marqueeFg; c.drawRect(r, crisp)
        crisp.color = pal.marqueeBg; c.drawRect(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2, crisp)
        val p = font(fonts.snigletBold, size, pal.marqueeFg).apply { textAlign = Paint.Align.RIGHT }
        c.save(); c.clipRect(r.left + 2, r.top, r.right - 2, r.bottom)
        txt(c, text, r.right - 6, capBaseline(p, r.centerY()), p)
        c.restore()
    }

    private fun deskText(c: Canvas, s: String, x: Float, y: Float, p: Paint) {
        val col = p.color
        p.color = pal.deskShadow; txt(c, s, x + 1, y + 1, p)
        p.color = col; txt(c, s, x, y, p)
    }

    // ---- CarouselTheme ----

    override fun drawBackground(c: Canvas, r: RectF) {
        // Striped border: 2px / 3px / 1px.
        var x = r.left
        while (x < r.right) {
            crisp.color = pal.stripes[0]; c.drawRect(x, r.top, x + 2, r.bottom, crisp)
            crisp.color = pal.stripes[1]; c.drawRect(x + 2, r.top, x + 5, r.bottom, crisp)
            crisp.color = pal.stripes[2]; c.drawRect(x + 5, r.top, x + 6, r.bottom, crisp)
            x += 6
        }
        crisp.color = WHITE; c.drawRect(r.left + 6, r.top + 6, r.right - 6, r.bottom - 6, crisp)
        crisp.color = pal.desktop; c.drawRect(r.left + 8, r.top + 8, r.right - 8, r.bottom - 8, crisp)
        heart(c, r.left - 16, r.top + 290, 62f)
        heart(c, r.right - 46, r.top + 262, 36f)
    }

    override fun drawMenuBackground(c: Canvas, r: RectF) {
        crisp.color = GREY; c.drawRect(r, crisp)
        starfield(c, sunken(c, RectF(r.left + 2, r.top + 3, r.right - 2, r.bottom - 1)))
    }

    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        raised(c, r)
        val bar = RectF(r.left + 3, r.top + 3, r.right - 3, r.bottom - 3)
        shaded.shader = titleGradient(bar); c.drawRect(bar, shaded); shaded.shader = null
        val cy = bar.centerY()
        pixelIcon(c, PixelIcons.spider, bar.left + sz(7f, 4f), Math.round(cy - 7).toFloat(), 2, WHITE, WHITE)
        icons.forEachIndexed { i, g -> pixelIcon(c, g, bar.left + sz(31f, 24f) + i * sz(18f, 16f), Math.round(cy - 7).toFloat(), 2, WHITE, pal.title1) }
        val b = RectF(bar.right - 18, cy - 7, bar.right - 3, cy + 7)
        raised(c, b)
        val xp = font(fonts.pixelifyBold, 10f, BLACK).apply { textAlign = Paint.Align.CENTER }
        txt(c, "x", b.centerX(), capBaseline(xp, b.centerY()), xp)
        val t = font(fonts.silkscreen, sz(11f, 9f), WHITE).apply { textAlign = Paint.Align.RIGHT }
        txt(c, dateTime, b.left - sz(8f, 5f), capBaseline(t, cy), t)
    }

    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        crisp.color = GREY; c.drawRect(r, crisp)
        crisp.color = WHITE; c.drawRect(r.left, r.top, r.right, r.top + 2, crisp)
        val gap = 5f
        val w = (r.width() - 6 - gap * 2) / 3
        val top = r.top + sz(5f, 4f); val bottom = r.bottom - sz(4f, 3f)
        val p = font(fonts.pixelifyBold, sz(13f, 11f), BLACK).apply { textAlign = Paint.Align.CENTER }
        listOf(left, center, right).forEachIndexed { i, label ->
            if (label.isEmpty()) return@forEachIndexed
            val b = RectF(r.left + 3 + i * (w + gap), top, r.left + 3 + i * (w + gap) + w, bottom)
            if (i == 1) {
                // Focused button: black frame and a dotted focus line.
                crisp.color = BLACK; c.drawRect(b, crisp)
                crisp.color = GREY; c.drawRect(b.left + 3, b.top + 3, b.right - 3, b.bottom - 3, crisp)
                stroke.color = BLACK; stroke.strokeWidth = 1f; stroke.pathEffect = DashPathEffect(floatArrayOf(1f, 1f), 0f)
                c.drawRect(b.left + 5.5f, b.top + 5.5f, b.right - 5.5f, b.bottom - 5.5f, stroke)
                stroke.pathEffect = null
            } else raised(c, b)
            var tx = b.centerX()
            if (i == 0) {
                val hw = sz(13f, 10f)
                val total = hw + 4 + p.measureText(label)
                val hx = b.centerX() - total / 2
                heart(c, hx, b.centerY() - hw / 2, hw)
                tx = hx + hw + 4 + p.measureText(label) / 2
            }
            txt(c, label, tx, capBaseline(p, b.centerY()), p)
        }
    }

    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float) = maxWidth

    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {
        raised(c, r)
        if (compact) {
            // 84px window: 14px title bar, slim marquee, smaller glitter time, weekday at the bottom.
            titleBar(c, RectF(r.left + 3, r.top + 3, r.right - 3, r.top + 17), "Welcome")
            val pane = sunken(c, RectF(r.left + 3, r.top + 19, r.right - 3, r.bottom - 3))
            starfield(c, pane)
            marquee(c, RectF(pane.left + 3, pane.top + 3, pane.right - 3, pane.top + 15), "★ ☆ WeLcOmE bAcK ☆", 9f)
            glitter(c, time, pane.centerX(), capBase(30f, true, pane.top + 32), 30f, Paint.Align.CENTER)
            val dp = font(fonts.snigletBold, 10f, pal.date).apply { textAlign = Paint.Align.CENTER }
            txt(c, "~*~ $weekday ~*~", pane.centerX(), capBaseline(dp, pane.bottom - 8), dp)
            sparkle(c, pane.left + 16, pane.top + 28, 10f, WHITE)
            sparkle(c, pane.right - 16, pane.top + 40, 8f, pal.star)
            return
        }
        titleBar(c, RectF(r.left + 4, r.top + 4, r.right - 4, r.top + 20), "Welcome")
        val pane = sunken(c, RectF(r.left + 4, r.top + 23, r.right - 4, r.bottom - 4))
        starfield(c, pane)
        marquee(c, RectF(pane.left + 4, pane.top + 4, pane.right - 4, pane.top + 21), "★ ☆ WeLcOmE bAcK ☆")
        glitter(c, time, pane.centerX(), capBase(46f, true, pane.top + 50), 46f, Paint.Align.CENTER)
        val dp = font(fonts.snigletBold, 12f, pal.date).apply { textAlign = Paint.Align.CENTER }
        txt(c, "~*~ $weekday ~*~", pane.centerX(), capBaseline(dp, pane.bottom - 11), dp)
        sparkle(c, pane.left + 26, pane.top + 40, 14f, WHITE)
        sparkle(c, pane.right - 24, pane.top + 72, 10f, pal.star)
    }

    override fun drawSideBars(c: Canvas, x: Float, top: Float, filled: Int, rightSide: Boolean, glyph: PixelIcon) {
        for (i in 0 until 5) {
            val w = if (rightSide) 6f + 2 * i else 14f - 2 * i
            val rank = if (rightSide) 4 - i else i
            val y = top + i * 9
            val l = if (rightSide) x - w else x
            crisp.color = pal.deskShadow; c.drawRect(l + 1, y + 1, l + w + 1, y + 7, crisp)
            crisp.color = if (rank < filled) WHITE else pal.stripes[1]
            c.drawRect(l, y, l + w, y + 6, crisp)
        }
        val gx = if (rightSide) x - 14 else x
        pixelIcon(c, glyph, gx + 1, top + 46, 2, pal.deskShadow, pal.deskShadow)
        pixelIcon(c, glyph, gx, top + 45, 2, WHITE, pal.desktop)
    }

    override fun drawHint(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = font(fonts.pixelifyBold, sz(12f, 10f), BLACK).apply { textAlign = Paint.Align.CENTER }
        val w = p.measureText(text) + sz(22f, 16f)
        val hh = sz(12f, 9f)
        val r = RectF(cx - w / 2, cy - hh, cx + w / 2, cy + hh)
        fill.color = Color.argb(64, 0, 0, 0); c.drawRoundRect(r.left + 2, r.top + 2, r.right + 2, r.bottom + 2, 6f, 6f, fill)
        fill.color = TOOLTIP; c.drawRoundRect(r, 6f, 6f, fill)
        stroke.color = BLACK; stroke.strokeWidth = 1f; c.drawRoundRect(r.left + 0.5f, r.top + 0.5f, r.right - 0.5f, r.bottom - 0.5f, 6f, 6f, stroke)
        txt(c, text, cx, capBaseline(p, cy), p)
    }

    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) {
        val r = diameter / 2
        val o = orbFor(app)
        if (selected) {
            fill.color = pal.ringGlow; fill.setShadowLayer(12f, 0f, 0f, pal.ringGlow)
            c.drawCircle(cx, cy, r + 5, fill); fill.clearShadowLayer()
            fill.color = pal.ring; c.drawCircle(cx, cy, r + 5, fill)
            fill.color = WHITE; c.drawCircle(cx, cy, r + 3, fill)
        } else {
            fill.color = Color.argb(153, 255, 255, 255); c.drawCircle(cx, cy, r + 2, fill)
        }
        shaded.shader = RadialGradient(cx, cy + 1.3f * r, 2.51f * r, o, floatArrayOf(0f, 0.58f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, shaded); shaded.shader = null

        val scale = if (diameter >= 60) 3 else 2
        val size = 12f * scale
        appIcon(c, app, Math.round(cx - size / 2).toFloat(), Math.round(cy - size / 2).toFloat(), scale, WHITE, ICON_LIGHT)

        val top = cy - r + 3
        val hr = RectF(cx - r * 0.64f, top, cx + r * 0.64f, top + r * 0.84f)
        shaded.shader = LinearGradient(0f, hr.top, 0f, hr.bottom, Color.argb(230, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawOval(hr, shaded); shaded.shader = null
    }

    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        val p = font(fonts.pixelifyBold, sz(11f, 9f), WHITE).apply { textAlign = Paint.Align.CENTER }
        var s = text
        val max = labelMax(78f, 58f)
        while (s.length > 3 && p.measureText(s) > max) s = s.dropLast(1)
        if (s != text) s = s.dropLast(1) + "."
        deskText(c, s, cx, capBaseline(p, top + sz(6f, 5f)), p)
    }

    override fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String) {
        raised(c, r)
        val pane = sunken(c, RectF(r.left + 4, r.top + 4, r.right - 4, r.bottom - 4))
        starfield(c, pane)
        glitter(c, time, pane.left + sz(12f, 6f), capBase(sz(30f, 22f), true, pane.centerY()), sz(30f, 22f), Paint.Align.LEFT)
        val dp = font(fonts.snigletBold, sz(13f, 10f), pal.date).apply { textAlign = Paint.Align.RIGHT }
        txt(c, "~*~ $weekday", pane.right - sz(10f, 5f), capBaseline(dp, pane.centerY()), dp)
    }

    override fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int) {
        raised(c, r)
        val inner = sunken(c, RectF(r.left + 3, r.top + 3, r.right - 3, r.bottom - 3))
        crisp.color = WHITE; c.drawRect(inner, crisp)
        if (total > visible) {
            val track = RectF(r.right - 17, inner.top, inner.right, inner.bottom)
            crisp.color = Color.parseColor("#DFDFDF"); c.drawRect(track, crisp)
            val h = (track.height() * visible / total).coerceAtLeast(14f)
            val y = track.top + (track.height() - h) * first / (total - visible).coerceAtLeast(1)
            raised(c, RectF(track.left, y, track.right, y + h))
        }
    }

    override fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean) {
        val fg = if (selected) WHITE else BLACK
        if (selected) { shaded.shader = titleGradient(r); c.drawRect(r, shaded); shaded.shader = null }
        val cy = r.centerY()
        if (app != null) drawAppCircle(c, r.left + sz(20f, 16f), cy - 1, sz(30f, 28f), app, false)
        val x = r.left + sz(42f, 34f)
        val tp = font(fonts.pixelifyMedium, sz(11f, 9f), fg).apply { textAlign = Paint.Align.RIGHT }
        val tw = if (time.isEmpty()) 0f else tp.measureText(time) + 6
        txt(c, time, r.right - 8, capBaseline(tp, cy - sz(8f, 7f)), tp)
        val hp = font(fonts.pixelifyBold, sz(13f, 11f), fg)
        txt(c, ellipsize(hp, title, r.right - 8 - tw - x), x, capBaseline(hp, cy - sz(8f, 7f)), hp)
        if (text.isNotEmpty()) {
            val bp = font(fonts.pixelifyMedium, sz(12f, 10f), fg)
            txt(c, ellipsize(bp, text, r.right - 8 - x), x, capBaseline(bp, cy + sz(9f, 7f)), bp)
        }
    }

    override fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = font(fonts.pixelifyBold, 15f, BLACK).apply { textAlign = Paint.Align.CENTER }
        val w = maxOf(p.measureText(text) + 40, 120f)
        val r = RectF(cx - w / 2, cy - 30, cx + w / 2, cy + 30)
        raised(c, r)
        titleBar(c, RectF(r.left + 4, r.top + 4, r.right - 4, r.top + 20), "2s launcher")
        txt(c, text, cx, capBaseline(p, cy + 10), p)
    }

    override fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean) {
        val fg = if (selected) WHITE else BLACK
        if (selected) {
            crisp.color = BLACK; c.drawRect(r, crisp)
            shaded.shader = titleGradient(r); c.drawRect(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2, shaded); shaded.shader = null
        } else raised(c, r)
        val cy = r.centerY()
        val lp = font(fonts.pixelifyMedium, 12f, fg)
        txt(c, label, r.left + 10, capBaseline(lp, cy), lp)
        val vp = font(fonts.pixelifyBold, 14f, fg).apply { textAlign = Paint.Align.RIGHT }
        txt(c, ellipsize(vp, value, r.width() * 0.6f), r.right - 10, capBaseline(vp, cy), vp)
    }

    override fun drawPreviewFrame(c: Canvas, r: RectF) {
        raised(c, RectF(r.left - 3, r.top - 3, r.right + 3, r.bottom + 3))
        sunken(c, r)
    }

    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {
        var size = sz(24f, 18f)
        val s = "~*~ $text ~*~"
        val p = font(fonts.snigletBold, size, 0)
        while (p.measureText(s) > maxWidth - 6 && size > 10f) { size -= 1f; p.textSize = size }
        glitter(c, s, left, capBase(size, true, top + sz(17f, 13f)), size, Paint.Align.LEFT)
    }

    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {
        fill.color = pal.artFill; c.drawRect(r, fill)
        stroke.color = pal.artBorder; stroke.strokeWidth = 2f; stroke.pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        c.drawRect(r.left + 1, r.top + 1, r.right - 1, r.bottom - 1, stroke)
        stroke.pathEffect = null
        val hw = r.width() - 26
        heart(c, r.centerX() - hw / 2, r.centerY() - hw * 22 / 24 / 2, hw)
        val scale = sz(5, 4)
        val size = 12f * scale
        val x = Math.round(r.centerX() - size / 2).toFloat()
        val y = Math.round(r.centerY() - size / 2 + sz(6f, 4f)).toFloat()
        appIcon(c, app, x, y, scale, WHITE, pal.heartDark)
        sparkle(c, r.right - 20, r.top + 20, 20f, WHITE)
        sparkle(c, r.left + 18, r.bottom - 22, 13f, pal.star)
    }

    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {
        val size = sz(11f, 9f)
        val p = font(fonts.snigletBold, size, 0)
        val s = "★ ☆ $text ☆ ★"
        val w = maxOf(p.measureText(s) + 16, sz(172f, 128f))
        val hh = sz(10f, 8f)
        // Compact: keep the right edge on screen.
        val rr = if (compact) right else right + 6
        marquee(c, RectF(rr - w, cy - hh, rr, cy + hh), s, size)
    }
}
