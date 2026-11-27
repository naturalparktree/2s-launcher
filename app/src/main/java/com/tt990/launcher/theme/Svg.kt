package com.tt990.launcher.theme

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.atan2
import kotlin.math.sqrt

/** Parses SVG path data (M L H V C S A Z, absolute and relative) into an android Path. */
object Svg {
    private val TOKEN = Regex("[A-Za-z]|-?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE]-?\\d+)?")

    fun parse(d: String): Path {
        val p = Path()
        val t = TOKEN.findAll(d).map { it.value }.toList()
        var i = 0
        var x = 0f; var y = 0f; var sx = 0f; var sy = 0f
        var cx2 = 0f; var cy2 = 0f   // last cubic control point, for S
        var cmd = ' '; var prev = ' '
        fun n() = t[i++].toFloat()
        while (i < t.size) {
            if (t[i][0].isLetter()) cmd = t[i++][0]
            else if (cmd == 'M') cmd = 'L' else if (cmd == 'm') cmd = 'l'
            else if (cmd == 'Z' || cmd == 'z' || cmd == ' ') { i++; continue }
            val rel = cmd.isLowerCase()
            val ox = if (rel) x else 0f
            val oy = if (rel) y else 0f
            when (cmd.uppercaseChar()) {
                'M' -> { x = ox + n(); y = oy + n(); p.moveTo(x, y); sx = x; sy = y }
                'L' -> { x = ox + n(); y = oy + n(); p.lineTo(x, y) }
                'H' -> { x = ox + n(); p.lineTo(x, y) }
                'V' -> { y = oy + n(); p.lineTo(x, y) }
                'C' -> {
                    val x1 = ox + n(); val y1 = oy + n()
                    cx2 = ox + n(); cy2 = oy + n()
                    x = ox + n(); y = oy + n()
                    p.cubicTo(x1, y1, cx2, cy2, x, y)
                }
                'S' -> {
                    val smooth = prev.uppercaseChar() == 'C' || prev.uppercaseChar() == 'S'
                    val x1 = if (smooth) 2 * x - cx2 else x
                    val y1 = if (smooth) 2 * y - cy2 else y
                    cx2 = ox + n(); cy2 = oy + n()
                    x = ox + n(); y = oy + n()
                    p.cubicTo(x1, y1, cx2, cy2, x, y)
                }
                'A' -> {
                    val rx = n(); val ry = n(); n()
                    val large = n() != 0f; val sweep = n() != 0f
                    val ex = ox + n(); val ey = oy + n()
                    arc(p, x, y, rx, ry, large, sweep, ex, ey)
                    x = ex; y = ey
                }
                'Z' -> { p.close(); x = sx; y = sy }
                else -> i++
            }
            prev = cmd
        }
        return p
    }

    /** Endpoint arc (no rotation) converted to centre form and drawn with arcTo. */
    private fun arc(p: Path, x1: Float, y1: Float, rx0: Float, ry0: Float, large: Boolean, sweep: Boolean, x2: Float, y2: Float) {
        if (rx0 == 0f || ry0 == 0f) { p.lineTo(x2, y2); return }
        var rx = kotlin.math.abs(rx0); var ry = kotlin.math.abs(ry0)
        val dx = (x1 - x2) / 2; val dy = (y1 - y2) / 2
        val lambda = dx * dx / (rx * rx) + dy * dy / (ry * ry)
        if (lambda > 1) { val s = sqrt(lambda); rx *= s; ry *= s }
        val num = rx * rx * ry * ry - rx * rx * dy * dy - ry * ry * dx * dx
        val den = rx * rx * dy * dy + ry * ry * dx * dx
        var coef = if (den == 0f) 0f else sqrt((num / den).coerceAtLeast(0f))
        if (large == sweep) coef = -coef
        val cxp = coef * rx * dy / ry
        val cyp = -coef * ry * dx / rx
        val cx = cxp + (x1 + x2) / 2
        val cy = cyp + (y1 + y2) / 2
        val a1 = Math.toDegrees(atan2(((dy - cyp) / ry).toDouble(), ((dx - cxp) / rx).toDouble()))
        val a2 = Math.toDegrees(atan2(((-dy - cyp) / ry).toDouble(), ((-dx - cxp) / rx).toDouble()))
        var sweepDeg = a2 - a1
        if (!sweep && sweepDeg > 0) sweepDeg -= 360
        if (sweep && sweepDeg < 0) sweepDeg += 360
        p.arcTo(RectF(cx - rx, cy - ry, cx + rx, cy + ry), a1.toFloat(), sweepDeg.toFloat(), false)
    }
}
