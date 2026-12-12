package com.tt990.launcher.theme

import android.graphics.Canvas
import android.graphics.RectF
import com.tt990.launcher.data.AppEntry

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

    /** [icons] are 7x7 status glyphs (ringer, Wi-Fi, Bluetooth, charging) shown after the logo. */
    fun drawStatusStrip(c: Canvas, r: RectF, carrier: String, dateTime: String, icons: List<PixelIcon>)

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

    /** A round app button with its icon, centred on (cx, cy). */
    fun drawAppCircle(c: Canvas, cx: Float, cy: Float, diameter: Float, app: AppEntry, selected: Boolean)

    fun drawAppLabel(c: Canvas, cx: Float, top: Float, text: String)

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
