package com.m7md.wallrotator.clock

import android.graphics.Canvas

/** Classic LCD 7-segment digits (with optional "ghost" segments like real watch LCDs). */
class SevenSegment(private val p: ClockPainter) {

    // bit order: a(top) b(top-right) c(bottom-right) d(bottom) e(bottom-left) f(top-left) g(middle)
    private val map = intArrayOf(0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F)

    private fun digitWidth(h: Float) = h * 0.54f
    private fun gap(h: Float) = h * 0.13f
    private fun colonWidth(h: Float) = h * 0.22f

    fun width(s: String, h: Float): Float {
        var w = 0f
        for (ch in s) {
            w += when (ch) {
                ':' -> colonWidth(h)
                ' ' -> digitWidth(h) * 0.5f
                else -> digitWidth(h)
            } + gap(h)
        }
        return (w - gap(h)).coerceAtLeast(0f)
    }

    /** Draws [s] centered on (cx, cy) with digit height [h]. */
    fun draw(
        c: Canvas, s: String, cx: Float, cy: Float, h: Float, color: Int,
        ghost: Int = 0, slant: Float = 0.1f, weight: Float = 0.13f,
    ) {
        val total = width(s, h)
        c.save()
        c.translate(slant * cy, 0f)
        c.skew(-slant, 0f)
        var x = cx - total / 2f
        val top = cy - h / 2f
        for (ch in s) {
            when {
                ch == ':' -> {
                    val r = h * weight * 0.55f
                    p.disc(c, r, color, x + colonWidth(h) / 2f, top + h * 0.3f)
                    p.disc(c, r, color, x + colonWidth(h) / 2f, top + h * 0.7f)
                    x += colonWidth(h) + gap(h)
                }
                ch == ' ' -> x += digitWidth(h) * 0.5f + gap(h)
                ch == '-' -> {
                    drawDigit(c, 0x40, x, top, h, color, ghost, weight)
                    x += digitWidth(h) + gap(h)
                }
                ch in '0'..'9' -> {
                    drawDigit(c, map[ch - '0'], x, top, h, color, ghost, weight)
                    x += digitWidth(h) + gap(h)
                }
                else -> x += digitWidth(h) + gap(h)
            }
        }
        c.restore()
    }

    private fun drawDigit(c: Canvas, mask: Int, x: Float, top: Float, h: Float, color: Int, ghost: Int, weight: Float) {
        val w = digitWidth(h)
        val t = h * weight
        val mid = top + h / 2f
        for (i in 0 until 7) {
            val on = (mask shr i) and 1 == 1
            val col = if (on) color else ghost
            if (col == 0) continue
            p.fill.shader = null
            p.fill.color = col
            p.path.reset()
            when (i) {
                0 -> hSeg(x, x + w, top + t / 2f, t)
                1 -> vSeg(x + w - t / 2f, top, mid, t)
                2 -> vSeg(x + w - t / 2f, mid, top + h, t)
                3 -> hSeg(x, x + w, top + h - t / 2f, t)
                4 -> vSeg(x + t / 2f, mid, top + h, t)
                5 -> vSeg(x + t / 2f, top, mid, t)
                else -> hSeg(x, x + w, mid, t)
            }
            c.drawPath(p.path, p.fill)
        }
    }

    private fun hSeg(x0: Float, x1: Float, y: Float, t: Float) {
        val inset = t * 0.6f
        val half = t / 2f
        p.path.moveTo(x0 + inset - half, y)
        p.path.lineTo(x0 + inset, y - half)
        p.path.lineTo(x1 - inset, y - half)
        p.path.lineTo(x1 - inset + half, y)
        p.path.lineTo(x1 - inset, y + half)
        p.path.lineTo(x0 + inset, y + half)
        p.path.close()
    }

    private fun vSeg(x: Float, y0: Float, y1: Float, t: Float) {
        val inset = t * 0.6f
        val half = t / 2f
        p.path.moveTo(x, y0 + inset - half)
        p.path.lineTo(x + half, y0 + inset)
        p.path.lineTo(x + half, y1 - inset)
        p.path.lineTo(x, y1 - inset + half)
        p.path.lineTo(x - half, y1 - inset)
        p.path.lineTo(x - half, y0 + inset)
        p.path.close()
    }
}
