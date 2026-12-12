package com.tt990.launcher.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.tt990.launcher.data.AppEntry
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 2e Sidekick Carousel, Pixel Christmas: 2b in winter. Night sky with stars, red strip,
 * Santa's sleigh flying by, falling snow, snowy ground with trees and a present countdown,
 * bauble app buttons. Seasonal: switched on by MainActivity (Dec 1 to Jan 6, or by hand).
 */
class XmasTheme(fonts: Fonts) : PixelTheme(fonts) {

    companion object {
        val PALETTE = PixelPalette(
            "Christmas",
            bg = "#262A5E", strip = "#E8505F", onBg = "#F4F7FF", dim = "#6A6FA8",
            ink = "#1A1446", shadow = "#1A1446", panel = "#FFFFFF", accent = "#E8505F",
            softBar = "#1A1446", softText = "#FFFFFF",
            // Bauble colours by role: phone, text, contacts, camera, music, maps, alarm.
            apps = listOf("#E8505F", "#4FB286", "#FFD86B", "#4FB286", "#FFD86B", "#F4F7FF", "#FFD86B"),
        )

        private val RED = Color.parseColor("#E8505F")
        private val DARK_RED = Color.parseColor("#B23446")
        private val GREEN = Color.parseColor("#4FB286")
        private val YELLOW = Color.parseColor("#FFD86B")
        private val SNOW = Color.parseColor("#F4F7FF")
        private val TRUNK = Color.parseColor("#6E4426")
        private val MOON = Color.parseColor("#FFF3C4")
        private val SKY_BLUE = Color.parseColor("#B8DCFF")
        private val LILAC = Color.parseColor("#C4B9D7")
        private val WHITE = Color.WHITE

        /** Santa's sleigh and two reindeer, from design/christmas-theme/santa-sleigh.gif (49x14, 2 frames). */
        private val SLEIGH_TOP = listOf(
            ".......aaaa.................b...b........b...b...",
            "......caccc..................b.b..........b.b....",
            ".ddedd..ffg..................b.b..........b.b....",
            ".ddddd..cccc.................hhg..........hhg....",
            ".ddddd..cccc................hhhhhb.......hhhhhi..",
            ".jjjj..aaaaaaag..a...chhhhhhhh....chhhhhhhh......",
            ".jjjj..ggegg...eaaeeeehhhhhheeeeeeehhhhhhe.......",
            ".jjjj..aaaaa....aa....hkkkkkh......hkkkkkh.......",
        )
        private val SLEIGH_LEGS = listOf(
            listOf(".jaaaaaaaaaaaaaaa.....b.b.b.b......b.b.b.b.......",
                   "..aaaaaaaaaaaaaaa.....b.b.b.b......b.b.b.b......."),
            listOf(".jaaaaaaaaaaaaaaa....b.b...b.b....b.b...b.b......",
                   "..aaaaaaaaaaaaaaa...b..b....b....b..b....b......."),
        )
        private val SLEIGH_BOTTOM = listOf(
            "..eeeeeeeeeeeeeee................................",
            "...e..........e..................................",
            "...e..........e...e..............................",
            ".eeeeeeeeeeeeeeeee...............................",
        )
        private val SLEIGH_COLORS = mapOf(
            'a' to "#E8505F", 'b' to "#6E4426", 'c' to "#F4F7FF", 'd' to "#4FB286",
            'e' to "#FFD86B", 'f' to "#FFD9C2", 'g' to "#1A1446", 'h' to "#B57A4C",
            'i' to "#FF5A6A", 'j' to "#B23446", 'k' to "#E3B58A",
        ).mapValues { Color.parseColor(it.value) }
        private val SLEIGH_FRAMES = SLEIGH_LEGS.map { SLEIGH_TOP + it + SLEIGH_BOTTOM }
        private const val SLEIGH_W = 49
        private const val SLEIGH_SCALE = 3

        /** y = star, g = green, r = red bauble, o = yellow bauble, b = trunk. */
        private val SMALL_TREE = listOf(
            "....y....",
            "...ggg...",
            "...ggg...",
            "..ggggg..",
            "..grggg..",
            ".ggggggg.",
            ".gggggog.",
            "ggggggggg",
            "gggrggggg",
            "....b....",
            "....b....",
        )
        private val BIG_TREE = listOf(
            ".......y.......",
            "......ggg......",
            ".....ggrgg.....",
            "....ggggogg....",
            ".....ggggg.....",
            "....goggggg....",
            "...ggggrgggg...",
            "....ggggggg....",
            "...grggggogg...",
            "..gggoggggrgg..",
            ".ggrggggggoggg.",
            "......bbb......",
            "......bbb......",
        )
        private val MOON_SHAPE = listOf(
            "..yyyy",
            ".yyy..",
            "yyy...",
            "yyy...",
            "yyy...",
            "yyy...",
            ".yyy..",
            "..yyyy",
        )
        private val HOLLY = listOf(
            "g.....g",
            "gg.r.gg",
            "gggrggg",
            ".gg.gg.",
        )

        /** A present: x centre on a 320 screen, size, box and ribbon colours. */
        private class Present(val cx: Int, val w: Int, val h: Int, val box: Int, val ribbon: Int)

        /** The 12 slots under the tree, in the order they appear (Dec 1 first). From the 2e+ design. */
        private val PRESENTS = listOf(
            Present(96, 22, 18, RED, YELLOW),
            Present(126, 18, 14, WHITE, RED),
            Present(69, 18, 14, YELLOW, RED),
            Present(169, 16, 16, GREEN, YELLOW),
            Present(201, 18, 12, SKY_BLUE, RED),
            Present(39, 20, 14, WHITE, RED),
            Present(223, 16, 12, LILAC, RED),
            Present(244, 14, 12, YELLOW, RED),
            Present(271, 14, 14, GREEN, WHITE),
            Present(18, 16, 14, RED, YELLOW),
            Present(151, 12, 10, YELLOW, RED),
            Present(296, 14, 12, SKY_BLUE, RED),
        )

        /** Fly-by cycle: the sleigh crosses in [FLY_MS], then the sky is empty until the next one. */
        private const val CYCLE_MS = 8000L
        private const val FLY_MS = 4500L

        /** Debug builds only: a pretend date for testing (set from an adb intent extra). */
        @Volatile var dateOverride: LocalDate? = null
        fun today(): LocalDate = dateOverride ?: LocalDate.now()

        /** Dec 1 to Jan 6. */
        fun inSeason(d: LocalDate): Boolean = d.monthValue == 12 || (d.monthValue == 1 && d.dayOfMonth <= 6)

        /** Presents under the tree: one more every 2 days from Dec 1, 12 from Christmas Eve. */
        fun presentsOn(d: LocalDate): Int = when {
            d.monthValue == 12 -> minOf(12, ceil(d.dayOfMonth / 2.0).toInt())
            d.monthValue == 1 && d.dayOfMonth <= 6 -> 12
            else -> 0
        }

        /** Line on the clock card. */
        fun countdown(d: LocalDate): String {
            if (d.monthValue == 12 && d.dayOfMonth == 25) return "Merry Xmas!"
            if ((d.monthValue == 12 && d.dayOfMonth > 25) || (d.monthValue == 1 && d.dayOfMonth <= 6)) return "Happy holidays!"
            var xmas = LocalDate.of(d.year, 12, 25)
            if (d.isAfter(xmas)) xmas = xmas.plusYears(1)
            val n = ChronoUnit.DAYS.between(d, xmas)
            return if (n == 1L) "1 sleep to Xmas!" else "$n sleeps to Xmas"
        }
    }

    init { pal = PALETTE }

    /** Draws a char grid; [colors] maps chars to colours, '.' and unknown chars are skipped. */
    private fun grid(c: Canvas, rows: List<String>, x: Float, y: Float, cell: Int, colors: (Char) -> Int?) {
        val k = cell.toFloat()
        val x0 = Math.round(x).toFloat(); val y0 = Math.round(y).toFloat()
        rows.forEachIndexed { j, row ->
            row.forEachIndexed { i, ch ->
                val col = colors(ch) ?: return@forEachIndexed
                crisp.color = col
                c.drawRect(x0 + i * k, y0 + j * k, x0 + (i + 1) * k, y0 + (j + 1) * k, crisp)
            }
        }
    }

    // ---- background: night sky with a regular star pattern -----------------------------

    override fun drawBackground(c: Canvas, r: RectF) {
        c.drawColor(pal.bg)
        // White stars on a 16x24 grid (every other row shifted), small yellow ones in between.
        var row = 0
        var y = r.top + 40f
        while (y < r.bottom) {
            val shift = if (row % 2 == 0) 6f else 14f
            var x = shift
            var i = 0
            while (x < r.right) {
                val h = (row * 31 + i * 17) % 11
                crisp.color = if (h == 3 || h == 7) YELLOW else SNOW
                if (h != 5) c.drawRect(x, y, x + 2, y + 2, crisp)
                x += 16f; i++
            }
            y += 24f; row++
        }
    }

    // ---- idle scene ---------------------------------------------------------------------

    override val showIdleHint: Boolean get() = false

    override fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean {
        val today = today()
        val t = if (moving) timeMs else 0L

        // Moon, top right.
        grid(c, MOON_SHAPE, r.right - sz(40f, 28f), r.top + sz(14f, 10f), sz(3, 2)) { if (it == 'y') MOON else null }
        val sleighScale = sz(SLEIGH_SCALE, 2)

        // Santa: crosses left to right every CYCLE_MS, legs alternate every 180 ms, slight bob.
        // Still frame (no animations / screen off): parked at the left, as in the design.
        val sx: Float; val frame: Int; val bob: Int
        if (moving) {
            val ph = t % CYCLE_MS
            frame = ((t / 180) % 2).toInt()
            bob = (sin(t / 1000.0 * 2 * PI * 1.2) * 2).roundToInt()
            sx = if (ph < FLY_MS) {
                val span = r.width() + SLEIGH_W * sleighScale
                -SLEIGH_W * sleighScale + span * ph / FLY_MS
            } else Float.NaN
        } else { sx = 4f; frame = 0; bob = 0 }
        if (!sx.isNaN()) grid(c, SLEIGH_FRAMES[frame], sx, r.top + sz(10f, 6f) + bob, sleighScale) { SLEIGH_COLORS[it] }

        // Falling snow over the sky (stops at the ground).
        val skyH = groundTop - r.top
        for (i in 0 until 26) {
            val speed = 14 + (i * 7) % 13            // px per second
            val y0 = (i * 53) % skyH.toInt()
            val x0 = (i * 37 + 11) % r.width().toInt()
            val y = r.top + ((y0 + t * speed / 1000f) % skyH)
            val x = x0 + (sin(t / 1000.0 * (0.6 + (i % 5) * 0.15) + i) * 6).toFloat()
            crisp.color = SNOW
            val px = x.roundToInt().toFloat(); val py = y.roundToInt().toFloat()
            c.drawRect(px, py, px + 2, py + 2, crisp)
        }

        // Ground: snow from groundTop to the soft keys, with a few soft mounds on top.
        crisp.color = SNOW
        c.drawRect(r.left, groundTop, r.right, r.bottom, crisp)
        // Positions are on the 320 design; [k] maps them to a compact screen.
        val k = r.width() / 320f
        for ((mx, mw) in listOf(30 to 60, 120 to 90, 236 to 54)) c.drawRect(Math.round(mx * k).toFloat(), groundTop - 2, Math.round((mx + mw) * k).toFloat(), groundTop, crisp)

        // Small trees at the sides.
        val treeColors = { ch: Char -> when (ch) { 'g' -> GREEN; 'r' -> RED; 'o' -> YELLOW; 'y' -> YELLOW; 'b' -> TRUNK; else -> null } }
        val bigCell = sz(4, 3); val smallCell = sz(3, 2)
        grid(c, SMALL_TREE, sz(11f, 6f), groundTop - SMALL_TREE.size * bigCell, bigCell, treeColors)
        grid(c, SMALL_TREE, r.right - sz(40f, 26f), groundTop - SMALL_TREE.size * smallCell, smallCell, treeColors)

        // Present countdown: from Dec 1 a big tree with presents under it.
        val n = presentsOn(today)
        if (n > 0) {
            val eve = today.monthValue == 12 && today.dayOfMonth == 24
            val twinkle = eve && moving && (t / 400) % 2 == 1L
            val cell = sz(5, 4)
            grid(c, BIG_TREE, Math.round(134f * k - 15 * cell / 2f).toFloat(), groundTop - BIG_TREE.size * cell + 2, cell) { ch ->
                if (ch == 'y') (if (twinkle) WHITE else YELLOW) else treeColors(ch)
            }
            for (p in PRESENTS.take(n)) drawPresent(c, p, groundTop + sz(4f, 3f), k)
        }
        return true
    }

    /** A box with a 2px ink outline, a ribbon cross and a bow, standing on [base]. */
    private fun drawPresent(c: Canvas, p: Present, base: Float, k: Float) {
        // Sizes scale with [k] but stay even, so the 4px ribbon stays centred.
        val w = maxOf(10, Math.round(p.w * k / 2) * 2); val h = maxOf(8, Math.round(p.h * k / 2) * 2)
        val cx = Math.round(p.cx * k)
        val l = (cx - w / 2).toFloat(); val rt = l + w
        val top = base - h
        crisp.color = pal.ink; c.drawRect(l, top, rt, base, crisp)
        crisp.color = p.box; c.drawRect(l + 2, top + 2, rt - 2, base - 2, crisp)
        crisp.color = p.ribbon
        val mid = (cx - 2).toFloat()
        c.drawRect(mid, top + 2, mid + 4, base - 2, crisp)
        val band = Math.round(top + h * 0.4f).toFloat()
        c.drawRect(l + 2, band, rt - 2, band + 3, crisp)
        // Bow: two loops on the lid.
        crisp.color = pal.ink
        c.drawRect(mid - 4, top - 5, mid + 8, top, crisp)
        crisp.color = p.ribbon
        c.drawRect(mid - 2, top - 3, mid + 1, top, crisp)
        c.drawRect(mid + 3, top - 3, mid + 6, top, crisp)
    }

    // ---- strip, soft keys ---------------------------------------------------------------

    override fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>) {
        crisp.color = pal.strip; c.drawRect(r.left, r.top, r.right, r.bottom - 2, crisp)
        crisp.color = pal.shadow; c.drawRect(r.left, r.bottom - 2, r.right, r.bottom, crisp)
        val cy = r.top + (r.height() - 2) / 2f
        // Logo: green badge with the white spider.
        val by = Math.round(cy - 10).toFloat()
        val bx = r.left + sz(8f, 4f)
        crisp.color = pal.ink; c.drawRect(bx, by, bx + 20, by + 20, crisp)
        crisp.color = GREEN; c.drawRect(bx + 2, by + 2, bx + 18, by + 18, crisp)
        drawIcon(c, PixelIcons.spider, bx + 3, by + 3, 2, light = GREEN, dark = WHITE)
        icons.forEachIndexed { i, g -> drawIcon(c, g, bx + sz(28f, 24f) + i * sz(18f, 16f), Math.round(cy - 7).toFloat(), 2, light = pal.strip, dark = WHITE) }
        val p = font(fonts.silkscreen, sz(12f, 10f), WHITE).apply { textAlign = Paint.Align.RIGHT }
        txt(c, dateTime, r.right - sz(10f, 6f), capBaseline(p, cy), p)
    }

    override fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String) {
        crisp.color = pal.softBar; c.drawRect(r, crisp)
        val cy = r.centerY()
        val p = font(fonts.silkscreen, sz(13f, 11f), WHITE)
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
            // Idle "Jump" is red with white text (2e idle); Open / Pick / Save are green with ink (2e menu).
            val jump = center == "Jump"
            crisp.color = WHITE; c.drawRect(pill, crisp)
            crisp.color = if (jump) RED else GREEN; c.drawRect(pill.left + 2, pill.top + 2, pill.right - 2, pill.bottom - 2, crisp)
            p.color = if (jump) WHITE else pal.ink
            txt(c, center, pill.centerX(), base, p)
        }
    }

    // ---- clock card: time + sleeps to Xmas, holly on the corner ------------------------

    override fun clockCardWidth(time: String, weekday: String, maxWidth: Float): Float {
        val padX = sz(48f, 28f)
        val tw = digitsWidth(time, digitScale(time, maxWidth - padX, sz(7, 6)))
        val sw = font(fonts.silkscreen, sz(12f, 9f), DARK_RED).measureText(countdown(today()).uppercase())
        return minOf(maxWidth, Math.round(maxOf(tw.toFloat(), sw) + padX).toFloat())
    }

    override fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String) {
        if (compact) {
            // 84px card: digits (scale 6) centred at 30, countdown at 66.
            panel(c, r, 9f, 4f)
            drawDigits(c, time, r.centerX(), r.top + 30, digitScale(time, r.width() - 28, 6), pal.ink)
            val p = font(fonts.silkscreen, 9f, DARK_RED).apply { textAlign = Paint.Align.CENTER }
            txt(c, countdown(today()).uppercase(), r.centerX(), capBaseline(p, r.top + 66), p)
            grid(c, HOLLY, r.right - 18, r.top - 4, 2) { when (it) { 'g' -> GREEN; 'r' -> RED; else -> null } }
            return
        }
        panel(c, r, 12f, 6f)
        val top = r.top + 16
        drawDigits(c, time, r.centerX(), top + 40, digitScale(time, r.width() - 48, 7), pal.ink)
        val p = font(fonts.silkscreen, 12f, DARK_RED).apply { textAlign = Paint.Align.CENTER }
        txt(c, countdown(today()).uppercase(), r.centerX(), capBaseline(p, top + 80 + 8), p)
        grid(c, HOLLY, r.right - 26, r.top - 6, 3) { when (it) { 'g' -> GREEN; 'r' -> RED; else -> null } }
    }

    // ---- baubles ------------------------------------------------------------------------

    override fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean) {
        // Cap: a small yellow block with an ink outline on top of the bauble.
        val r = diameter / 2
        val capW = if (diameter >= 50) 10f else 8f
        val capTop = Math.round(cy - r - 5).toFloat()
        crisp.color = pal.ink; c.drawRect(cx - capW / 2, capTop, cx + capW / 2, capTop + 8, crisp)
        crisp.color = YELLOW; c.drawRect(cx - capW / 2 + 2, capTop + 2, cx + capW / 2 - 2, capTop + 6, crisp)
        super.drawAppCircle(c, cx, cy, diameter, app, selected)
    }

    // ---- menu: snowy ground, holly title pill, candy-cane art panel ---------------------

    override fun drawMenuBackground(c: Canvas, r: RectF) {
        // Snow along the bottom with a stepped top edge.
        crisp.color = SNOW
        val k = r.width() / 320f
        fun x(v: Int) = Math.round(v * k).toFloat()
        c.drawRect(r.left, r.bottom - 10, r.right, r.bottom, crisp)
        c.drawRect(r.left + x(50), r.bottom - 14, r.right - x(34), r.bottom - 10, crisp)
        c.drawRect(r.left + x(115), r.bottom - 17, r.right - x(70), r.bottom - 14, crisp)
    }

    override fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String) {
        val holly = 7 * 2 + sz(8f, 5f)   // holly width + gap
        val pad = sz(36f, 24f); val h = sz(33f, 26f)
        val p = font(fonts.pixelifyBold, sz(24f, 18f), pal.ink)
        while (p.measureText(text) > maxWidth - pad - holly && p.textSize > 10f) p.textSize -= 1f
        val w = Math.round(p.measureText(text) + pad + holly).toFloat()
        val r = RectF(left, top, left + w, top + h)
        fill.color = pal.ink; c.drawRoundRect(r, h / 2, h / 2, fill)
        fill.color = pal.panel; c.drawRoundRect(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2, h / 2 - 2, h / 2 - 2, fill)
        grid(c, HOLLY, r.left + pad / 2 - 2, Math.round(r.centerY() - 4).toFloat(), 2) { when (it) { 'g' -> GREEN; 'r' -> RED; else -> null } }
        p.textAlign = Paint.Align.CENTER
        txt(c, text, r.left + pad / 2 + holly + (w - pad - holly) / 2, capBaseline(p, r.centerY()), p)
    }

    /** Square panel with a candy-cane border: ink, red/white diagonal stripes, ink; white inside. */
    override fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry) {
        val sh = sz(6f, 4f); val band = sz(7f, 6f)
        crisp.color = pal.shadow; c.drawRect(r.left + sh, r.top + sh, r.right + sh, r.bottom + sh, crisp)
        crisp.color = pal.ink; c.drawRect(r, crisp)
        val stripes = RectF(r.left + 2, r.top + 2, r.right - 2, r.bottom - 2)
        val inner = RectF(stripes.left + band, stripes.top + band, stripes.right - band, stripes.bottom - band)
        c.save()
        c.clipRect(stripes)
        c.clipOutRect(inner)
        crisp.color = SNOW; c.drawRect(stripes, crisp)
        // Diagonal red bands, 11px wide every 23px, sloping down to the right.
        crisp.color = RED
        val path = android.graphics.Path()
        val h = stripes.height()
        var x = stripes.left - h
        while (x < stripes.right) {
            path.reset()
            path.moveTo(x, stripes.top); path.lineTo(x + 11, stripes.top)
            path.lineTo(x + 11 + h, stripes.bottom); path.lineTo(x + h, stripes.bottom); path.close()
            c.drawPath(path, crisp)
            x += 23
        }
        c.restore()
        crisp.color = pal.ink; c.drawRect(inner, crisp)
        crisp.color = WHITE; c.drawRect(inner.left + 2, inner.top + 2, inner.right - 2, inner.bottom - 2, crisp)

        val scale = sz(10, 8)
        val size = 12f * scale
        val x0 = Math.round(r.centerX() - size / 2).toFloat()
        val y0 = Math.round(r.centerY() - size / 2).toFloat()
        val role = app.role
        if (role != null) {
            // White baubles would vanish on the white panel; use sky blue for the light layer then.
            val light = colorFor(app).let { if (it == SNOW) SKY_BLUE else it }
            drawIcon(c, iconFor(role), x0, y0, scale, light)
        } else {
            pixelatedIcon(app)?.let { c.drawBitmap(it, null, RectF(x0, y0, x0 + size, y0 + size), bmpPaint) }
        }
    }

    override fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String) {
        val glyph = sz(24f, 12f)
        drawIcon(c, PixelIcons.keypad, right - glyph, cy - glyph / 2, sz(2, 1), dark = YELLOW)
        val p = font(fonts.pixelifyBold, sz(17f, 13f), WHITE).apply { textAlign = Paint.Align.RIGHT }
        txt(c, text, right - glyph - sz(8f, 5f), capBaseline(p, cy), p)
    }

    /** Dock labels sit on the snow, so they're ink, not the sky text colour. */
    override fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String) {
        val p = font(fonts.silkscreen, sz(11f, 9f), pal.ink).apply { textAlign = Paint.Align.CENTER }
        var s = text
        val max = labelMax(78f, 58f)
        while (s.length > 3 && p.measureText(s) > max) s = s.dropLast(1)
        if (s != text) s = s.dropLast(1) + "."
        txt(c, s, cx, capBaseline(p, top + sz(6f, 5f)), p)
    }
}
