package com.tt990.launcher.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.PowerManager
import android.os.SystemClock
import android.graphics.RectF
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.tt990.launcher.data.AppEntry
import com.tt990.launcher.theme.CarouselTheme
import com.tt990.launcher.theme.PixelIcons
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** What the idle screen shows. All values come from real data. */
data class IdleState(
    val time: String = "",
    val weekday: String = "",
    val dateTime: String = "",
    val carrier: String = "",
    val signalBars: Int = 0,
    val batteryBars: Int = 0,
    val hint: String = "",
    val dock: List<AppEntry> = emptyList(),
    /** Notification centre rows; empty = classic big clock layout. */
    val notifs: List<NotifRow> = emptyList(),
    /** Selected notification, or -1 when none is selected. */
    val notifFocus: Int = -1,
    /** Status glyphs for the strip: ringer, Wi-Fi, Bluetooth, charging. */
    val icons: List<com.tt990.launcher.theme.PixelIcon> = emptyList(),
)

data class NotifRow(val app: AppEntry?, val title: String, val text: String, val time: String)

/**
 * The carousel layout (2b, 2c, ...). Lays everything out on a 320x480 base screen and
 * scales by a whole number on larger screens so pixels stay crisp. The [theme] draws.
 */
class CarouselView(ctx: Context, var theme: CarouselTheme) : View(ctx) {

    enum class Mode { IDLE, MENU, SETTINGS }

    /** Which ring the menu shows: every app, or only apps with a key. */
    enum class Ring { ALL, KEYS }

    companion object {
        const val W = 320f
        const val H = 480f
        const val STATUS_H = 34f
        const val SOFT_H = 36f
        const val DOCK_CIRCLE = 52f
        const val DOCK_PITCH = 66f
        const val CARD_H = 128f
        const val SETTINGS_PER_PAGE = 4

        // Menu ring: centre off-screen to the left, 22 degrees between items.
        const val RING_CX = -50f
        const val RING_CY = STATUS_H + 190f
        const val RING_R = 140f
        const val RING_STEP_DEG = 22.0
        const val RING_SMALL = 42f
        const val RING_BIG = 66f
        const val PANEL_LEFT = 140f
        const val PANEL_W = 170f
    }

    var mode = Mode.IDLE
        set(v) { field = v; invalidate() }

    var idle = IdleState()
        set(v) { field = v; invalidate() }

    /** Apps on the ring. */
    var ringApps: List<AppEntry> = emptyList()
        private set
    var ring = Ring.ALL
        private set

    /** Index of the selected app. */
    var selected = 0
        private set

    /** Animated ring position; equals [selected] when the ring is at rest (may be unwrapped). */
    private var ringPos = 0f
    private var ringTarget = 0f
    private var anim: ValueAnimator? = null

    private val screen = RectF(0f, 0f, W, H)

    // ---- settings ----

    /** Settings rows as (label, value). */
    var settingRows: List<Pair<String, String>> = emptyList()
        set(v) { field = v; invalidate() }
    var settingSel = 0
        set(v) { field = v; invalidate() }
    /** True on the key-assignment page (12 rows, no preview). */
    var settingsKeysPage = false
        set(v) { field = v; invalidate() }
    /** Centre soft-key label on sub pages ("Pick", or "OK" on the password page). */
    var settingsOk = "Pick"
        set(v) { field = v; invalidate() }
    /** Helper lines under the rows on a sub page (the password page); empty = none. */
    var settingsHelp: List<String> = emptyList()
        set(v) { field = v; invalidate() }
    /** True when the ring is used to pick an app for a key. */
    var picking = false
        set(v) { field = v; invalidate() }

    private var previewBmp: Bitmap? = null
    private val previewPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    // ---- flash label ----

    private var flashText: String? = null
    private var flashUntil = 0L

    /** Shows [text] briefly in the middle of the screen, in the current theme's style. */
    fun flash(text: String) {
        flashText = text
        flashUntil = SystemClock.uptimeMillis() + 1200
        invalidate()
        postDelayed({ invalidate() }, 1250)
    }

    val selectedApp: AppEntry? get() = ringApps.getOrNull(selected)

    /** Digits typed for T9 search in the ring; shown in place of the hint. */
    var search = ""
        set(v) { field = v; invalidate() }

    /** Turns the ring the short way round to [index]. */
    fun select(index: Int) {
        val n = ringApps.size
        if (n < 2) return
        var d = Math.floorMod(index - selected, n)
        if (d > n / 2) d -= n
        turnBy(d)
    }

    fun setRing(apps: List<AppEntry>, kind: Ring, select: Int = 0) {
        anim?.cancel()
        ringApps = apps
        ring = kind
        selected = if (apps.isEmpty()) 0 else select.coerceIn(0, apps.size - 1)
        ringPos = selected.toFloat(); ringTarget = ringPos
        invalidate()
    }

    /** Turns the ring one step. +1 = next app (down), -1 = previous (up). */
    fun turn(dir: Int) = turnBy(dir)

    /** Jumps to the first app of the next (+1) or previous (-1) starting letter. */
    fun jumpLetter(dir: Int) {
        val n = ringApps.size
        if (n < 2) return
        fun letter(i: Int) = ringApps[Math.floorMod(i, n)].label.take(1).uppercase()
        val cur = letter(selected)
        var steps = 0
        if (dir > 0) {
            while (steps < n - 1 && letter(selected + steps + 1) == cur) steps++
            steps++
        } else {
            // Back to the start of this letter group; if already there, the start of the previous group.
            while (steps < n - 1 && letter(selected - steps - 1) == cur) steps++
            if (steps == 0) {
                val prev = letter(selected - 1)
                steps = 1
                while (steps < n - 1 && letter(selected - steps - 1) == prev) steps++
            }
            steps = -steps
        }
        turnBy(steps)
    }

    private fun turnBy(delta: Int) {
        val n = ringApps.size
        if (n < 2 || delta == 0) return
        selected = Math.floorMod(selected + delta, n)
        ringTarget += delta
        anim?.cancel()
        anim = ValueAnimator.ofFloat(ringPos, ringTarget).apply {
            duration = 140
            interpolator = DecelerateInterpolator()
            addUpdateListener { ringPos = it.animatedValue as Float; invalidate() }
            start()
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val s = maxOf(1, minOf((width / W).toInt(), (height / H).toInt())).toFloat()
        c.save()
        c.translate(((width - W * s) / 2).toInt().toFloat(), ((height - H * s) / 2).toInt().toFloat())
        c.scale(s, s)
        c.clipRect(screen)
        theme.drawBackground(c, screen)
        when (mode) {
            Mode.IDLE -> drawIdle(c, live = true)
            Mode.MENU -> drawMenu(c)
            Mode.SETTINGS -> drawSettings(c)
        }
        theme.drawStatusStrip(c, RectF(0f, 0f, W, STATUS_H), idle.carrier, idle.dateTime, idle.icons)
        theme.drawOverlay(c, screen)
        val ft = flashText
        if (ft != null && SystemClock.uptimeMillis() < flashUntil) theme.drawFlash(c, W / 2, H / 2, ft)
        c.restore()
    }

    private var notifFirst = 0

    /** Settings > Animations. Off = themes draw still frames. */
    var animations = true
        set(v) { field = v; invalidate() }

    /**
     * True when idle scenery may move: Settings > Animations is on, system animations are on
     * (Accessibility > Remove animations is off) and the screen is on. Otherwise a still frame is drawn.
     */
    private fun motionAllowed(): Boolean =
        animations && ValueAnimator.areAnimatorsEnabled() &&
            (context.getSystemService(PowerManager::class.java)?.isInteractive ?: true)

    /** About 15 fps for idle scenery: smooth enough for pixel art, easy on the battery. */
    private val sceneFrame = Runnable { if (mode == Mode.IDLE) invalidate() }

    /** [live]: the real screen (may schedule animation frames); false for the settings preview. */
    private fun drawIdle(c: Canvas, live: Boolean) {
        val st = idle
        val softTop = H - SOFT_H

        // Dock row: circles, 4px gap, 13px label line, 14px bottom padding.
        val dockTop = softTop - 14 - 13 - 4 - DOCK_CIRCLE
        val moving = live && motionAllowed()
        val animated = theme.drawIdleScene(c, RectF(0f, STATUS_H, W, softTop), dockTop - 10, SystemClock.uptimeMillis(), moving)
        removeCallbacks(sceneFrame)
        if (animated && moving && isShown) postDelayed(sceneFrame, 66)

        theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "Apps", if (st.notifFocus >= 0) "Open" else "Jump", "Keys")
        val n = st.dock.size.coerceAtMost(4)
        val pitch = if (n <= 3) 84f else DOCK_PITCH
        val x0 = W / 2 - (n - 1) * pitch / 2
        for (i in 0 until n) {
            val app = st.dock[i]
            val cx = x0 + i * pitch
            theme.drawAppCircle(c, cx, dockTop + DOCK_CIRCLE / 2, DOCK_CIRCLE, app, false)
            theme.drawAppLabel(c, cx, dockTop + DOCK_CIRCLE + 4, app.shortLabel)
        }

        if (st.notifs.isNotEmpty()) { drawNotifCentre(c, st, dockTop); return }

        // Middle area: clock card + hint, with side bars, centred between strip and dock.
        val midCy = (STATUS_H + dockTop) / 2
        val stackH = CARD_H + 18 + 19
        val cardTop = Math.round(midCy - stackH / 2).toFloat()
        val barsTop = Math.round(midCy - 59 / 2f).toFloat()
        theme.drawSideBars(c, 10f, barsTop, st.signalBars, false, PixelIcons.antenna)
        theme.drawSideBars(c, W - 10, barsTop, st.batteryBars, true, PixelIcons.battery)

        val colLeft = 32f; val colRight = W - 32
        val cw = theme.clockCardWidth(st.time, st.weekday, colRight - colLeft)
        val cl = Math.round(W / 2 - cw / 2).toFloat()
        theme.drawClockCard(c, RectF(cl, cardTop, cl + cw, cardTop + CARD_H), st.time, st.weekday)
        if (theme.showIdleHint) theme.drawHint(c, W / 2, cardTop + CARD_H + 18 + 9.5f, st.hint)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(sceneFrame)
        super.onDetachedFromWindow()
    }

    /** Compact clock band at the top, notification list in the middle. */
    private fun drawNotifCentre(c: Canvas, st: IdleState, dockTop: Float) {
        val band = RectF(32f, STATUS_H + 10, W - 32, STATUS_H + 70)
        theme.drawSideBars(c, 10f, band.centerY() - 59 / 2f, st.signalBars, false, PixelIcons.antenna)
        theme.drawSideBars(c, W - 10, band.centerY() - 59 / 2f, st.batteryBars, true, PixelIcons.battery)
        theme.drawClockBand(c, band, st.time, st.weekday)

        val panel = RectF(10f, band.bottom + 14, W - 14, dockTop - 14)
        val rowH = 42f
        val visible = ((panel.height() - 12) / rowH).toInt().coerceAtLeast(1)
        val total = st.notifs.size
        val focus = st.notifFocus
        if (focus < 0) notifFirst = 0
        else if (focus < notifFirst) notifFirst = focus
        else if (focus >= notifFirst + visible) notifFirst = focus - visible + 1
        notifFirst = notifFirst.coerceIn(0, (total - visible).coerceAtLeast(0))

        theme.drawNotifPanel(c, panel, notifFirst, visible, total)
        val right = if (total > visible) panel.right - 14 else panel.right - 6
        for (i in 0 until minOf(visible, total - notifFirst)) {
            val idx = notifFirst + i
            val n = st.notifs[idx]
            val top = panel.top + 6 + i * rowH
            theme.drawNotifRow(c, RectF(panel.left + 6, top, right, top + rowH), n.app, n.title, n.text, n.time, idx == focus)
        }
    }

    /** Settings rows at the top, live half-size preview of the idle screen below. */
    private fun drawSettings(c: Canvas) {
        val softTop = H - SOFT_H
        if (settingsKeysPage) {
            theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "Back", settingsOk, "")
            var top = STATUS_H + 6
            settingRows.forEachIndexed { i, (label, value) ->
                theme.drawSettingRow(c, RectF(10f, top, W - 14, top + 28), label, value, i == settingSel)
                top += 33
            }
            var y = top + 18
            for (line in settingsHelp) { theme.drawHint(c, W / 2, y, line); y += 24 }
            return
        }
        theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "Cancel", "Save", "")
        // Pages of SETTINGS_PER_PAGE rows; the page follows the selection, so the preview stays big.
        val rowH = 32f
        val pages = (settingRows.size + SETTINGS_PER_PAGE - 1) / SETTINGS_PER_PAGE
        val first = (settingSel / SETTINGS_PER_PAGE) * SETTINGS_PER_PAGE
        var top = STATUS_H + 8
        for (i in first until minOf(first + SETTINGS_PER_PAGE, settingRows.size)) {
            val (label, value) = settingRows[i]
            theme.drawSettingRow(c, RectF(10f, top, W - 14, top + rowH - 4), label, value, i == settingSel)
            top += rowH + 2
        }
        top = STATUS_H + 8 + SETTINGS_PER_PAGE * (rowH + 2)
        if (pages > 1) {
            theme.drawHint(c, W / 2, top + 7, "Page ${first / SETTINGS_PER_PAGE + 1}/$pages")
            top += 20
        }

        // Preview: render the idle screen off-screen with the pending look, then draw it at half size.
        val bmp = previewBmp ?: Bitmap.createBitmap(W.toInt(), H.toInt(), Bitmap.Config.ARGB_8888).also { previewBmp = it }
        val pc = Canvas(bmp)
        theme.drawBackground(pc, screen)
        drawIdle(pc, live = false)
        theme.drawStatusStrip(pc, RectF(0f, 0f, W, STATUS_H), idle.carrier, idle.dateTime, idle.icons)
        theme.drawOverlay(pc, screen)
        val ptop = Math.round(top + 6).toFloat()
        val ph = minOf(H / 2, softTop - 12 - ptop)
        val pw = Math.round(ph * W / H).toFloat()
        val left = Math.round((W - pw) / 2).toFloat()
        theme.drawPreviewFrame(c, RectF(left - 2, ptop - 2, left + pw + 2, ptop + ph + 2))
        c.drawBitmap(bmp, null, RectF(left, ptop, left + pw, ptop + ph), previewPaint)
    }

    private fun drawMenu(c: Canvas) {
        val softTop = H - SOFT_H
        if (picking) theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "Back", "Pick", "")
        else theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "Back", "Open", if (ring == Ring.ALL) "Keys" else "All")

        theme.drawMenuBackground(c, RectF(0f, STATUS_H, W, softTop))
        val n = ringApps.size
        if (n == 0) {
            theme.drawHint(c, W / 2, (STATUS_H + softTop) / 2, "No apps")
            return
        }

        // Ring: up to 7 items, i.e. offsets -3..3 around the animated position.
        // With fewer apps, show each once.
        val base = floor(ringPos).toInt()
        val frac = ringPos - base
        val reach = if (n >= 7) 3.5f else (n - 1) / 2f + 0.5f
        data class Item(val app: AppEntry, val off: Float)
        val items = ArrayList<Item>()
        for (k in -4..5) {
            val off = k - frac
            if (abs(off) > reach) continue
            if (n < 7 && abs(off) >= reach) continue
            items += Item(ringApps[Math.floorMod(base + k, n)], off)
        }
        // Far items first so the selected one sits on top.
        items.sortByDescending { abs(it.off) }
        for (it in items) {
            val a = Math.toRadians(it.off * RING_STEP_DEG)
            val x = RING_CX + RING_R * cos(a).toFloat()
            val y = RING_CY + RING_R * sin(a).toFloat()
            val t = abs(it.off).coerceAtMost(1f)
            val d = (RING_BIG + (RING_SMALL - RING_BIG) * t).roundToInt().toFloat()
            theme.drawAppCircle(c, x.roundToInt().toFloat(), y.roundToInt().toFloat(), d, it.app, abs(it.off) < 0.5f)
        }

        val app = ringApps[selected]
        theme.drawTitlePill(c, PANEL_LEFT, STATUS_H + 14, W - PANEL_LEFT - 8, app.label)
        val panel = RectF(PANEL_LEFT, STATUS_H + 80, PANEL_LEFT + PANEL_W, STATUS_H + 280)
        theme.drawArtPanel(c, panel, app)
        theme.drawMenuHint(c, W - 14, softTop - 14 - 12, when {
            search.isNotEmpty() -> "Find $search"
            picking -> app.note ?: "Press OK to pick!"
            else -> app.tagline
        })
    }
}
