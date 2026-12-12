package com.tt990.launcher.theme

import android.graphics.Canvas
import android.graphics.RectF
import com.tt990.launcher.data.AppEntry
import com.tt990.launcher.ui.IdleState

/**
 * How the carousel layout looks. The layout (CarouselView) decides where things go,
 * in base pixels on a 320x480 screen; a theme decides how each piece is drawn.
 * 2b Pixel and 2c Vintage LCD are two implementations of this.
 */
interface CarouselTheme {
    /**
     * True on small screens (TT290, 240x320 base): the layout passes smaller rects and the theme
     * picks smaller fonts and pixel scales. False on the TT990 (320x480 base).
     */
    var compact: Boolean

    /** True on tall touch screens (Pixel): the idle apps are a 3x4 keypad with wider labels ("1 Contacts"). */
    var tall: Boolean

    // ---- animation (set by the layout every frame) ----

    /** Frame time (uptime ms) for animations. */
    var frameTime: Long

    /** True when things may move: Settings > Animations on, system animations on, screen on, not settings. */
    var animate: Boolean

    /** True while the idle screen is drawn (false in the menu and settings). */
    var onIdle: Boolean

    /** True when the idle screen lists notifications (scenery should keep clear of the panel). */
    var notifsShown: Boolean

    /**
     * Blink period (ms) for blinking parts such as cursors or attract text; 0 = none. The layout redraws
     * at each toggle on idle and in the menu (only while [animate]).
     */
    val blinkMs: Long get() = 0

    /** Whole-screen background (behind everything). */
    fun drawBackground(c: Canvas, r: RectF)

    /** Overlay drawn last over the whole screen (e.g. LCD pixel grid). Optional. */
    fun drawOverlay(c: Canvas, r: RectF) {}

    /**
     * Idle-screen scenery, drawn after the background and before the dock and clock (e.g. the
     * Christmas sky, ground, trees and presents). [r] is the content area, [groundTop] the line
     * just above the dock. [timeMs] drives animation; when [moving] is false, draw a still frame.
     * Returns true if the scene is animated and wants another frame. Optional.
     */
    fun drawIdleScene(c: Canvas, r: RectF, groundTop: Float, timeMs: Long, moving: Boolean): Boolean = false

    /** False hides the hint line under the idle clock card (e.g. when scenery sits there). */
    val showIdleHint: Boolean get() = true

    /**
     * True puts the idle hint in a full-width box just above the dock (Handheld Green's dialog box);
     * the clock is then centred in the space above it. [drawHint] gets the box centre.
     */
    val idleHintAboveDock: Boolean get() = false

    /**
     * True: the theme draws the whole idle content itself ([drawIdleScreen]) instead of the carousel
     * idle (dock, clock card, notification list). Pocket Pet.
     */
    val customIdle: Boolean get() = false

    /** Draws the idle content in [r] (between strip and soft keys). Returns true if animated. */
    fun drawIdleScreen(c: Canvas, r: RectF, st: IdleState, timeMs: Long, moving: Boolean): Boolean = false

    /** True: the theme draws the menu itself ([drawMenuScreen]) instead of the ring. */
    val customMenu: Boolean get() = false

    /** True: the menu is a grid of 4 per row (left/right step one app, up/down step 4). */
    val gridMenu: Boolean get() = false

    /** Draws the menu in [r]: [apps] with [selected] picked; [hint] is the tagline or search text. */
    fun drawMenuScreen(c: Canvas, r: RectF, apps: List<AppEntry>, selected: Int, hint: String) {}

    /** Space the idle scene keeps at the top of the content area (e.g. Teletext's HOME banner). */
    val idleTopInset: Float get() = 0f

    /** [icons] are 7x7 status glyphs (ringer, Wi-Fi, Bluetooth, charging) shown after the logo. */
    fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>)

    /** Optional game-style HUD drawn in place of the status strip. Return false to use [drawStatusStrip]. */
    fun drawHud(c: Canvas, r: RectF, hud: Hud): Boolean = false

    fun drawSoftKeys(c: Canvas, r: RectF, left: String, center: String, right: String)

    /** Width of the clock card for this text, at most [maxWidth]. Height is fixed by the layout. */
    fun clockCardWidth(time: String, weekday: String, maxWidth: Float): Float

    fun drawClockCard(c: Canvas, r: RectF, time: String, weekday: String)

    /**
     * Nokia-style side bars. Five bars, 6px tall with 3px gaps, then a 7x7 glyph at 2x.
     * Signal (left) bars get shorter going down; battery (right) bars get longer going down.
     * [filled] counts from the longest bar.
     */
    fun drawSideBars(c: Canvas, x: Float, top: Float, filled: Int, rightSide: Boolean, glyph: PixelIcon)

    fun drawHint(c: Canvas, cx: Float, cy: Float, text: String)

    /** The idle hint when [idleHintAboveDock] is set (a box above the dock). */
    fun drawIdleHintBox(c: Canvas, cx: Float, cy: Float, text: String) = drawHint(c, cx, cy, text)

    /** A round app button with its icon, centred on (cx, cy). */
    fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean)

    fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String)

    /** Optional: height of the idle apps drawn as a list ([drawDockList]) for [n] apps; 0 = circles. */
    fun dockListHeight(n: Int): Float = 0f

    /** The idle apps as a list in [r] (the area above the soft keys), when [dockListHeight] > 0. */
    fun drawDockList(c: Canvas, r: RectF, apps: List<AppEntry>) {}

    // ---- notification centre (idle) ----

    /** Compact clock: time and weekday side by side, used when notifications are shown. */
    fun drawClockBand(c: Canvas, r: RectF, time: String, weekday: String)

    /** Panel behind the notification rows, with a scrollbar when not all rows fit. */
    fun drawNotifPanel(c: Canvas, r: RectF, first: Int, visible: Int, total: Int)

    /** One notification row: app circle, title, text and time. */
    fun drawNotifRow(c: Canvas, r: RectF, app: AppEntry?, title: String, text: String, time: String, selected: Boolean)

    // ---- feedback & settings ----

    /** Short-lived label (e.g. the new palette name), centred on (cx, cy). */
    fun drawFlash(c: Canvas, cx: Float, cy: Float, text: String)

    /** One settings row: label on the left, "< value >" on the right. */
    fun drawSettingRow(c: Canvas, r: RectF, label: String, value: String, selected: Boolean)

    /** Frame around the live preview; [r] is the outer edge, the preview sits 2px inside. */
    fun drawPreviewFrame(c: Canvas, r: RectF)

    // ---- menu ----

    /** Background of the menu's content area (between strip and soft keys). Optional. */
    fun drawMenuBackground(c: Canvas, r: RectF) {}

    /** Rounded title pill with the selected app's name; left edge at [left], at most [maxWidth]. */
    fun drawTitlePill(c: Canvas, left: Float, top: Float, maxWidth: Float, text: String)

    /** Large panel showing the selected app's icon as big pixel art. */
    fun drawArtPanel(c: Canvas, r: RectF, app: AppEntry)

    /** Hint text with a small keypad glyph, right-aligned at [right], centred on [cy]. */
    fun drawMenuHint(c: Canvas, right: Float, cy: Float, text: String)
}

/**
 * Data for [CarouselTheme.drawHud]. [date] is short ("Sat 12"); [icons] as for the status strip;
 * [page] is 100 on idle, 200 in the menu, 300 in settings; [pos] is the ring position ("4/9") in the menu.
 */
data class Hud(
    val date: String, val dateTime: String, val unread: Int, val batteryBars: Int, val icons: List<PixelIcon>,
    val time: String = "", val page: Int = 100, val pos: String = "",
)
