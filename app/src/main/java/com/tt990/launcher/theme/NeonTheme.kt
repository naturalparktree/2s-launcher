package com.tt990.launcher.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import com.tt990.launcher.data.AppEntry

/**
 * 2h Sidekick Carousel, Neon Arcade. An 80s arcade cabinet: dark sky, CRT scanlines, neon glow,
 * Press Start 2P (crisp at multiples of 8 px). The status strip is a score HUD (1UP = date,
 * HI-SCORE = unread texts, LIVES = battery hearts); the signal bars sit under the clock.
 * The menu is a character-select ring with a glowing pick.
 */
class NeonTheme(fonts: Fonts) : PixelKit(fonts) {

    var pal: NeonPalette = NeonPalette.ALL[0]
        set(v) { field = v; rebuild() }

    private val scanPaint = Paint()
    private val bgPaint = Paint()
    private var bgFor = Triple(0f, 0, 0)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    /** Signal bars, remembered from [drawSideBars] (drawn before the clock) to draw under the clock. */
    private var signal = 0

    init { rebuild() }

    private fun rebuild() {
        // CRT scanlines: a dark line every 3 px.
        val s = Bitmap.createBitmap(1, 3, Bitmap.Config.ARGB_8888)
        s.setPixel(0, 2, Color.argb(90, 0, 0, 0))
        scanPaint.shader = BitmapShader(s, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        bgFor = Triple(0f, 0, 0)
    }

    override val pixelKey get() = "neon:${pal.name}:"

    /**
     * Pixelated app icons become neon glyphs: the icon's background (its most common colour, if it
     * covers a quarter of the icon) and dark pixels drop out, the rest takes the nearest neon colour.
     */
    override fun mapIcon(b: Bitmap) {
        val px = IntArray(144); b.getPixels(px, 0, 12, 0, 0, 12, 12)
        val m = glyphMask(px)
        // Dark glyph pixels would vanish on the dark sky, so they take the cool tube.
        for (i in px.indices) px[i] = if (!m[i]) Color.TRANSPARENT else mapPixel(px[i]).takeIf { it != Color.TRANSPARENT } ?: pal.cool
        b.setPixels(px, 0, 12, 0, 0, 12, 12)
    }

    private fun near(a: Int, b: Int): Boolean {
        val dr = Color.red(a) - Color.red(b); val dg = Color.green(a) - Color.green(b); val db = Color.blue(a) - Color.blue(b)
        return dr * dr + dg * dg + db * db < 40 * 40
    }

    override fun mapPixel(argb: Int): Int {
        if (Color.alpha(argb) < 128) return Color.TRANSPARENT
        val r = Color.red(argb); val g = Color.green(argb); val b = Color.blue(argb)
        if (0.299 * r + 0.587 * g + 0.114 * b < 50) return Color.TRANSPARENT
        val choices = intArrayOf(pal.hot, pal.cool, pal.warm, pal.text)
        return choices.minBy {
            val dr = Color.red(it) - r; val dg = Color.green(it) - g; val db = Color.blue(it) - b
            dr * dr + dg * dg + db * db
        }
    }

    // ---- helpers ---------------------------------------------------------------------------

    /** Press Start 2P at [size] (use multiples of 8). */
    private fun ps(size: Float, color: Int) = font(fonts.pressStart, size, color)

    private fun dim(color: Int, alpha: Int) = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    /** Text with a neon glow of [radius] in [glow]. */
    private fun neon(c: Canvas, s: String, x: Float, y: Float, p: Paint, glow: Int, radius: Float) {
        p.setShadowLayer(radius, 0f, 0f, glow)
        c.drawText(s, x, y, p)
        p.clearShadowLayer()
    }

    /** A glowing neon tube around [r]. */
    private fun tube(c: Canvas, r: RectF, color: Int, width: Float, radius: Float, glow: Float) {
        stroke.color = color; stroke.strokeWidth = width
        stroke.setShadowLayer(glow, 0f, 0f, color)
        c.drawRoundRect(r, radius, radius, stroke)
        stroke.clearShadowLayer()
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, rad: Float, color: Int, width: Float, glow: Float) {
        stroke.color = color; stroke.strokeWidth = width
        stroke.setShadowLayer(glow, 0f, 0f, color)
        c.drawCircle(cx, cy, rad, stroke)
        stroke.clearShadowLayer()
    }

    /** An app icon in the dark background colour, for glyphs on a lit (hot) fill. */
    private fun darkIcon(c: Canvas, app: AppEntry, x: Float, y: Float, scale: Int) {
        bmpPaint.colorFilter = PorterDuffColorFilter(pal.top, PorterDuff.Mode.SRC_IN)
        appIcon(c, app, x, y, scale, pal.top, pal.hot)
        bmpPaint.colorFilter = null
    }

    private fun clip(p: Paint, s: String, max: Float): String {
        var t = s
        while (t.length > 3 && p.measureText(t) > max) t = t.dropLast(1)
        return if (t != s) t.dropLast(1) + "." else s
    }

    /** Rings take turns between the cool and warm tube, by app, so neighbours usually differ. */
    private fun tubeFor(app: AppEntry) = if (Math.floorMod(app.label.hashCode(), 2) == 0) pal.cool else pal.warm

    private val HEART = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")

    private fun heart(c: Canvas, x: Float, y: Float, k: Float, color: Int) {
        crisp.color = color
        for (row in HEART.indices) for (col in 0 until 7) if (HEART[row][col] == '#')
            c.drawRect(x + col * k, y + row * k, x + (col + 1) * k, y + (row + 1) * k, crisp)
    }

    // ---- CarouselTheme ---------------------------------------------------------------------

    override fun drawBackground(c: Canvas, r: RectF) {
        if (bgFor != Triple(r.height(), pal.top, pal.bottom)) {
            bgPaint.shader = LinearGradient(0f, r.top, 0f, r.bottom, pal.top, pal.bottom, Shader.TileMode.CLAMP)
            bgFor = Triple(r.height(), pal.top, pal.bottom)
        }
        c.drawRect(r, bgPaint)
    }

    override fun drawOverlay(c: Canvas, r: RectF) { c.drawRect(r, scanPaint) }

    /** Attract text blinks: 0.6 s on, 0.6 s off. */
    override val blinkMs get() = 600L

    // Idle scenery (2h): four invaders march along the top, a ship glides above the dock and fires.
    private val INVADER = PixelIcon.parse("M2 0h5v1h-5z M1 1h7v1h-7z M0 2h9v3h-9z")
    private val INVADER_EYES = PixelIcon.parse("M3 2h1v1h-1z M5 2h1v1h-1z")
    private val INV_LEGS_A = PixelIcon.parse("M1 5h1v2h-1z M7 5h1v2h-1z M3 5h1v1h-1z M5 5h1v1h-1z")
    private val INV_LEGS_B = PixelIcon.parse("M0 5h1v1h-1z M8 5h1v1h-1z M2 6h1v1h-1z M6 6h1v1h-1z")
    private val SHIP = PixelIcon.parse("M5 0h1v1h-1z M4 1h3v2h-3z M1 3h9v1h-9z M0 4h11v2h-11z")
    private val glowPaint = Paint().apply { isAntiAlias = false }

    private fun glowSprite(c: Canvas, path: android.graphics.Path, x: Float, y: Float, k: Float, color: Int) {
        glowPaint.setShadowLayer(4f, 0f, 0f, color)
        sprite(c, path, x, y, k, color, glowPaint)
        glowPaint.clearShadowLayer()
    }

    override fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean {
        if (notifsShown) return false   // the clock band and list fill the middle
        val k = sz(3f, 2f)
        val f = r.width() / 340f
        // Invaders: 4 steps of 15 there and back in 4 s each way; legs every 0.5 s.
        val march = Math.round(pingPong(4000) * 4) / 4f * 60f * f
        val legs = if (phase(1000) < 0.5f) INV_LEGS_A else INV_LEGS_B
        val iy = r.top + sz(8f, 4f)
        for (i in 0 until 4) {
            val x = 40f * f + march + i * 45f * f
            glowSprite(c, INVADER, x, iy, k, pal.hot)
            glowSprite(c, legs, x, iy, k, pal.hot)
            sprite(c, INVADER_EYES, x, iy, k, pal.top)
        }
        // Ship: glides 260 there and back in 6 s each way; a laser shoots up every 1.5 s.
        val sx = 20f * f + 260f * f * ease(pingPong(6000))
        val sy = groundTop + 4 - 6 * k
        val lt = phase(1500)
        if (animate) {
            val u = k / 3
            val lx = sx + 15f * u; val ly = sy - 14f * u - 150f * f * lt
            fill.color = Color.argb((255 * (1 - lt)).toInt(), Color.red(pal.warm), Color.green(pal.warm), Color.blue(pal.warm))
            fill.setShadowLayer(4f, 0f, 0f, pal.warm)
            c.drawRect(lx, ly, lx + 3f * u, ly + 10f * u, fill)
            fill.clearShadowLayer()
        }
        glowSprite(c, SHIP, sx, sy, k, pal.cool)
        return true
    }

    /** Plain strip, only used if the HUD is turned off: date right, glyphs left. */
    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        val cy = r.centerY()
        icons.forEachIndexed { i, g -> pixelIcon(c, g, r.left + 8 + i * 18f, Math.round(cy - 7).toFloat(), 2, pal.cool, Color.TRANSPARENT) }
        val t = ps(8f, pal.text).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(dateTime.uppercase(), r.right - 8, capBaseline(t, cy), t)
    }

    /** Score HUD: 1UP / date, HI-SCORE / unread texts, LIVES / battery hearts. */
    override fun drawHud(c: Canvas, r: RectF, hud: Hud): Boolean {
        val pad = sz(10f, 6f)
        val labelCy = r.top + sz(10f, 7f)
        val valueCy = r.top + sz(25f, 18f)
        val lp = ps(8f, pal.hot)
        val vp = ps(8f, pal.text)
        val lb = capBaseline(lp, labelCy); val vb = capBaseline(vp, valueCy)
        // 1UP
        neon(c, "1UP", r.left + pad, lb, lp, pal.hot, 3f)
        c.drawText(hud.date.uppercase(), r.left + pad, vb, vp)
        // HI-SCORE
        lp.color = pal.cool; lp.textAlign = Paint.Align.CENTER
        neon(c, if (compact) "SCORE" else "HI-SCORE", r.centerX(), lb, lp, pal.cool, 3f)
        vp.textAlign = Paint.Align.CENTER
        c.drawText(if (hud.unread == 1) "1 TEXT" else "${hud.unread} TEXTS", r.centerX(), vb, vp)
        // LIVES: 3 hearts for the battery, a bolt when charging.
        lp.color = pal.warm; lp.textAlign = Paint.Align.RIGHT
        neon(c, "LIVES", r.right - pad, lb, lp, pal.warm, 3f)
        val lives = (hud.batteryBars * 3 + 4) / 5
        val k = 1f
        val hw = 8f * k
        var x = r.right - pad - 3 * hw + k
        val hy = Math.round(valueCy - 3 * k).toFloat()
        for (i in 0 until 3) { heart(c, Math.round(x).toFloat(), hy, k, if (i < lives) pal.hot else dim(pal.hot, 70)); x += hw }
        if (hud.icons.contains(PixelIcons.bolt))
            pixelIcon(c, PixelIcons.bolt, r.right - pad - 3 * hw - 10, Math.round(valueCy - 3.5f).toFloat(), 1, pal.warm, Color.TRANSPARENT)
        // The ringer glyph (silent / vibrate) before the texts would crowd the HUD; it stays in the plain strip.
        return true
    }

    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        crisp.color = Color.argb(140, 0, 0, 0); c.drawRect(r, crisp)
        crisp.color = pal.line; c.drawRect(r.left, r.top, r.right, r.top + 2, crisp)
        val cy = r.centerY() + 1
        val pad = sz(10f, 6f)
        val p = ps(8f, pal.text)
        val base = capBaseline(p, cy)
        c.drawText(left.uppercase(), r.left + pad, base, p)
        p.textAlign = Paint.Align.RIGHT
        c.drawText(right.uppercase(), r.right - pad, base, p)
        if (center.isNotEmpty()) {
            val col = if (center == "Jump") pal.hot else pal.warm
            p.textAlign = Paint.Align.CENTER; p.color = col
            val w = Math.round(p.measureText(center.uppercase()) + sz(18f, 12f)).toFloat()
            val h = sz(20f, 16f)
            val box = RectF(Math.round(r.centerX() - w / 2).toFloat(), Math.round(cy - h / 2).toFloat(), 0f, 0f)
            box.right = box.left + w; box.bottom = box.top + h
            tube(c, box, col, 2f, 1f, 4f)
            neon(c, center.uppercase(), r.centerX(), base, p, col, 3f)
        }
    }

    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float) = maxWidth

    /** Big glowing clock, signal bars under it. */
    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {
        var p = ps(sz(48f, 32f), pal.warm).apply { textAlign = Paint.Align.CENTER }
        if (p.measureText(time) > r.width() + 2 * sz(26f, 20f)) p = ps(sz(40f, 24f), pal.warm).apply { textAlign = Paint.Align.CENTER }
        val cy = r.top + sz(46f, 30f)
        neon(c, time, r.centerX(), capBaseline(p, cy), p, pal.glow, sz(10f, 6f))
        // Signal: 4 rising bars.
        val bars = (signal * 4 + 4) / 5
        val bw = sz(6f, 4f); val gap = sz(3f, 2f); val unit = sz(3f, 2f)
        val total = 4 * bw + 3 * gap
        val bottom = Math.round(r.top + sz(104f, 66f)).toFloat()
        var x = Math.round(r.centerX() - total / 2).toFloat()
        for (i in 0 until 4) {
            val h = unit * (i + 2)
            crisp.color = if (i < bars) pal.cool else dim(pal.cool, 60)
            c.drawRect(x, bottom - h, x + bw, bottom, crisp)
            x += bw + gap
        }
    }

    /** No side bars: the battery is the HUD's hearts, the signal sits under the clock. */
    override fun drawSideBars(c: Canvas, x: Float, top: Float, filled: Int, rightSide: Boolean, glyph: PixelIcon) {
        if (!rightSide) signal = filled
    }

    /** Attract text (blinks on idle). */
    override fun drawHint(c: Canvas, cx: Float, cy: Float, text: String) {
        if (onIdle && !blinkOn) return
        val p = ps(8f, pal.hot).apply { textAlign = Paint.Align.CENTER }
        neon(c, clip(p, text.uppercase(), cx * 2 - 16), cx, capBaseline(p, cy), p, pal.hot, 4f)
    }

    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) {
        val scale = if (diameter >= 60) 3 else 2
        val size = 12f * scale
        val x = Math.round(cx - size / 2).toFloat()
        val y = Math.round(cy - size / 2).toFloat()
        val rad = diameter / 2
        if (selected) {
            fill.color = pal.hot
            fill.setShadowLayer(sz(10f, 6f), 0f, 0f, pal.hot)
            c.drawCircle(cx, cy, rad, fill)
            fill.clearShadowLayer()
            darkIcon(c, app, x, y, scale)
        } else {
            val col = tubeFor(app)
            fill.color = pal.top; c.drawCircle(cx, cy, rad - 1, fill)
            ring(c, cx, cy, rad - 2, col, sz(3f, 2f), 4f)
            appIcon(c, app, x, y, scale, col, pal.top)
        }
    }

    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        val p = ps(8f, pal.cool).apply { textAlign = Paint.Align.CENTER }
        c.drawText(clip(p, text.uppercase(), labelMax(74f, 58f)), cx, capBaseline(p, top + sz(8f, 5f)), p)
    }

    override fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String) {
        tube(c, RectF(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2), pal.cool, 2f, 6f, 5f)
        val cy = r.centerY()
        val p = ps(sz(24f, 16f), pal.warm)
        neon(c, time, r.left + sz(14f, 10f), capBaseline(p, cy), p, pal.glow, 5f)
        val wp = ps(8f, pal.text).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(weekday.uppercase().take(if (compact) 3 else 9), r.right - sz(14f, 10f), capBaseline(wp, cy), wp)
    }

    override fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int) {
        fill.color = dim(pal.top, 200); c.drawRoundRect(r, 8f, 8f, fill)
        tube(c, RectF(r.left + 1, r.top + 1, r.right - 1, r.bottom - 1), pal.hot, 2f, 8f, 5f)
        if (total > visible) {
            val x = r.right - 10
            val top = r.top + 10; val bottom = r.bottom - 10
            crisp.color = pal.line; c.drawRect(x, top, x + 3, bottom, crisp)
            val h = (bottom - top) * visible / total
            val y = top + (bottom - top - h) * first / (total - visible).coerceAtLeast(1)
            crisp.color = pal.cool; c.drawRect(x, Math.round(y).toFloat(), x + 3, Math.round(y + h).toFloat(), crisp)
        }
    }

    override fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean) {
        if (selected) { fill.color = pal.hot; c.drawRoundRect(RectF(r.left, r.top + 1, r.right, r.bottom - 1), 4f, 4f, fill) }
        val cy = r.centerY()
        if (app != null) {
            val ic = r.left + sz(18f, 15f)
            if (!selected) ring(c, ic, cy, sz(14f, 12f), tubeFor(app), 2f, 3f)
            if (selected) darkIcon(c, app, Math.round(ic - 12).toFloat(), Math.round(cy - 12).toFloat(), 2)
            else appIcon(c, app, Math.round(ic - 12).toFloat(), Math.round(cy - 12).toFloat(), 2, tubeFor(app), pal.top)
        }
        val x = r.left + sz(40f, 34f)
        val tp = ps(8f, if (selected) pal.top else pal.warm).apply { textAlign = Paint.Align.RIGHT }
        val tw = if (time.isEmpty()) 0f else tp.measureText(time) + 6
        c.drawText(time, r.right - 6, capBaseline(tp, cy - sz(8f, 7f)), tp)
        val hp = ps(8f, if (selected) pal.top else pal.text)
        c.drawText(ellipsize(hp, title, r.right - 6 - tw - x), x, capBaseline(hp, cy - sz(8f, 7f)), hp)
        if (text.isNotEmpty()) {
            val bp = ps(8f, if (selected) pal.top else pal.cool)
            c.drawText(ellipsize(bp, text, r.right - 6 - x), x, capBaseline(bp, cy + sz(9f, 7f)), bp)
        }
    }

    override fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = ps(sz(16f, 8f), pal.warm).apply { textAlign = Paint.Align.CENTER }
        val w = Math.round(p.measureText(text) + 40).toFloat()
        val h = sz(44f, 32f)
        val r = RectF(Math.round(cx - w / 2).toFloat(), cy - h / 2, 0f, cy + h / 2).also { it.right = it.left + w }
        fill.color = pal.top; c.drawRoundRect(r, 6f, 6f, fill)
        tube(c, r, pal.hot, 2f, 6f, 6f)
        neon(c, text, r.centerX(), capBaseline(p, cy), p, pal.glow, 5f)
    }

    override fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean) {
        if (selected) { fill.color = pal.hot; fill.setShadowLayer(5f, 0f, 0f, pal.hot); c.drawRoundRect(r, 4f, 4f, fill); fill.clearShadowLayer() }
        else { crisp.color = pal.line; c.drawRect(r.left, r.bottom - 2, r.right, r.bottom, crisp) }
        val cy = r.centerY()
        val lp = ps(8f, if (selected) pal.top else pal.text)
        c.drawText(label.uppercase(), r.left + 10, capBaseline(lp, cy), lp)
        val vp = ps(8f, if (selected) pal.top else pal.warm).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(value, r.right - 10, capBaseline(vp, cy), vp)
    }

    override fun drawPreviewFrame(c: Canvas, r: RectF) = tube(c, r, pal.cool, 2f, 2f, 5f)

    /** "SELECT APP" over the panel; the app's name goes under the panel ([drawArtPanel]). */
    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {
        val p = ps(sz(16f, 8f), pal.cool).apply { textAlign = Paint.Align.CENTER }
        neon(c, "SELECT APP", left + maxWidth / 2, capBaseline(p, top + sz(14f, 10f)), p, pal.cool, 5f)
    }

    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {
        val inner = RectF(r.left + 3, r.top + 3, r.right - 3, r.bottom - sz(44f, 30f))
        tube(c, inner, pal.hot, sz(3f, 2f), 6f, sz(8f, 5f))
        val scale = sz(9, 7)
        val size = 12f * scale
        appIcon(c, app, Math.round(inner.centerX() - size / 2).toFloat(), Math.round(inner.centerY() - size / 2).toFloat(), scale, pal.warm, pal.top)
        // "P1: NAME" under the panel.
        val p1 = ps(8f, pal.text)
        val name = app.label.uppercase()
        val np = ps(8f, pal.warm)
        val shown = clip(np, name, r.width() - p1.measureText("P1: "))
        val w = p1.measureText("P1: ") + np.measureText(shown)
        val x = r.centerX() - w / 2
        val base = capBaseline(p1, inner.bottom + sz(24f, 16f))
        c.drawText("P1: ", x, base, p1)
        neon(c, shown, x + p1.measureText("P1: "), base, np, pal.warm, 3f)
    }

    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {
        if (!blinkOn) return
        val p = ps(8f, pal.hot).apply { textAlign = Paint.Align.RIGHT }
        neon(c, text.uppercase(), right, capBaseline(p, cy), p, pal.hot, 4f)
    }
}
