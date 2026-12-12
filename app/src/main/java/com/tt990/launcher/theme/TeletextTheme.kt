package com.tt990.launcher.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import com.tt990.launcher.data.AppEntry

/**
 * 2g Sidekick Carousel, Teletext. An 80s TV text service: 8 flat colours on black, VT323, page
 * numbers (P100 idle, P200 menu, P300 settings), a blue HOME banner with mosaic blocks, the idle
 * apps as a page index, a mosaic block ring and red / green / yellow soft-key words.
 */
class TeletextTheme(fonts: Fonts) : PixelKit(fonts) {

    var pal: TeletextPalette = TeletextPalette.ALL[0]

    private val model = Build.MODEL.uppercase().take(6)
    /** The art panel, remembered so the menu hint can sit under it. */
    private val panel = RectF()

    override val pixelKey get() = "ttx:${pal.name}:"

    /** Pixelated icons: background and dark pixels drop out, the rest takes the nearest teletext colour. */
    override fun mapIcon(b: Bitmap) {
        val px = IntArray(144); b.getPixels(px, 0, 12, 0, 0, 12, 12)
        val m = glyphMask(px)
        val choices = intArrayOf(pal.red, pal.green, pal.yellow, pal.magenta, pal.cyan, pal.white)
        for (i in px.indices) {
            val p = px[i]
            px[i] = if (!m[i]) Color.TRANSPARENT else choices.minBy { dist(it, p) }
        }
        b.setPixels(px, 0, 12, 0, 0, 12, 12)
    }

    private fun dist(a: Int, b: Int): Int {
        val dr = Color.red(a) - Color.red(b); val dg = Color.green(a) - Color.green(b); val db = Color.blue(a) - Color.blue(b)
        return dr * dr + dg * dg + db * db
    }

    // ---- helpers ---------------------------------------------------------------------------

    private fun vt(size: Float, color: Int) = font(fonts.vt323, size, color)

    /** Text twice as tall (teletext double height), baseline at [y]. */
    private fun tall(c: Canvas, s: String, x: Float, y: Float, p: Paint) {
        c.save(); c.scale(1f, 2f, x, y); c.drawText(s, x, y, p); c.restore()
    }

    /** Ring blocks take one of the six colours, by app, so neighbours usually differ. */
    private fun blockFor(app: AppEntry): Int {
        val cols = intArrayOf(pal.cyan, pal.yellow, pal.green, pal.magenta, pal.cyan, pal.yellow)
        return cols[Math.floorMod(app.label.hashCode(), cols.size)]
    }

    private fun clip(p: Paint, s: String, max: Float): String {
        var t = s
        while (t.length > 2 && p.measureText(t) > max) t = t.dropLast(1)
        return if (t != s) t.dropLast(1) + "." else s
    }

    /** "Label ....... 101" with the dots filling the gap. */
    private fun leader(c: Canvas, label: String, page: String, x: Float, right: Float, y: Float, p: Paint) {
        val lw = p.measureText(label); val pw = p.measureText(page)
        c.drawText(label, x, y, p)
        c.drawText(page, right - pw, y, p)
        val dot = p.measureText(".")
        val from = x + lw + dot; val to = right - pw - dot
        if (to > from) c.drawText(".".repeat(((to - from) / dot).toInt()), from, y, p)
    }

    // ---- CarouselTheme ---------------------------------------------------------------------

    override fun drawBackground(c: Canvas, r: RectF) { crisp.color = pal.black; c.drawRect(r, crisp) }

    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        val p = vt(sz(24f, 16f), pal.white).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(dateTime, r.right - 8, capBaseline(p, r.centerY()), p)
    }

    /** Header row: page, service name (or "APPS INDEX"), date or ring position, time. */
    override fun drawHud(c: Canvas, r: RectF, hud: Hud): Boolean {
        val p = vt(sz(24f, 16f), pal.white)
        val base = capBaseline(p, r.centerY())
        val pad = sz(8f, 5f)
        if (hud.page != 200 || blinkOn) c.drawText("P${hud.page}", r.left + pad, base, p)
        p.color = pal.cyan
        val name = when (hud.page) { 200 -> "APPS INDEX"; 300 -> "SETTINGS"; else -> if (compact) model else "$model TEXT" }
        val nx = r.left + pad + p.measureText("P100") + sz(18f, 8f)
        c.drawText(name, nx, base, p)
        p.color = pal.yellow; p.textAlign = Paint.Align.RIGHT
        c.drawText(hud.time, r.right - pad, base, p)
        val timeW = p.measureText(hud.time)
        p.color = pal.white
        val mid = if (hud.page == 200) hud.pos else hud.date
        if (mid.isNotEmpty()) {
            val right = r.right - pad - timeW - sz(14f, 8f)
            if (right - p.measureText(mid) > nx + p.measureText(name) + 6) c.drawText(mid, right, base, p)
        }
        return true
    }

    /** Fastext keys: red, green, yellow words, no bar. */
    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        val p = vt(sz(24f, 16f), pal.red)
        val base = capBaseline(p, r.centerY())
        val pad = sz(10f, 6f)
        c.drawText(left, r.left + pad, base, p)
        p.color = pal.green; p.textAlign = Paint.Align.CENTER
        c.drawText(center, r.centerX(), base, p)
        p.color = pal.yellow; p.textAlign = Paint.Align.RIGHT
        c.drawText(right, r.right - pad, base, p)
    }

    override val idleTopInset get() = sz(52f, 34f)

    /** Idle: the blue HOME banner with mosaic blocks under the header. */
    override fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean {
        val h = idleTopInset
        crisp.color = pal.blue; c.drawRect(r.left, r.top, r.right, r.top + h, crisp)
        // Two clouds drift through the banner, behind the text (14 s and 18 s, 28 steps).
        val k = sz(6f, 4f)
        val f = r.width() / 340f
        c.save(); c.clipRect(r.left, r.top, r.right, r.top + h)
        sprite(c, CLOUD, (360f - 420f * stepped(phase(14000), 28)) * f, r.top + sz(4f, 2f), k, pal.white)
        sprite(c, CLOUD, (360f - 420f * stepped(phase(18000, 9000), 28)) * f, r.top + sz(30f, 20f), k, pal.white)
        c.restore()
        val p = vt(sz(32f, 20f), pal.yellow)
        tall(c, "HOME", r.left + sz(10f, 6f), Math.round(r.top + h - sz(13f, 9f)).toFloat(), p)
        // Mosaic: two rows of 2x... blocks, top row red _ yellow _ green cyan, bottom row _ magenta _ yellow red _.
        val b = sz(12f, 8f)
        val x0 = r.right - sz(10f, 6f) - 6 * b
        val y0 = Math.round(r.top + (h - 2 * b) / 2).toFloat()
        val top = intArrayOf(pal.red, 0, pal.yellow, 0, pal.green, pal.cyan)
        val bottom = intArrayOf(0, pal.magenta, 0, pal.yellow, pal.red, 0)
        for (i in 0 until 6) {
            if (top[i] != 0) { crisp.color = top[i]; c.drawRect(x0 + i * b, y0, x0 + (i + 1) * b, y0 + b, crisp) }
            if (bottom[i] != 0) { crisp.color = bottom[i]; c.drawRect(x0 + i * b, y0 + b, x0 + (i + 1) * b, y0 + 2 * b, crisp) }
        }
        return true
    }

    private val CLOUD = PixelIcon.parse("M2 0h3v1h2v1h1v1h-8v-1h2z")

    /** The idle hint and the menu's page number blink: 0.5 s on, 0.5 s off. */
    override val blinkMs get() = 500L

    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float) = maxWidth

    /** Double-height white clock. */
    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {
        var size = sz(72f, 48f)
        val p = vt(size, pal.white).apply { textAlign = Paint.Align.CENTER }
        while (p.measureText(time) > r.width() - 8 && size > 24) { size -= 4; p.textSize = size }
        tall(c, time, r.centerX(), Math.round(r.top + sz(100f, 66f)).toFloat(), p)
    }

    override fun drawSideBars(c: Canvas, x: Float, top: Float, filled: Int, rightSide: Boolean, glyph: PixelIcon) {
        val col = if (rightSide) pal.magenta else pal.green
        val y0 = top
        for (i in 0 until 5) {
            val w = if (rightSide) 6f + 2 * i else 14f - 2 * i
            val rank = if (rightSide) 4 - i else i
            crisp.color = if (rank < filled) col else Color.argb(70, Color.red(col), Color.green(col), Color.blue(col))
            val y = y0 + i * 9
            if (rightSide) c.drawRect(x - w, y, x, y + 6, crisp) else c.drawRect(x, y, x + w, y + 6, crisp)
        }
        pixelIcon(c, glyph, if (rightSide) x - 14 else x, y0 + 45, 2, col, pal.black)
    }

    override fun drawHint(c: Canvas, cx: Float, cy: Float, text: String) {
        if (onIdle && !blinkOn) return
        val p = vt(sz(24f, 16f), pal.cyan).apply { textAlign = Paint.Align.CENTER }
        c.drawText(clip(p, text, cx * 2 - 16), cx, capBaseline(p, cy), p)
    }

    // ---- idle page index ----

    private fun rowH() = sz(25f, 17f)

    override fun dockListHeight(n: Int) = n * rowH() + sz(12f, 6f)

    override fun drawDockList(c: Canvas, r: RectF, apps: List<AppEntry>) {
        val cols = intArrayOf(pal.yellow, pal.cyan, pal.green, pal.magenta)
        val p = vt(sz(24f, 16f), pal.white)
        val x = r.left + sz(10f, 6f)
        val right = r.left + sz(200f, 150f)
        apps.forEachIndexed { i, app ->
            p.color = cols[i % cols.size]
            val cy = r.top + i * rowH() + rowH() / 2
            leader(c, clip(p, app.shortLabel, sz(110f, 84f)), "${101 + i}", x, right, capBaseline(p, cy), p)
        }
    }

    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) {
        val scale = if (diameter >= 60) 3 else 2
        val size = 12f * scale
        val h = Math.round(diameter / 2).toFloat()
        val l = Math.round(cx).toFloat() - h; val t = Math.round(cy).toFloat() - h
        if (selected) {
            crisp.color = pal.red; c.drawRect(l, t, l + 2 * h, t + 2 * h, crisp)
            val bw = sz(4f, 3f)
            crisp.color = pal.white; c.drawRect(l + bw, t + bw, l + 2 * h - bw, t + 2 * h - bw, crisp)
        } else {
            crisp.color = blockFor(app); c.drawRect(l, t, l + 2 * h, t + 2 * h, crisp)
        }
        bmpPaint.colorFilter = android.graphics.PorterDuffColorFilter(pal.black, android.graphics.PorterDuff.Mode.SRC_IN)
        appIcon(c, app, Math.round(cx - size / 2).toFloat(), Math.round(cy - size / 2).toFloat(), scale, pal.black,
            if (selected) pal.white else blockFor(app))
        bmpPaint.colorFilter = null
    }

    /** Only the tall keypad labels its keys; the TTfones show the apps as a page index instead. */
    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        if (!tall) return
        val p = vt(18f, pal.white).apply { textAlign = Paint.Align.CENTER }
        c.drawText(clip(p, text, 100f), cx, capBaseline(p, top + 7f), p)
    }

    override fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String) {
        val p = vt(sz(48f, 32f), pal.white)
        val cy = r.centerY()
        c.drawText(time, r.left, capBaseline(p, cy), p)
        val wp = vt(sz(24f, 16f), pal.cyan).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(weekday.take(if (compact) 3 else 9), r.right, capBaseline(wp, cy), wp)
    }

    override fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int) {
        if (total > visible) {
            val x = r.right - 6
            val top = r.top + 6; val bottom = r.bottom - 6
            val h = (bottom - top) * visible / total
            val y = top + (bottom - top - h) * first / (total - visible).coerceAtLeast(1)
            crisp.color = pal.blue; c.drawRect(x, top, x + 4, bottom, crisp)
            crisp.color = pal.cyan; c.drawRect(x, Math.round(y).toFloat(), x + 4, Math.round(y + h).toFloat(), crisp)
        }
    }

    override fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean) {
        if (selected) { crisp.color = pal.blue; c.drawRect(r.left - 4, r.top, r.right, r.bottom, crisp) }
        val cy = r.centerY()
        val p = vt(sz(24f, 16f), pal.yellow).apply { textAlign = Paint.Align.RIGHT }
        val tw = if (time.isEmpty()) 0f else p.measureText(time) + 8
        val top = capBaseline(p, cy - sz(9f, 7f)); val bottom = capBaseline(p, cy + sz(9f, 7f))
        c.drawText(time, r.right - 4, top, p)
        p.textAlign = Paint.Align.LEFT; p.color = if (selected) pal.yellow else pal.white
        c.drawText(ellipsize(p, title, r.right - 4 - tw - r.left), r.left, top, p)
        if (text.isNotEmpty()) {
            p.color = pal.cyan
            c.drawText(ellipsize(p, text, r.right - 4 - r.left), r.left, bottom, p)
        }
    }

    override fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = vt(sz(32f, 24f), pal.yellow).apply { textAlign = Paint.Align.CENTER }
        val w = Math.round(p.measureText(text) + 32).toFloat()
        val h = sz(44f, 32f)
        crisp.color = pal.red
        c.drawRect(Math.round(cx - w / 2).toFloat(), cy - h / 2, Math.round(cx - w / 2).toFloat() + w, cy + h / 2, crisp)
        c.drawText(text, cx, capBaseline(p, cy), p)
    }

    override fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean) {
        if (selected) { crisp.color = pal.blue; c.drawRect(r, crisp) }
        val cy = r.centerY()
        val p = vt(sz(24f, 16f), if (selected) pal.yellow else pal.white)
        c.drawText(label, r.left + 8, capBaseline(p, cy), p)
        p.color = if (selected) pal.white else pal.cyan; p.textAlign = Paint.Align.RIGHT
        c.drawText(value, r.right - 8, capBaseline(p, cy), p)
    }

    override fun drawPreviewFrame(c: Canvas, r: RectF) {
        crisp.color = pal.white
        c.drawRect(r.left, r.top, r.right, r.top + 2, crisp); c.drawRect(r.left, r.bottom - 2, r.right, r.bottom, crisp)
        c.drawRect(r.left, r.top, r.left + 2, r.bottom, crisp); c.drawRect(r.right - 2, r.top, r.right, r.bottom, crisp)
    }

    /** App name, double height, yellow on a red block. */
    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {
        val h = sz(48f, 32f)
        crisp.color = pal.red; c.drawRect(left, top, left + maxWidth, top + h, crisp)
        val p = vt(sz(32f, 20f), pal.yellow)
        tall(c, clip(p, text.uppercase(), maxWidth - 16), left + sz(10f, 6f), Math.round(top + h - sz(11f, 8f)).toFloat(), p)
    }

    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {
        panel.set(r)
        val p = RectF(r.left, r.top - sz(16f, 12f), r.right, r.bottom - sz(36f, 30f))
        crisp.color = pal.blue; c.drawRect(p, crisp)
        val scale = sz(10, 7)
        val size = 12f * scale
        appIcon(c, app, Math.round(p.centerX() - size / 2).toFloat(), Math.round(p.centerY() - size / 2).toFloat(), scale, pal.white, pal.cyan)
    }

    /** Under the panel, left-aligned, up to two lines, ending in dots. */
    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {
        val p = vt(sz(24f, 16f), pal.cyan)
        val max = right - panel.left
        // The dots stay with the last word.
        val words = text.trimEnd('!', '.').split(' ').toMutableList().also { it[it.lastIndex] += " .." }
        val lines = ArrayList<String>()
        var line = ""
        for (w in words) {
            val t = if (line.isEmpty()) w else "$line $w"
            if (p.measureText(t) <= max || line.isEmpty()) line = t else { lines += line; line = w }
        }
        lines += line
        val step = sz(24f, 16f)
        var y = panel.bottom - sz(24f, 20f)
        for (l in lines.take(2)) { c.drawText(clip(p, l, max), panel.left, capBaseline(p, y), p); y += step }
    }
}
