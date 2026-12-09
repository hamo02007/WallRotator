package com.m7md.wallrotator.clock

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface

/** A tiny typesetting engine: fractions, powers, roots, big operators, brackets and matrices. */
sealed class M {
    var w = 0f
    var asc = 0f
    var desc = 0f
}

class MText(val s: String, val italic: Boolean = false) : M()
class MRow(val items: List<M>) : M()
class MFrac(val num: M, val den: M) : M()
class MSup(val base: M, val sup: M) : M()
class MSqrt(val inner: M, val index: String? = null) : M()
class MParen(val inner: M, val open: Char = '(', val close: Char = ')') : M()
class MBigOp(val symbol: String, val lower: M?, val upper: M?, val limitsRight: Boolean = false) : M()
class MMatrix(val rows: List<List<M>>) : M()
class MAbs(val inner: M) : M()

/** Builders to keep the formula definitions short. */
object Mx {
    fun t(s: String) = MText(s)
    fun i(s: String) = MText(s, italic = true)
    fun row(vararg items: M) = MRow(items.toList())
    fun frac(a: M, b: M) = MFrac(a, b)
    fun frac(a: String, b: String) = MFrac(MText(a), MText(b))
    fun pow(base: M, exp: M) = MSup(base, exp)
    fun pow(base: String, exp: String) = MSup(MText(base), MText(exp))
    fun sqrt(inner: M, index: String? = null) = MSqrt(inner, index)
    fun sqrt(s: String, index: String? = null) = MSqrt(MText(s), index)
    fun par(inner: M) = MParen(inner)
    fun sum(lo: String?, hi: String?) = MBigOp("Σ", lo?.let { MText(it) }, hi?.let { MText(it) })
    fun prod(lo: String?, hi: String?) = MBigOp("Π", lo?.let { MText(it) }, hi?.let { MText(it) })
    fun union(lo: String?, hi: String?) = MBigOp("∪", lo?.let { MText(it) }, hi?.let { MText(it) })
    fun integral(lo: String?, hi: String?) = MBigOp("∫", lo?.let { MText(it) }, hi?.let { MText(it) }, limitsRight = true)
    fun matrix(vararg rows: List<String>) = MMatrix(rows.map { r -> r.map { MText(it) } })
    fun abs(inner: M) = MAbs(inner)
}

class MathFormula(private val p: ClockPainter) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { textAlign = Paint.Align.LEFT }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val rf = RectF()
    var typeface: Typeface = Fonts.serif
    var italicTypeface: Typeface = Fonts.serifItalic

    /** Draws [m] centered on (cx, cy); shrinks it to fit [maxW]. */
    fun drawCentered(c: Canvas, m: M, cx: Float, cy: Float, size: Float, maxW: Float, color: Int) {
        measure(m, size)
        val k = if (m.w > maxW && m.w > 0f) maxW / m.w else 1f
        c.save()
        c.translate(cx, cy)
        c.scale(k, k)
        val baseline = (m.asc - m.desc) / 2f
        paint.color = color
        line.color = color
        draw(c, m, -m.w / 2f, baseline, size)
        c.restore()
    }

    private fun font(m: MText): Typeface = if (m.italic) italicTypeface else typeface

    private fun measure(m: M, size: Float) {
        when (m) {
            is MText -> {
                paint.typeface = font(m)
                paint.textSize = size
                m.w = paint.measureText(m.s)
                m.asc = size * 0.72f
                m.desc = size * 0.2f
            }
            is MRow -> {
                var w = 0f
                var asc = 0f
                var desc = 0f
                for (it in m.items) {
                    measure(it, size)
                    w += it.w + size * 0.05f
                    asc = maxOf(asc, it.asc)
                    desc = maxOf(desc, it.desc)
                }
                m.w = (w - size * 0.05f).coerceAtLeast(0f)
                m.asc = asc
                m.desc = desc
            }
            is MFrac -> {
                val s = size * 0.82f
                measure(m.num, s)
                measure(m.den, s)
                val axis = size * 0.3f
                val gap = size * 0.12f
                m.w = maxOf(m.num.w, m.den.w) + size * 0.25f
                m.asc = axis + gap + m.num.desc + m.num.asc
                m.desc = -axis + gap + m.den.asc + m.den.desc
            }
            is MSup -> {
                measure(m.base, size)
                measure(m.sup, size * 0.6f)
                m.w = m.base.w + m.sup.w + size * 0.04f
                m.asc = maxOf(m.base.asc, m.base.asc * 0.55f + m.sup.asc + m.sup.desc)
                m.desc = m.base.desc
            }
            is MSqrt -> {
                measure(m.inner, size)
                m.w = m.inner.w + size * 0.62f
                m.asc = m.inner.asc + size * 0.18f
                m.desc = m.inner.desc + size * 0.05f
            }
            is MParen -> {
                measure(m.inner, size)
                m.w = m.inner.w + size * 0.55f
                m.asc = m.inner.asc + size * 0.06f
                m.desc = m.inner.desc + size * 0.06f
            }
            is MAbs -> {
                measure(m.inner, size)
                m.w = m.inner.w + size * 0.45f
                m.asc = m.inner.asc + size * 0.06f
                m.desc = m.inner.desc + size * 0.06f
            }
            is MBigOp -> {
                val big = size * 1.5f
                paint.typeface = typeface
                paint.textSize = big
                val symW = paint.measureText(m.symbol)
                m.lower?.let { measure(it, size * 0.5f) }
                m.upper?.let { measure(it, size * 0.5f) }
                val lw = m.lower?.w ?: 0f
                val uw = m.upper?.w ?: 0f
                if (m.limitsRight) {
                    m.w = symW + maxOf(lw, uw) + size * 0.1f
                    m.asc = big * 0.78f
                    m.desc = big * 0.3f
                } else {
                    m.w = maxOf(symW, lw, uw)
                    m.asc = big * 0.62f + (m.upper?.let { it.asc + it.desc + size * 0.05f } ?: 0f)
                    m.desc = big * 0.12f + (m.lower?.let { it.asc + it.desc + size * 0.05f } ?: 0f)
                }
            }
            is MMatrix -> {
                val s = size * 0.85f
                var maxCell = 0f
                for (r in m.rows) for (cell in r) {
                    measure(cell, s)
                    maxCell = maxOf(maxCell, cell.w)
                }
                val cols = m.rows.maxOfOrNull { it.size } ?: 1
                val rowH = s * 1.05f
                m.w = cols * (maxCell + s * 0.45f) + size * 0.5f
                val h = m.rows.size * rowH
                m.asc = h / 2f + size * 0.3f
                m.desc = h / 2f - size * 0.3f + size * 0.12f
            }
        }
    }

    private fun draw(c: Canvas, m: M, x: Float, base: Float, size: Float) {
        when (m) {
            is MText -> {
                paint.typeface = font(m)
                paint.textSize = size
                c.drawText(m.s, x, base, paint)
            }
            is MRow -> {
                var cx = x
                for (it in m.items) {
                    draw(c, it, cx, base, size)
                    cx += it.w + size * 0.05f
                }
            }
            is MFrac -> {
                val s = size * 0.82f
                val axis = base - size * 0.3f
                val gap = size * 0.12f
                line.strokeWidth = size * 0.06f
                c.drawLine(x + size * 0.05f, axis, x + m.w - size * 0.05f, axis, line)
                draw(c, m.num, x + (m.w - m.num.w) / 2f, axis - gap - m.num.desc, s)
                draw(c, m.den, x + (m.w - m.den.w) / 2f, axis + gap + m.den.asc, s)
            }
            is MSup -> {
                draw(c, m.base, x, base, size)
                draw(c, m.sup, x + m.base.w + size * 0.04f, base - m.base.asc * 0.55f - m.sup.desc, size * 0.6f)
            }
            is MSqrt -> {
                val top = base - m.asc + size * 0.04f
                val bottom = base + m.desc
                val x0 = x + size * 0.05f
                line.strokeWidth = size * 0.065f
                val path = p.path
                path.reset()
                path.moveTo(x0, base - size * 0.25f)
                path.lineTo(x0 + size * 0.14f, base - size * 0.32f)
                path.lineTo(x0 + size * 0.3f, bottom)
                path.lineTo(x0 + size * 0.5f, top)
                path.lineTo(x + m.w, top)
                c.drawPath(path, line)
                m.index?.let {
                    paint.typeface = typeface
                    paint.textSize = size * 0.45f
                    c.drawText(it, x0 - size * 0.05f, base - size * 0.42f, paint)
                }
                draw(c, m.inner, x + size * 0.58f, base, size)
            }
            is MParen -> {
                val top = base - m.asc
                val bottom = base + m.desc
                line.strokeWidth = size * 0.06f
                rf.set(x + size * 0.05f, top, x + size * 0.45f, bottom)
                c.drawArc(rf, 120f, 120f, false, line)
                rf.set(x + m.w - size * 0.45f, top, x + m.w - size * 0.05f, bottom)
                c.drawArc(rf, -60f, 120f, false, line)
                draw(c, m.inner, x + size * 0.27f, base, size)
            }
            is MAbs -> {
                val top = base - m.asc
                val bottom = base + m.desc
                line.strokeWidth = size * 0.06f
                c.drawLine(x + size * 0.1f, top, x + size * 0.1f, bottom, line)
                c.drawLine(x + m.w - size * 0.1f, top, x + m.w - size * 0.1f, bottom, line)
                draw(c, m.inner, x + size * 0.22f, base, size)
            }
            is MBigOp -> {
                val big = size * 1.5f
                paint.typeface = typeface
                paint.textSize = big
                val symW = paint.measureText(m.symbol)
                if (m.limitsRight) {
                    c.drawText(m.symbol, x, base + big * 0.22f, paint)
                    m.upper?.let { draw(c, it, x + symW, base - big * 0.48f, size * 0.5f) }
                    m.lower?.let { draw(c, it, x + symW * 0.7f, base + big * 0.28f, size * 0.5f) }
                } else {
                    c.drawText(m.symbol, x + (m.w - symW) / 2f, base + big * 0.1f, paint)
                    m.upper?.let { draw(c, it, x + (m.w - it.w) / 2f, base - big * 0.62f - it.desc - size * 0.04f, size * 0.5f) }
                    m.lower?.let { draw(c, it, x + (m.w - it.w) / 2f, base + big * 0.12f + it.asc + size * 0.04f, size * 0.5f) }
                }
            }
            is MMatrix -> {
                val s = size * 0.85f
                val rowH = s * 1.05f
                val top = base - m.asc
                val bottom = base + m.desc
                line.strokeWidth = size * 0.06f
                val bw = size * 0.12f
                c.drawLine(x + size * 0.1f, top, x + size * 0.1f, bottom, line)
                c.drawLine(x + size * 0.1f, top, x + size * 0.1f + bw, top, line)
                c.drawLine(x + size * 0.1f, bottom, x + size * 0.1f + bw, bottom, line)
                c.drawLine(x + m.w - size * 0.1f, top, x + m.w - size * 0.1f, bottom, line)
                c.drawLine(x + m.w - size * 0.1f, top, x + m.w - size * 0.1f - bw, top, line)
                c.drawLine(x + m.w - size * 0.1f, bottom, x + m.w - size * 0.1f - bw, bottom, line)
                val cols = m.rows.maxOfOrNull { it.size } ?: 1
                val cellW = (m.w - size * 0.5f) / cols
                m.rows.forEachIndexed { ri, r ->
                    val rb = top + size * 0.1f + rowH * (ri + 1) - s * 0.25f
                    r.forEachIndexed { ci, cell ->
                        draw(c, cell, x + size * 0.25f + ci * cellW + (cellW - cell.w) / 2f, rb, s)
                    }
                }
            }
        }
    }
}
