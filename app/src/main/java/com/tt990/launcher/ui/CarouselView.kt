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
    /** Touch keypad (tall screens): 1-9, *, 0, #. Empty on the TTfones. */
    val pad: List<PadKey> = emptyList(),
)

/** One key of the touch keypad: the key code it sends, its label and its app (null = empty key). */
data class PadKey(val code: Int, val label: String, val app: AppEntry?)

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
        /** Menu ring: degrees between items and how many items either side of the middle. */
        val ringStep: Float = 22f, val ringReach: Float = 3.5f,
        /** Tall touch screens (Pixel): a 3x4 touch keypad replaces the dock, and taps work. */
        val keypad: Boolean = false,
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

            /** Tall phones (Pixel 8a, 1080x2400): 360 base px wide (3x), as tall as the screen allows. */
            const val TALL_W = 360f
            fun tall(h: Float): Dims {
                val statusH = 34f; val softH = 44f
                val midY = statusH + (h - statusH - softH) / 2
                val panelH = 230f
                val panelTop = midY - statusH - panelH / 2
                return LARGE.copy(
                    w = TALL_W, h = h, softH = softH,
                    // A wide ring (centre far off-screen) so its items run down the whole height.
                    ringCx = -300f, ringCy = midY, ringR = 400f, ringSmall = 48f, ringBig = 76f,
                    ringStep = 10f, ringReach = 5.5f,
                    panelLeft = 150f, panelW = 196f,
                    titleTop = panelTop - 46f, panelTop = panelTop, panelH = panelH, menuHintUp = 30f,
                    notifMaxRows = 4, keypad = true,
                )
            }
        }
    }

    companion object {
        const val SETTINGS_PER_PAGE = 4
        /** Touch keypad: column pitch, row pitch and circle size (base px). */
        const val PAD_PITCH_X = 104f
        const val PAD_ROW_H = 88f
        const val PAD_CIRCLE = 56f
        private const val HIT_PAGE = 30_000
        private const val HIT_NOTIF = 10_000
        private const val HIT_ROW = 20_000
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

    /** Set by the activity on tall phones, so the tall layout stays while the keyboard takes half the screen. */
    var forceTall = false

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        d = when {
            (forceTall || h >= w * 1.8f) && w >= Dims.TALL_W -> Dims.tall(Math.floor(h / Math.floor(w / Dims.TALL_W.toDouble())).toFloat())
            w >= Dims.LARGE.w && h >= Dims.LARGE.h -> Dims.LARGE
            else -> Dims.COMPACT
        }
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

    // ---- touch (tall screens only; the TTfones are driven by keys) ----

    /** True on tall touch screens: the keypad is shown and taps work. */
    val touch: Boolean get() = d.keypad

    /** A tap or hold on a key: the key code, and true for a hold (speed dial on 1-9). */
    var onTouchKey: ((code: Int, long: Boolean) -> Unit)? = null
    /** A tap on a settings row: its index and where across the screen (0..1), for Left/Right. */
    var onRowTap: ((index: Int, x: Float) -> Unit)? = null
    /** A tap on a notification row. */
    var onNotifTap: ((index: Int) -> Unit)? = null
    /** Settings: previous (-1) or next (+1) page, from the page arrows or a vertical swipe. */
    var onPage: ((dir: Int) -> Unit)? = null

    /** Touch phones: the "Find" / "Hide" label on the ring's left soft key (the system keyboard is up). */
    var typing = false
        set(v) { field = v; invalidate() }

    /** Where the system keyboard's text goes (search in the ring, the backup password); null = no keyboard. */
    interface ImeTarget {
        fun onImeText(text: String)
        fun onImeDone()
    }
    private var ime: ImeTarget? = null
    private var imePassword = false
    private val imeBuf = StringBuilder()
    private var composeStart = -1

    /** Opens the system keyboard with [text] already typed. */
    fun showKeyboard(text: String, password: Boolean, target: ImeTarget) {
        ime = target; imePassword = password
        imeBuf.setLength(0); imeBuf.append(text); composeStart = -1
        isFocusable = true; isFocusableInTouchMode = true
        requestFocus()
        val imm = context.getSystemService(android.view.inputmethod.InputMethodManager::class.java)
        imm.restartInput(this)
        imm.showSoftInput(this, 0)
    }

    fun hideKeyboard() {
        if (ime == null) return
        ime = null
        imeBuf.setLength(0)
        context.getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(windowToken, 0)
    }

    /** The keyboard went away by itself (its own hide key, or Back). */
    fun keyboardClosed() { ime = null; imeBuf.setLength(0); typing = false }

    override fun onCheckIsTextEditor() = ime != null

    override fun onCreateInputConnection(out: android.view.inputmethod.EditorInfo): android.view.inputmethod.InputConnection? {
        if (ime == null) return null
        // No suggestions or autocorrect: each letter goes straight to the search.
        out.inputType = android.text.InputType.TYPE_CLASS_TEXT or
            if (imePassword) android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD else android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        out.imeOptions = (if (imePassword) android.view.inputmethod.EditorInfo.IME_ACTION_DONE else android.view.inputmethod.EditorInfo.IME_ACTION_GO) or
            android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI or android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN
        out.initialSelStart = imeBuf.length; out.initialSelEnd = imeBuf.length
        return object : android.view.inputmethod.BaseInputConnection(this, false) {
            override fun commitText(text: CharSequence, pos: Int): Boolean { replaceCompose(text, false); return true }
            override fun setComposingText(text: CharSequence, pos: Int): Boolean { replaceCompose(text, true); return true }
            override fun finishComposingText(): Boolean { composeStart = -1; return true }
            override fun deleteSurroundingText(before: Int, after: Int): Boolean {
                composeStart = -1
                imeBuf.setLength(imeBuf.length - before.coerceIn(0, imeBuf.length))
                ime?.onImeText(imeBuf.toString())
                return true
            }
            override fun sendKeyEvent(e: android.view.KeyEvent): Boolean {
                if (e.action == android.view.KeyEvent.ACTION_DOWN) when (e.keyCode) {
                    android.view.KeyEvent.KEYCODE_DEL -> deleteSurroundingText(1, 0)
                    android.view.KeyEvent.KEYCODE_ENTER -> ime?.onImeDone()
                    else -> e.unicodeChar.takeIf { it > 0 }?.let { commitText(it.toChar().toString(), 1) }
                }
                return true
            }
            override fun performEditorAction(action: Int): Boolean { ime?.onImeDone(); return true }
            override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence = imeBuf.takeLast(n.coerceAtLeast(0))
            override fun getTextAfterCursor(n: Int, flags: Int): CharSequence = ""
        }
    }

    private fun replaceCompose(t: CharSequence, composing: Boolean) {
        if (composeStart in 0..imeBuf.length) imeBuf.setLength(composeStart)
        composeStart = if (composing) imeBuf.length else -1
        imeBuf.append(t)
        ime?.onImeText(imeBuf.toString())
    }


    private class Hit(val r: RectF, val code: Int)
    private class RingHit(val x: Float, val y: Float, val radius: Float, val off: Float)
    /** Tap targets from the last frame, in base px. Later ones are on top. */
    private val hits = ArrayList<Hit>()
    private val ringHits = ArrayList<RingHit>()
    private var drawScale = 1f
    private var drawLeft = 0f
    private var drawTop = 0f
    private var dragAcc = 0f

    private fun addSoftHits(softTop: Float) {
        hits += Hit(RectF(0f, softTop, W / 3, H), android.view.KeyEvent.KEYCODE_MENU)
        hits += Hit(RectF(W / 3, softTop, W * 2 / 3, H), android.view.KeyEvent.KEYCODE_DPAD_CENTER)
        hits += Hit(RectF(W * 2 / 3, softTop, W, H), android.view.KeyEvent.KEYCODE_BACK)
    }

    private fun hitAt(e: android.view.MotionEvent): Hit? {
        val x = (e.x - drawLeft) / drawScale; val y = (e.y - drawTop) / drawScale
        return hits.lastOrNull { it.r.contains(x, y) }
    }

    private val gestures = android.view.GestureDetector(ctx, object : android.view.GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: android.view.MotionEvent): Boolean { dragAcc = 0f; return true }

        override fun onSingleTapUp(e: android.view.MotionEvent): Boolean {
            val x = (e.x - drawLeft) / drawScale; val y = (e.y - drawTop) / drawScale
            if (mode == Mode.MENU) {
                // Tap the middle item to open it, another item to turn the ring to it.
                ringHits.filter { (it.x - x) * (it.x - x) + (it.y - y) * (it.y - y) <= it.radius * it.radius }
                    .minByOrNull { abs(it.off) }?.let {
                        if (abs(it.off) < 0.5f) onTouchKey?.invoke(android.view.KeyEvent.KEYCODE_DPAD_CENTER, false)
                        else turn(Math.round(it.off))
                        return true
                    }
            }
            val h = hitAt(e) ?: return true
            when {
                h.code == HIT_PAGE -> onPage?.invoke(if (x < W / 2) -1 else 1)
                h.code >= HIT_ROW -> onRowTap?.invoke(h.code - HIT_ROW, x / W)
                h.code >= HIT_NOTIF -> onNotifTap?.invoke(h.code - HIT_NOTIF)
                else -> onTouchKey?.invoke(h.code, false)
            }
            return true
        }

        override fun onLongPress(e: android.view.MotionEvent) {
            val h = hitAt(e) ?: return
            if (h.code in android.view.KeyEvent.KEYCODE_1..android.view.KeyEvent.KEYCODE_9) {
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                onTouchKey?.invoke(h.code, true)
            }
        }

        override fun onScroll(e1: android.view.MotionEvent?, e2: android.view.MotionEvent, dx: Float, dy: Float): Boolean {
            if (mode != Mode.MENU) return false
            // Drag up = later apps. One step per item spacing (a row of 4 in grid menus).
            val step = if (theme.gridMenu) 60f else (d.ringR * Math.toRadians(d.ringStep.toDouble())).toFloat()
            dragAcc += dy / drawScale
            while (dragAcc >= step) { dragAcc -= step; navDown() }
            while (dragAcc <= -step) { dragAcc += step; navUp() }
            return true
        }

        override fun onFling(e1: android.view.MotionEvent?, e2: android.view.MotionEvent, vx: Float, vy: Float): Boolean {
            val vertical = abs(vy) > abs(vx) * 1.5f && abs(vy) > 600f
            // Swipe up on the home screen opens the app ring.
            if (mode == Mode.IDLE) {
                if (vertical && vy < 0) onTouchKey?.invoke(android.view.KeyEvent.KEYCODE_MENU, false)
                return true
            }
            // Settings: swipe up = next page, down = previous.
            if (mode == Mode.SETTINGS) {
                if (vertical && !settingsKeysPage) onPage?.invoke(if (vy < 0) 1 else -1)
                return true
            }
            if (theme.gridMenu) return false
            val steps = (-vy / drawScale / 500f).toInt().coerceIn(-15, 15)
            if (steps != 0) turn(steps)
            return true
        }
    })

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: android.view.MotionEvent): Boolean {
        if (!touch) return super.onTouchEvent(e)
        return gestures.onTouchEvent(e) || super.onTouchEvent(e)
    }

    override fun onDraw(c: Canvas) {
        theme.compact = d === Dims.COMPACT  // themes are shared and can be swapped, so set it every frame
        theme.tall = d.keypad
        theme.frameTime = SystemClock.uptimeMillis()
        theme.animate = mode != Mode.SETTINGS && motionAllowed()
        theme.onIdle = mode == Mode.IDLE
        val s = maxOf(1, minOf((width / W).toInt(), (height / H).toInt())).toFloat()
        hits.clear(); ringHits.clear()
        drawScale = s
        drawLeft = ((width - W * s) / 2).toInt().toFloat(); drawTop = ((height - H * s) / 2).toInt().toFloat()
        c.save()
        c.translate(drawLeft, drawTop)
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
        val pad = d.keypad && st.pad.isNotEmpty()
        val n = if (pad) 0 else st.dock.size.coerceAtMost(4)
        val listH = if (pad) 0f else theme.dockListHeight(n)
        val dockTop = when {
            pad -> softTop - 4 * PAD_ROW_H - 6
            listH > 0 -> softTop - listH
            else -> softTop - d.dockPad - d.dockLabelH - d.dockGap - DOCK_CIRCLE
        }
        if (live) addSoftHits(softTop)
        val moving = live && motionAllowed()
        theme.notifsShown = st.notifs.isNotEmpty()
        if (theme.customIdle) {
            theme.drawSoftKeys(c, RectF(0f, softTop, W, H), "Apps", if (st.notifFocus >= 0) "Open" else "Jump", if (st.notifFocus >= 0) "Back" else softLabel(st.rightKey))
            val anim = theme.drawIdleScreen(c, RectF(0f, STATUS_H, W, if (pad) dockTop else softTop), st, SystemClock.uptimeMillis(), moving)
            if (pad) drawKeypad(c, st.pad, dockTop, live)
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
        if (pad) drawKeypad(c, st.pad, dockTop, live)
        else if (listH > 0) theme.drawDockList(c, RectF(0f, dockTop, W, softTop), st.dock.take(n))
        else for (i in 0 until n) {
            val app = st.dock[i]
            val cx = x0 + i * pitch
            theme.drawAppCircle(c, cx, dockTop + DOCK_CIRCLE / 2, DOCK_CIRCLE, app, false)
            theme.drawAppLabel(c, cx, dockTop + DOCK_CIRCLE + d.dockGap, app.shortLabel)
        }

        if (st.notifs.isNotEmpty()) { drawNotifCentre(c, st, dockTop, live); return }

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

    /** The touch keypad: 4 rows of 3 app circles, each labelled with its key and app. */
    private fun drawKeypad(c: Canvas, keys: List<PadKey>, top: Float, live: Boolean) {
        for ((i, k) in keys.take(12).withIndex()) {
            val cx = W / 2 + (i % 3 - 1) * PAD_PITCH_X
            val rowTop = top + (i / 3) * PAD_ROW_H
            val cy = rowTop + PAD_CIRCLE / 2
            val app = k.app
            val label = k.label
            if (app != null) theme.drawAppCircle(c, cx, cy, PAD_CIRCLE, app, false)
            theme.drawAppLabel(c, cx, if (app != null) rowTop + PAD_CIRCLE + d.dockGap else cy - d.dockLabelH / 2, label)
            if (live) hits += Hit(RectF(cx - PAD_PITCH_X / 2, rowTop - 4, cx + PAD_PITCH_X / 2, rowTop + PAD_ROW_H - 4), k.code)
        }
    }

    /** Soft-key labels are short: long app names are cut to 8 characters with a dot. */
    private fun softLabel(s: String) = if (s.length > 9) s.take(8).trimEnd() + "." else s

    override fun onDetachedFromWindow() {
        removeCallbacks(sceneFrame)
        removeCallbacks(blinkFrame)
        super.onDetachedFromWindow()
    }

    /** Compact clock band at the top, notification list in the middle. */
    private fun drawNotifCentre(c: Canvas, st: IdleState, dockTop: Float, live: Boolean) {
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
            if (live) hits += Hit(RectF(panel.left, top, panel.right, top + rowH), HIT_NOTIF + idx)
        }
    }

    /** Settings rows at the top, live half-size preview of the idle screen below. */
    private fun drawSettings(c: Canvas) {
        val softTop = H - SOFT_H
        addSoftHits(softTop)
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
                hits += Hit(RectF(0f, top, W, top + step), HIT_ROW + i)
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
            hits += Hit(RectF(0f, top, W, top + rowH + 2), HIT_ROW + i)
            top += rowH + 2
        }
        top = STATUS_H + 8 + SETTINGS_PER_PAGE * (rowH + 2)
        if (pages > 1) {
            val label = "Page ${first / SETTINGS_PER_PAGE + 1}/$pages"
            // Touch: arrows to tap (left half = previous page, right half = next).
            theme.drawHint(c, W / 2, top + 7, if (touch) "<   $label   >" else label)
            hits += Hit(RectF(0f, top - 6, W, top + 22), HIT_PAGE)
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
        val ph = if (d.keypad) softTop - 12 - ptop else minOf(H / 2, softTop - 12 - ptop)
        val pw = Math.round(ph * W / H).toFloat()
        val left = Math.round((W - pw) / 2).toFloat()
        theme.drawPreviewFrame(c, RectF(left - 2, ptop - 2, left + pw + 2, ptop + ph + 2))
        c.drawBitmap(bmp, null, RectF(left, ptop, left + pw, ptop + ph), previewPaint)
    }

    private fun drawMenu(c: Canvas) {
        val softTop = H - SOFT_H
        addSoftHits(softTop)
        theme.drawSoftKeys(c, RectF(0f, softTop, W, H), if (touch) (if (typing) "Hide" else "Find") else "", if (picking) "Pick" else "Open", "Back")
        val areaBottom = softTop
        val shift = 0f

        theme.drawMenuBackground(c, RectF(0f, STATUS_H, W, softTop))
        val n = ringApps.size
        if (n == 0) {
            theme.drawHint(c, W / 2, (STATUS_H + softTop) / 2, "No apps")
            return
        }

        if (theme.customMenu) {
            val app = ringApps[selected]
            theme.drawMenuScreen(c, RectF(0f, STATUS_H, W, areaBottom), ringApps, selected, when {
                search.isNotEmpty() -> "Find $search"
                picking -> app.note ?: touchWords("Press OK to pick!")
                else -> touchWords(app.tagline)
            })
            return
        }

        // Ring: up to 7 items, i.e. offsets -3..3 around the animated position.
        // With fewer apps, show each once.
        val base = floor(ringPos).toInt()
        val frac = ringPos - base
        val full = (d.ringReach * 2).toInt()   // items shown when there are enough apps (7, or 11 on tall screens)
        val reach = d.ringReach
        // Fewer apps than the ring holds: show each one once, offsets lo..hi around the selection
        // (2 apps: the selected one and the next below it).
        val lo = -((n - 1) / 2)
        val hi = n - 1 + lo
        data class Item(val app: AppEntry, val off: Float)
        val items = ArrayList<Item>()
        val kMax = d.ringReach.toInt() + 2
        for (k in -kMax..kMax) {
            val off = k - frac
            if (abs(off) > reach) continue
            if (n < full && (off < lo - 0.5f || off >= hi + 0.5f)) continue
            items += Item(ringApps[Math.floorMod(base + k, n)], off)
        }
        // Far items first so the selected one sits on top.
        items.sortByDescending { abs(it.off) }
        c.save()
        c.clipRect(0f, STATUS_H, W, areaBottom)
        for (it in items) {
            val a = Math.toRadians((it.off * d.ringStep).toDouble())
            val x = RING_CX + RING_R * cos(a).toFloat()
            val y = RING_CY + shift + RING_R * sin(a).toFloat()
            val t = abs(it.off).coerceAtMost(1f)
            val d = (RING_BIG + (RING_SMALL - RING_BIG) * t).roundToInt().toFloat()
            theme.drawAppCircle(c, x.roundToInt().toFloat(), y.roundToInt().toFloat(), d, it.app, abs(it.off) < 0.5f)
            if (y < areaBottom) ringHits += RingHit(x, y, d / 2 + 6, it.off)
        }
        c.restore()

        val app = ringApps[selected]
        theme.drawTitlePill(c, PANEL_LEFT, STATUS_H + d.titleTop + shift, W - PANEL_LEFT - 8, app.label)
        val panel = RectF(PANEL_LEFT, STATUS_H + d.panelTop + shift, PANEL_LEFT + PANEL_W, STATUS_H + d.panelTop + d.panelH + shift)
        theme.drawArtPanel(c, panel, app)
        hits += Hit(RectF(panel.left, STATUS_H + d.titleTop + shift, panel.right, panel.bottom), android.view.KeyEvent.KEYCODE_DPAD_CENTER)
        theme.drawMenuHint(c, W - d.menuHintRight, areaBottom - d.menuHintUp, when {
            search.isNotEmpty() -> "Find $search"
            picking -> app.note ?: touchWords("Press OK to pick!")
            else -> touchWords(app.tagline)
        })
    }

    /** On touch screens "Press OK to ..." reads "Tap to ...". */
    private fun touchWords(s: String) = if (touch) s.replace("Press OK to", "Tap to") else s
}
