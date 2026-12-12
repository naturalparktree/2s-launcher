package com.tt990.launcher.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import com.tt990.launcher.data.AppEntry
import com.tt990.launcher.ui.IdleState

/**
 * 2i Sidekick Carousel, Pocket Pet. A 90s virtual-pet egg: speckled shell, a monochrome LCD, three
 * round buttons as the soft keys. Its own layout: idle shows the apps on keys 1-8 as dim care icons
 * (4 on top, 4 at the bottom), the clock, signal and battery hearts, and a pet that walks (with a
 * bubble for unread texts); notifications replace the pet. The menu shows the selected app's group of 8
 * with the pick large in the middle; left/right step one app, up/down a row.
 */
class PetTheme(fonts: Fonts) : PixelKit(fonts) {

    var pal: PetPalette = PetPalette.ALL[0]
        set(v) { field = v; rebuild() }

    private val model = Build.MODEL.uppercase().take(8)
    private val speckPaint = Paint()
    private val gridPaint = Paint()
    private val BUTTONS = intArrayOf(Color.parseColor("#FFB8D2"), Color.parseColor("#FFE7A0"), Color.parseColor("#B8F0D2"))

    init { rebuild() }

    private fun rebuild() {
        val t = 28
        val b = Bitmap.createBitmap(t, t, Bitmap.Config.ARGB_8888)
        b.eraseColor(pal.shell)
        Canvas(b).apply {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = pal.speckA; drawCircle(7f, 7f, 2f, p)
            p.color = pal.speckB; drawCircle(21f, 21f, 1.5f, p)
        }
        speckPaint.shader = BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        val g = Bitmap.createBitmap(3, 3, Bitmap.Config.ARGB_8888)
        val gc = Color.argb(16, Color.red(pal.ink), Color.green(pal.ink), Color.blue(pal.ink))
        for (i in 0 until 3) { g.setPixel(i, 2, gc); g.setPixel(2, i, gc) }
        gridPaint.shader = BitmapShader(g, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    override val pixelKey get() = "pet:${pal.name}:"

    /** Pixelated icons become ink silhouettes on the LCD: background and transparent pixels drop out. */
    override fun mapIcon(b: Bitmap) {
        val px = IntArray(144); b.getPixels(px, 0, 12, 0, 0, 12, 12)
        val m = glyphMask(px)
        for (i in px.indices) px[i] = if (m[i]) Color.BLACK else Color.TRANSPARENT
        b.setPixels(px, 0, 12, 0, 0, 12, 12)
    }

    // ---- helpers ---------------------------------------------------------------------------

    private val ink get() = pal.ink
    private fun dimInk(a: Int = 60) = Color.argb(a, Color.red(pal.ink), Color.green(pal.ink), Color.blue(pal.ink))

    private fun silk(size: Float, color: Int, bold: Boolean = false) = font(if (bold) fonts.silkscreenBold else fonts.silkscreen, size, color)

    /** An app icon in one colour: pixel icons as ink with an LCD-coloured inside, pixelated icons tinted. */
    private fun monoIcon(c: Canvas, app: AppEntry, cx: Float, cy: Float, scale: Int, color: Int, inside: Int) {
        val size = 12f * scale
        bmpPaint.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        appIcon(c, app, Math.round(cx - size / 2).toFloat(), Math.round(cy - size / 2).toFloat(), scale, color, inside)
        bmpPaint.colorFilter = null
    }

    private fun clip(p: Paint, s: String, max: Float): String {
        var t = s
        while (t.length > 2 && p.measureText(t) > max) t = t.dropLast(1)
        return if (t != s) t.dropLast(1) + "." else s
    }

    /** The LCD's inner area for the content rect [r] (between strip and soft keys). Draws the bezel and LCD. */
    private fun lcd(c: Canvas, r: RectF): RectF {
        val side = sz(16f, 10f)
        val outer = RectF(side, r.top + 2, r.right - side, r.bottom - sz(8f, 4f))
        fill.color = pal.outline; c.drawRoundRect(outer.left, outer.top + 3, outer.right, outer.bottom + 3, 16f, 16f, fill)
        fill.color = pal.bezel; c.drawRoundRect(outer, 16f, 16f, fill)
        val inset = sz(7f, 5f)
        val inner = RectF(outer.left + inset, outer.top + inset, outer.right - inset, outer.bottom - inset)
        fill.color = pal.lcd; c.drawRoundRect(inner, 8f, 8f, fill)
        c.save(); c.clipRect(inner); c.drawRect(inner, gridPaint); c.restore()
        return inner
    }

    // Pet: 12x12, '#' = ink. Two walking frames (feet).
    private val PET = listOf(
        "......#.....",
        ".....#......",
        "...######...",
        "..########..",
        ".##########.",
        ".##.####.##.",
        ".##.####.##.",
        ".##########.",
        ".####..####.",
        "..########..",
    )
    private val FEET_A = listOf("..##....##..", ".###....###.")
    private val FEET_B = listOf("...##..##...", "..###..###..")

    private fun drawPet(c: Canvas, x: Float, y: Float, k: Float, frameB: Boolean) {
        crisp.color = ink
        val rows = PET + if (frameB) FEET_B else FEET_A
        for (row in rows.indices) for (col in 0 until 12) if (rows[row][col] == '#')
            c.drawRect(x + col * k, y + row * k, x + (col + 1) * k, y + (row + 1) * k, crisp)
    }

    private val HEART = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")

    private fun heart(c: Canvas, x: Float, y: Float, k: Float, color: Int) {
        crisp.color = color
        for (row in HEART.indices) for (col in 0 until 7) if (HEART[row][col] == '#')
            c.drawRect(x + col * k, y + row * k, x + (col + 1) * k, y + (row + 1) * k, crisp)
    }

    /** Positions of the 4 icons of a row inside [i]. */
    private fun slotX(i: RectF, n: Int) = i.left + i.width() * (n + 0.5f) / 4

    // ---- CarouselTheme: shell, strip, keys ----------------------------------------------------

    override fun drawBackground(c: Canvas, r: RectF) {
        crisp.color = Color.parseColor("#17161C"); c.drawRect(r, crisp)
        val rad = sz(64f, 44f)
        fill.color = pal.outline; c.drawRoundRect(r, rad, rad, fill)
        val shell = RectF(r.left + 3, r.top + 3, r.right - 3, r.bottom - 3)
        c.drawRoundRect(shell, rad - 3, rad - 3, speckPaint)
    }

    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        val p = silk(8f, pal.outline, bold = true).apply { textAlign = Paint.Align.CENTER; letterSpacing = 0.2f }
        c.drawText(model, r.centerX(), capBaseline(p, r.centerY() + 2), p)
        p.letterSpacing = 0f
    }

    /** Only the model name, like the label printed on the shell; the time is on the LCD. */
    override fun drawHud(c: Canvas, r: RectF, hud: Hud): Boolean {
        drawStatusStrip(c, r, "", "", emptyList())
        return true
    }

    /** Three round buttons (pink, yellow, mint) with their labels under them. */
    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        val labels = arrayOf(left, center, right)
        val rad = sz(10f, 6f)
        val cy = r.top + sz(12f, 8f)
        val p = silk(8f, pal.outline, bold = true).apply { textAlign = Paint.Align.CENTER; letterSpacing = 0.12f }
        for (i in 0 until 3) {
            val cx = r.centerX() + (i - 1) * sz(90f, 66f)
            fill.color = pal.outline; c.drawCircle(cx, cy + 2, rad + 1.5f, fill)
            fill.color = BUTTONS[i]; c.drawCircle(cx, cy, rad, fill)
            if (labels[i].isNotEmpty()) c.drawText(labels[i].uppercase(), cx, capBaseline(p, r.top + sz(29f, 21.5f)), p)
        }
        p.letterSpacing = 0f
    }

    // ---- idle ---------------------------------------------------------------------------------

    override val customIdle get() = true

    override fun drawIdleScreen(c: Canvas, r: RectF, st: IdleState, timeMs: Long, moving: Boolean): Boolean {
        val i = lcd(c, r)
        val scale = sz(3, 2)
        val topY = i.top + sz(30f, 20f); val botY = i.bottom - sz(30f, 20f)
        for (n in 0 until 8) {
            val app = st.keyApps.getOrNull(n) ?: continue
            monoIcon(c, app, slotX(i, n % 4), if (n < 4) topY else botY, scale, dimInk(), pal.lcd)
        }

        // Clock and date, left.
        val clockCy = i.top + sz(86f, 56f)
        val cp = font(fonts.pixelifyBold, sz(44f, 30f), ink)
        txt(c, st.time, i.left + sz(14f, 9f), capBaseline(cp, clockCy), cp)
        val dp = font(fonts.pixelifyMedium, sz(14f, 11f), ink)
        txt(c, st.shortDate.uppercase(), i.left + sz(16f, 10f), capBaseline(dp, clockCy + sz(32f, 22f)), dp)

        // Signal bars and battery hearts, right.
        val bars = (st.signalBars * 4 + 4) / 5
        val bw = sz(4f, 3f); val unit = sz(3f, 2f)
        var bx = i.right - sz(14f, 9f) - 4 * bw - 3 * 2
        val bBottom = clockCy - sz(8f, 6f)
        for (n in 0 until 4) {
            val h = unit * (n + 1)
            crisp.color = if (n < bars) ink else dimInk()
            c.drawRect(bx, bBottom - h, bx + bw, bBottom, crisp)
            bx += bw + 2
        }
        val lives = (st.batteryBars * 4 + 4) / 5
        val hk = sz(2f, 1f)
        var hx = i.right - sz(14f, 9f) - 4 * 8 * hk + hk
        for (n in 0 until 4) { heart(c, hx, clockCy + sz(2f, 1f), hk, if (n < lives) ink else dimInk()); hx += 8 * hk }

        // Middle: notifications, or the pet.
        val midTop = clockCy + sz(46f, 32f); val midBottom = botY - sz(30f, 18f)
        if (st.notifs.isNotEmpty()) { drawNotifs(c, RectF(i.left + 8, midTop, i.right - 8, midBottom), st); return false }
        val k = sz(5f, 3f)
        val petW = 12 * k; val petH = 12 * k
        val span = (i.width() - petW - 2 * sz(24f, 14f)).coerceAtLeast(0f)
        // Walks there and back, 4 s each way in 10 steps; legs swap every 0.25 s.
        val px = if (animate) i.left + sz(24f, 14f) + span * stepped(pingPong(4000), 10) else i.centerX() - petW / 2
        val frameB = animate && phase(500) >= 0.5f
        val bob = 0f
        val py = Math.round(midTop + (midBottom - midTop - petH) / 2 + sz(10f, 6f) + bob).toFloat()
        val pxr = (Math.round(px / k) * k)
        drawPet(c, pxr, py, k, frameB)
        if (st.unread > 0) {
            // Speech bubble: count and an envelope.
            val bp = font(fonts.pixelifyBold, sz(14f, 11f), ink)
            val label = "${st.unread}"
            val w = bp.measureText(label) + 8 + 14 + 8
            val h = sz(24f, 18f)
            val bxl = (pxr + petW - k).coerceAtMost(i.right - w - 4)
            val btop = py - h - sz(8f, 4f)
            crisp.color = ink; c.drawRect(bxl, btop, bxl + w, btop + h, crisp)
            crisp.color = pal.lcd; c.drawRect(bxl + 2, btop + 2, bxl + w - 2, btop + h - 2, crisp)
            txt(c, label, bxl + 6, capBaseline(bp, btop + h / 2), bp)
            pixelIcon(c, PixelIcons.text, bxl + w - 20, btop + h / 2 - 6, 1, ink, pal.lcd)
        }
        return true
    }

    /** Up to 3 notifications, each title + text, following the selection. */
    private fun drawNotifs(c: Canvas, r: RectF, st: IdleState) {
        val rows = 3
        val rowH = minOf(sz(42f, 30f), r.height() / rows)
        val focus = st.notifFocus
        val first = if (focus < rows) 0 else focus - rows + 1
        val tp = font(fonts.pixelifyBold, sz(14f, 11f), ink)
        val bp = font(fonts.pixelifyMedium, sz(14f, 11f), ink)
        val top0 = r.top + (r.height() - rows * rowH) / 2
        for (n in 0 until minOf(rows, st.notifs.size - first)) {
            val idx = first + n
            val row = st.notifs[idx]
            val top = top0 + n * rowH
            val sel = idx == focus
            if (sel) { fill.color = ink; c.drawRoundRect(r.left - 4, top, r.right + 4, top + rowH - 2, 4f, 4f, fill) }
            val fg = if (sel) pal.lcd else ink
            tp.color = fg; bp.color = fg
            val tw = tp.measureText(row.time)
            val tcy = top + rowH * 0.32f; val bcy = top + rowH * 0.7f
            tp.textAlign = Paint.Align.RIGHT
            txt(c, row.time, r.right, capBaseline(tp, tcy), tp)
            tp.textAlign = Paint.Align.LEFT
            txt(c, ellipsize(tp, row.title, r.width() - tw - 8), r.left, capBaseline(tp, tcy), tp)
            if (row.text.isNotEmpty()) txt(c, ellipsize(bp, row.text, r.width()), r.left, capBaseline(bp, bcy), bp)
        }
        val more = st.notifs.size - first - rows
        if (more > 0) {
            val mp = font(fonts.pixelifyBold, sz(14f, 11f), ink).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("+$more", r.right, capBaseline(mp, top0 + rows * rowH + sz(6f, 4f)), mp)
        }
    }

    // ---- menu ---------------------------------------------------------------------------------

    override val customMenu get() = true
    override val gridMenu get() = true

    override fun drawMenuScreen(c: Canvas, r: RectF, apps: List<AppEntry>, selected: Int, hint: String) {
        val i = lcd(c, r)
        val scale = sz(3, 2)
        val topY = i.top + sz(30f, 20f); val botY = i.bottom - sz(30f, 20f)
        val page = selected / 8
        for (n in 0 until 8) {
            val idx = page * 8 + n
            val app = apps.getOrNull(idx) ?: break
            val cx = slotX(i, n % 4); val cy = if (n < 4) topY else botY
            if (idx == selected) {
                val h = sz(24f, 17f)
                fill.color = ink; c.drawRoundRect(cx - h, cy - h, cx + h, cy + h, 6f, 6f, fill)
                monoIcon(c, app, cx, cy, scale, pal.lcd, ink)
            } else monoIcon(c, app, cx, cy, scale, ink, pal.lcd)
        }

        val app = apps[selected]
        val mid = (topY + botY) / 2
        val big = sz(7, 4)
        val iconCy = mid - sz(40f, 26f)
        monoIcon(c, app, i.centerX(), iconCy, big, ink, pal.lcd)
        if (!compact) drawPet(c, i.right - 12 * 3f - 14, Math.round(iconCy - 18).toFloat(), 3f, false)
        val np = font(fonts.pixelifyBold, sz(28f, 18f), ink).apply { textAlign = Paint.Align.CENTER }
        val nameY = iconCy + 6 * big + sz(28f, 18f)
        txt(c, clip(np, app.label.uppercase(), i.width() - 16), i.centerX(), capBaseline(np, nameY), np)
        val hp = silk(8f, ink, bold = true).apply { textAlign = Paint.Align.CENTER; letterSpacing = 0.1f }
        val line = "${selected + 1}/${apps.size} · ${hint.uppercase()}"
        c.drawText(clip(hp, line, i.width() - 16), i.centerX(), capBaseline(hp, nameY + sz(28f, 18f)), hp)
        hp.letterSpacing = 0f
    }

    // ---- settings and feedback (drawn on the shell) ------------------------------------------

    override fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = font(fonts.pixelifyBold, sz(20f, 14f), ink).apply { textAlign = Paint.Align.CENTER }
        val w = p.measureText(text) + 36
        val h = sz(44f, 32f)
        val r = RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
        fill.color = pal.bezel; c.drawRoundRect(r, 10f, 10f, fill)
        fill.color = pal.lcd; c.drawRoundRect(RectF(r.left + 5, r.top + 5, r.right - 5, r.bottom - 5), 6f, 6f, fill)
        txt(c, text, cx, capBaseline(p, cy), p)
    }

    override fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean) {
        val row = RectF(r.left + 6, r.top, r.right - 6, r.bottom)
        if (selected) { fill.color = pal.outline; c.drawRoundRect(row, 8f, 8f, fill) }
        val fg = if (selected) Color.WHITE else pal.outline
        val cy = r.centerY()
        val p = font(fonts.pixelifyBold, sz(14f, 12f), fg)
        txt(c, label, row.left + 10, capBaseline(p, cy), p)
        val vp = font(fonts.pixelifyBold, sz(14f, 12f), fg).apply { textAlign = Paint.Align.RIGHT }
        txt(c, value, row.right - 10, capBaseline(vp, cy), vp)
    }

    override fun drawHint(c: Canvas, cx: Float, cy: Float, text: String) {
        val p = silk(8f, pal.outline, bold = true).apply { textAlign = Paint.Align.CENTER }
        c.drawText(clip(p, text.uppercase(), cx * 2 - 24), cx, capBaseline(p, cy), p)
    }

    override fun drawPreviewFrame(c: Canvas, r: RectF) {
        fill.color = pal.outline; c.drawRoundRect(r, 6f, 6f, fill)
    }

    // ---- carousel parts this layout doesn't use (kept simple) ----------------------------------

    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float) = maxWidth
    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {}
    override fun drawSideBars(c: Canvas, x: Float, top: Float, filled: Int, rightSide: Boolean, glyph: PixelIcon) {}
    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) =
        monoIcon(c, app, cx, cy, if (diameter >= 60) 3 else 2, ink, pal.lcd)
    /** Only the tall keypad labels its keys (on the shell, under the LCD). */
    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        if (!tall) return
        val p = font(fonts.pixelifyMedium, 12f, pal.bezel).apply { textAlign = Paint.Align.CENTER }
        c.drawText(text, cx, capBaseline(p, top + 7f), p)
    }
    override fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String) {}
    override fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int) {}
    override fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean) {}
    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {}
    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {}
    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {}
}
