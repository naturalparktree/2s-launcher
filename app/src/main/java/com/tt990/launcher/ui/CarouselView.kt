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
import com.tt990.launcher.theme.Hud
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
    /** Label of the app on the right soft key ("" = none). */
    val rightKey: String = "",
    /** Status glyphs for the strip: ringer, Wi-Fi, Bluetooth, charging. */
    val icons: List<com.tt990.launcher.theme.PixelIcon> = emptyList(),
    /** Short weekday and day, e.g. "Sat 12" (game-style HUD). */
    val shortDate: String = "",
    /** Unread texts (game-style HUD). */
    val unread: Int = 0,
    /** Apps on keys 1-8 (null = empty), for themes that show them on idle. */
    val keyApps: List<AppEntry?> = emptyList(),
)

data class NotifRow(val app: AppEntry?, val title: String, val text: String, val time: String)

/**
 * The carousel layout (2b, 2c, ...). Lays everything out on a 320x480 base screen and
 * scales by a whole number on larger screens so pixels stay crisp. The [theme] draws.
 */
class CarouselView(ctx: Context, var theme: CarouselTheme) : View(ctx) {

    enum class Mode { IDLE, MENU, SETTINGS }

    /**
     * Layout sizes in base pixels. [LARGE] is the TT990 (320x480, scaled by whole numbers on bigger
     * screens); [COMPACT] is the TT290 (240x320 at 1x), used when the view is smaller than LARGE.
     */
    data class Dims(
        val w: Float, val h: Float, val statusH: Float, val softH: Float,
        val dockCircle: Float, val dockPitch: Float, val dockPitch3: Float,
        /** Gap circle-label, label line height, padding under the labels. */
        val dockGap: Float, val dockLabelH: Float, val dockPad: Float,
        val cardH: Float, val hintGap: Float, val hintH: Float, val colInset: Float, val barsX: Float,
        val ringCx: Float, val ringCy: Float, val ringR: Float,
        val ringSmall: Float, val ringBig: Float, val panelLeft: Float, val panelW: Float,
        /** Menu: title pill top, art panel top and height (below the strip), hint line above the soft keys. */
        val titleTop: Float, val panelTop: Float, val panelH: Float, val menuHintUp: Float, val menuHintRight: Float,
        /** Notification centre: clock band top (below the strip) and height, gap around the list, row height. */
        val bandTop: Float, val bandH: Float, val notifGap: Float, val notifRowH: Float,
        /** Most notification rows shown at once; the panel shrinks to fit them (more scroll). */
        val notifMaxRows: Int,
    ) {
        companion object {
            val LARGE = Dims(
                w = 320f, h = 480f, statusH = 34f, softH = 36f,
                dockCircle = 52f, dockPitch = 66f, dockPitch3 = 84f, dockGap = 4f, dockLabelH = 13f, dockPad = 14f,
                cardH = 128f, hintGap = 18f, hintH = 19f, colInset = 32f, barsX = 10f,
                // Menu ring: centre off-screen to the left, 22 degrees between items.
                ringCx = -50f, ringCy = 34f + 190f, ringR = 140f, ringSmall = 42f, ringBig = 66f,
                panelLeft = 140f, panelW = 170f,
                titleTop = 14f, panelTop = 80f, panelH = 200f, menuHintUp = 26f, menuHintRight = 14f,
                bandTop = 10f, bandH = 60f, notifGap = 14f, notifRowH = 42f, notifMaxRows = 3,
            )
            val COMPACT = Dims(
                w = 240f, h = 320f, statusH = 24f, softH = 26f,
                dockCircle = 38f, dockPitch = 52f, dockPitch3 = 64f, dockGap = 3f, dockLabelH = 10f, dockPad = 8f,
                cardH = 84f, hintGap = 11f, hintH = 14f, colInset = 26f, barsX = 6f,
                ringCx = -38f, ringCy = 24f + 135f, ringR = 100f, ringSmall = 34f, ringBig = 48f,
                panelLeft = 100f, panelW = 130f,
                titleTop = 10f, panelTop = 50f, panelH = 160f, menuHintUp = 28f, menuHintRight = 8f,
                bandTop = 8f, bandH = 46f, notifGap = 8f, notifRowH = 32f, notifMaxRows = 3,
            )
        }
    }

    companion object {
        const val SETTINGS_PER_PAGE = 4
        const val RING_STEP_DEG = 22.0
    }

    private var d = Dims.LARGE
    private val W get() = d.w
    private val H get() = d.h
    private val STATUS_H get() = d.statusH
    private val SOFT_H get() = d.softH
    private val DOCK_CIRCLE get() = d.dockCircle
    private val DOCK_PITCH get() = d.dockPitch
    private val CARD_H get() = d.cardH
    private val RING_CX get() = d.ringCx
    private val RING_CY get() = d.ringCy
    private val RING_R get() = d.ringR
    private val RING_SMALL get() = d.ringSmall
    private val RING_BIG get() = d.ringBig
    private val PANEL_LEFT get() = d.panelLeft
    private val PANEL_W get() = d.panelW

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        d = if (w >= Dims.LARGE.w && h >= Dims.LARGE.h) Dims.LARGE else Dims.COMPACT
        screen.set(0f, 0f, W, H)
        previewBmp = null
    }

    var mode = Mode.IDLE
        set(v) { field = v; invalidate() }

    var idle = IdleState()
        set(v) { field = v; invalidate() }

    /** Apps on the ring. */
    var ringApps: List<AppEntry> = emptyList()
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
    /** Left soft-key label on sub pages ("Delete" on the password page, else none). */
    var settingsLeft = ""
        set(v) { field = v; invalidate() }
    /** Main settings page soft keys: OK ("Save", or "Edit" on rows that open a page) and Back ("Cancel" or "Back"). */
    var settingsMainOk = "Save"
        set(v) { field = v; invalidate() }
    var settingsMainBack = "Cancel"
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

    fun setRing(apps: List<AppEntry>, select: Int = 0) {
        anim?.cancel()
        ringApps = apps
        selected = if (apps.isEmpty()) 0 else select.coerceIn(0, apps.size - 1)
        ringPos = selected.toFloat(); ringTarget = ringPos
        invalidate()
    }

    // D-pad in the menu. Carousel: up/down turn the ring, left/right jump by letter.
    // Grid themes (Pocket Pet): left/right step one app, up/down a row of 4.
    fun navUp() = turn(if (theme.gridMenu) -4 else -1)
    fun navDown() = turn(if (theme.gridMenu) 4 else 1)
    fun navLeft() = if (theme.gridMenu) turn(-1) else jumpLetter(-1)
    fun navRight() = if (theme.gridMenu) turn(1) else jumpLetter(1)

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
        theme.compact = d === Dims.COMPACT  // themes are shared and can be swapped, so set it every frame
        theme.frameTime = SystemClock.uptimeMillis()
        theme.animate = mode != Mode.SETTINGS && motionAllowed()
        theme.onIdle = mode == Mode.IDLE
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
        drawStrip(c)
        theme.drawOverlay(c, screen)
        // Blinking parts: redraw at the next toggle.
        removeCallbacks(blinkFrame)
        val bm = theme.blinkMs
        if (bm > 0 && theme.animate && isShown) postDelayed(blinkFrame, bm - theme.frameTime % bm + 5)
        val ft = flashText
        if (ft != null && SystemClock.uptimeMillis() < flashUntil) theme.drawFlash(c, W / 2, H / 2, ft)
        c.restore()
    }

    /** The theme's HUD if it has one, else the status strip. */
    private fun drawStrip(c: Canvas, preview: Boolean = false) {
        val r = RectF(0f, 0f, W, STATUS_H)
        val st = idle
        val m = if (preview) Mode.IDLE else mode
        val page = when (m) { Mode.IDLE -> 100; Mode.MENU -> 200; Mode.SETTINGS -> 300 }
        val pos = if (m == Mode.MENU && ringApps.isNotEmpty()) "${selected + 1}/${ringApps.size}" else ""
        if (!theme.drawHud(c, r, Hud(st.shortDate, st.dateTime, st.unread, st.batteryBars, st.icons, st.time, page, pos)))
            theme.drawStatusStrip(c, r, st.carrier, st.dateTime, st.icons)
    }

    private var notifFirst = 0
    /** First visible row on the keys page when it scrolls. */
    private var keysFirst = 0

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
    private val blinkFrame = Runnable { if (mode != Mode.SETTINGS) invalidate() }

    /** [live]: the real screen (may schedule animation frames); false for the settings preview. */
    private fun drawIdle(c: Canvas, live: Boolean) {
        val st = idle
        val softTop = H - SOFT_H

        // Dock row: circles, gap, label line, bottom padding. Or the theme's list (Teletext page index).
        val n = st.dock.size.coerceAtMost(4)
        val listH = theme.dockListHeight(n)
        val dockTop = if (listH > 0) softTop - listH else softTop - d.dockPad - d.dockLabelH - d.dockGap - DOCK_CIRCLE
        val moving = live && motionAllowed()
        theme.notifsShown = st.notifs.isNotEmpty()
        if (theme.customIdle) {
            theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "Apps", if (st.notifFocus >= 0) "Open" else "Jump", if (st.notifFocus >= 0) "Back" else softLabel(st.rightKey))
            val anim = theme.drawIdleScreen(c, RectF(0f, STATUS_H, W, softTop), st, SystemClock.uptimeMillis(), moving)
            removeCallbacks(sceneFrame)
            if (anim && moving && isShown) postDelayed(sceneFrame, 66)
            return
        }
        val animated = theme.drawIdleScene(c, RectF(0f, STATUS_H, W, softTop), dockTop - 10, SystemClock.uptimeMillis(), moving)
        removeCallbacks(sceneFrame)
        if (animated && moving && isShown) postDelayed(sceneFrame, 66)

        theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "Apps", if (st.notifFocus >= 0) "Open" else "Jump", if (st.notifFocus >= 0) "Back" else softLabel(st.rightKey))
        val pitch = if (n <= 3) d.dockPitch3 else DOCK_PITCH
        val x0 = W / 2 - (n - 1) * pitch / 2
        if (listH > 0) theme.drawDockList(c, RectF(0f, dockTop, W, softTop), st.dock.take(n))
        else for (i in 0 until n) {
            val app = st.dock[i]
            val cx = x0 + i * pitch
            theme.drawAppCircle(c, cx, dockTop + DOCK_CIRCLE / 2, DOCK_CIRCLE, app, false)
            theme.drawAppLabel(c, cx, dockTop + DOCK_CIRCLE + d.dockGap, app.shortLabel)
        }

        if (st.notifs.isNotEmpty()) { drawNotifCentre(c, st, dockTop); return }

        // Middle area: clock card + hint, with side bars, centred between strip and dock.
        // Themes with the hint above the dock: the hint box sits on the dock, the clock is centred above it.
        val hintAbove = theme.idleHintAboveDock && theme.showIdleHint
        val boxH = if (d === Dims.COMPACT) 28f else 40f
        val boxGap = if (d === Dims.COMPACT) 6f else 12f
        val midBottom = if (hintAbove) dockTop - boxGap - boxH else dockTop
        val midCy = (STATUS_H + theme.idleTopInset + midBottom) / 2
        val hint = theme.showIdleHint && !hintAbove
        if (hintAbove) theme.drawIdleHintBox(c, W / 2, dockTop - boxGap - boxH / 2, st.hint)
        val stackH = if (hintAbove) CARD_H else CARD_H + d.hintGap + d.hintH  // same spot with or without the hint (Christmas hides it)
        val cardTop = Math.round(midCy - stackH / 2).toFloat()
        val barsTop = Math.round(midCy - 59 / 2f).toFloat()
        theme.drawSideBars(c, d.barsX, barsTop, st.signalBars, false, PixelIcons.antenna)
        theme.drawSideBars(c, W - d.barsX, barsTop, st.batteryBars, true, PixelIcons.battery)

        val colLeft = d.colInset; val colRight = W - d.colInset
        val cw = theme.clockCardWidth(st.time, st.weekday, colRight - colLeft)
        val cl = Math.round(W / 2 - cw / 2).toFloat()
        theme.drawClockCard(c, RectF(cl, cardTop, cl + cw, cardTop + CARD_H), st.time, st.weekday)
        if (hint) theme.drawHint(c, W / 2, cardTop + CARD_H + d.hintGap + d.hintH / 2, st.hint)
    }

    /** Soft-key labels are short: long app names are cut to 8 characters with a dot. */
    private fun softLabel(s: String) = if (s.length > 9) s.take(8).trimEnd() + "." else s

    override fun onDetachedFromWindow() {
        removeCallbacks(sceneFrame)
        removeCallbacks(blinkFrame)
        super.onDetachedFromWindow()
    }

    /** Compact clock band at the top, notification list in the middle. */
    private fun drawNotifCentre(c: Canvas, st: IdleState, dockTop: Float) {
        val bandTop = STATUS_H + theme.idleTopInset + d.bandTop
        val band = RectF(d.colInset, bandTop, W - d.colInset, bandTop + d.bandH)
        val barsTop = Math.round(band.centerY() - 59 / 2f).toFloat()
        theme.drawSideBars(c, d.barsX, barsTop, st.signalBars, false, PixelIcons.antenna)
        theme.drawSideBars(c, W - d.barsX, barsTop, st.batteryBars, true, PixelIcons.battery)
        theme.drawClockBand(c, band, st.time, st.weekday)

        val rowH = d.notifRowH
        val panelTop = band.bottom + d.notifGap
        val visible = ((dockTop - d.notifGap - panelTop - 12) / rowH).toInt().coerceIn(1, d.notifMaxRows)
        // Just tall enough for its rows, so the scenery above the dock (Christmas tree, presents, snow)
        // stays visible.
        val panelBottom = panelTop + 12 + visible * rowH
        val panel = RectF(10f, panelTop, W - 14, panelBottom)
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
            theme.drawSoftKeys(c, RectF(0f, softTop, W, H), settingsLeft, settingsOk, "Back")
            // Rows scroll when they don't all fit (12 key rows on the TT290); the window follows the selection.
            val rowH = if (d === Dims.COMPACT) 24f else 28f
            val step = rowH + if (d === Dims.COMPACT) 3 else 5
            var top = STATUS_H + 6
            val helpH = if (settingsHelp.isEmpty()) 0f else 18f + 24f * settingsHelp.size
            val fit = ((softTop - 6 - top - helpH + (step - rowH)) / step).toInt().coerceAtLeast(1)
            val total = settingRows.size
            if (settingSel < keysFirst) keysFirst = settingSel
            else if (settingSel >= keysFirst + fit) keysFirst = settingSel - fit + 1
            keysFirst = keysFirst.coerceIn(0, (total - fit).coerceAtLeast(0))
            for (i in keysFirst until minOf(total, keysFirst + fit)) {
                val (label, value) = settingRows[i]
                theme.drawSettingRow(c, RectF(10f, top, W - 14, top + rowH), label, value, i == settingSel)
                top += step
            }
            var y = top + 18
            for (line in settingsHelp) { theme.drawHint(c, W / 2, y, line); y += 24 }
            return
        }
        theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "", settingsMainOk, settingsMainBack)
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
        theme.onIdle = true
        drawIdle(pc, live = false)
        drawStrip(pc, preview = true)
        theme.onIdle = false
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
        theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "", if (picking) "Pick" else "Open", "Back")

        theme.drawMenuBackground(c, RectF(0f, STATUS_H, W, softTop))
        val n = ringApps.size
        if (n == 0) {
            theme.drawHint(c, W / 2, (STATUS_H + softTop) / 2, "No apps")
            return
        }

        if (theme.customMenu) {
            val app = ringApps[selected]
            theme.drawMenuScreen(c, RectF(0f, STATUS_H, W, softTop), ringApps, selected, when {
                search.isNotEmpty() -> "Find $search"
                picking -> app.note ?: "Press OK to pick!"
                else -> app.tagline
            })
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
        theme.drawTitlePill(c, PANEL_LEFT, STATUS_H + d.titleTop, W - PANEL_LEFT - 8, app.label)
        val panel = RectF(PANEL_LEFT, STATUS_H + d.panelTop, PANEL_LEFT + PANEL_W, STATUS_H + d.panelTop + d.panelH)
        theme.drawArtPanel(c, panel, app)
        theme.drawMenuHint(c, W - d.menuHintRight, softTop - d.menuHintUp, when {
            search.isNotEmpty() -> "Find $search"
            picking -> app.note ?: "Press OK to pick!"
            else -> app.tagline
        })
    }
}
