package com.m7md.wallrotator.clock

import android.graphics.Canvas
import android.graphics.Paint

/** Draws the decorative hand shapes. Every hand points up (−y) before rotation. */
class HandPainter(private val p: ClockPainter) {

    fun draw(c: Canvas, style: HandStyle, angle: Float, len: Float, w: Float, color: Int, outline: Int = 0) {
        c.save()
        c.rotate(angle)
        p.fill.shader = null
        p.fill.color = color
        p.stroke.shader = null
        p.stroke.color = color
        p.fill.setShadowLayer(w * 0.5f, 0f, w * 0.2f, 0x55000000)
        val path = p.path
        path.reset()
        val tail = len * 0.14f
        when (style) {
            HandStyle.AUTO, HandStyle.BATON -> {
                p.rect.set(-w / 2f, -len, w / 2f, tail)
                path.addRoundRect(p.rect, w / 2f, w / 2f, android.graphics.Path.Direction.CW)
                c.drawPath(path, p.fill)
            }
            HandStyle.DAUPHINE -> {
                path.moveTo(0f, -len)
                path.lineTo(w * 0.75f, -len * 0.08f)
                path.lineTo(0f, tail)
                path.lineTo(-w * 0.75f, -len * 0.08f)
                path.close()
                c.drawPath(path, p.fill)
            }
            HandStyle.SWORD -> {
                swordPath(len, w, tail)
                c.drawPath(path, p.fill)
            }
            HandStyle.SKELETON -> {
                swordPath(len, w, tail)
                p.stroke.strokeWidth = w * 0.22f
                p.stroke.strokeJoin = Paint.Join.MITER
                c.drawPath(path, p.stroke)
                p.stroke.strokeJoin = Paint.Join.ROUND
                path.reset()
                path.moveTo(0f, -len)
                path.lineTo(w * 0.55f, -len * 0.82f)
                path.lineTo(-w * 0.55f, -len * 0.82f)
                path.close()
                c.drawPath(path, p.fill)
            }
            HandStyle.ARROW -> {
                p.rect.set(-w * 0.22f, -len * 0.78f, w * 0.22f, tail)
                c.drawRect(p.rect, p.fill)
                path.moveTo(0f, -len)
                path.lineTo(w * 0.75f, -len * 0.74f)
                path.lineTo(-w * 0.75f, -len * 0.74f)
                path.close()
                c.drawPath(path, p.fill)
            }
            HandStyle.LEAF -> {
                path.moveTo(0f, -len)
                path.quadTo(w * 1.1f, -len * 0.45f, 0f, tail)
                path.quadTo(-w * 1.1f, -len * 0.45f, 0f, -len)
                path.close()
                c.drawPath(path, p.fill)
            }
            HandStyle.LOLLIPOP -> {
                thinShaft(c, len, w, tail)
                p.stroke.strokeWidth = w * 0.3f
                c.drawCircle(0f, -len * 0.74f, w * 0.85f, p.stroke)
            }
            HandStyle.BREGUET -> {
                thinShaft(c, len * 0.6f, w, tail)
                p.stroke.strokeWidth = w * 0.3f
                c.drawCircle(0f, -len * 0.7f, w * 0.75f, p.stroke)
                p.stroke.strokeWidth = w * 0.22f
                c.drawLine(0f, -len * 0.7f - w * 0.75f, 0f, -len * 0.95f, p.stroke)
                path.moveTo(0f, -len)
                path.lineTo(w * 0.28f, -len * 0.9f)
                path.lineTo(-w * 0.28f, -len * 0.9f)
                path.close()
                c.drawPath(path, p.fill)
            }
            HandStyle.SPADE -> {
                thinShaft(c, len * 0.62f, w, tail)
                val y = -len * 0.72f
                path.moveTo(0f, y - w * 1.7f)
                path.cubicTo(w * 1.9f, y - w * 0.3f, w * 1.1f, y + w * 1.2f, 0f, y + w * 0.4f)
                path.cubicTo(-w * 1.1f, y + w * 1.2f, -w * 1.9f, y - w * 0.3f, 0f, y - w * 1.7f)
                path.close()
                c.drawPath(path, p.fill)
                p.stroke.strokeWidth = w * 0.22f
                c.drawLine(0f, y - w * 1.6f, 0f, -len, p.stroke)
            }
            HandStyle.FLEUR -> {
                thinShaft(c, len * 0.6f, w, tail)
                val y = -len * 0.68f
                // central petal
                path.moveTo(0f, y - w * 2.2f)
                path.quadTo(w * 0.9f, y - w * 0.8f, 0f, y + w * 0.3f)
                path.quadTo(-w * 0.9f, y - w * 0.8f, 0f, y - w * 2.2f)
                path.close()
                c.drawPath(path, p.fill)
                // side curls
                p.stroke.strokeWidth = w * 0.28f
                p.rect.set(w * 0.15f, y - w * 1.3f, w * 1.6f, y + w * 0.2f)
                c.drawArc(p.rect, 120f, 230f, false, p.stroke)
                p.rect.set(-w * 1.6f, y - w * 1.3f, -w * 0.15f, y + w * 0.2f)
                c.drawArc(p.rect, 190f, 230f, false, p.stroke)
                // cross bar + tip
                c.drawLine(-w * 1.1f, y + w * 0.55f, w * 1.1f, y + w * 0.55f, p.stroke)
                p.stroke.strokeWidth = w * 0.2f
                c.drawLine(0f, y - w * 2.1f, 0f, -len, p.stroke)
            }
        }
        if (outline != 0 && style != HandStyle.SKELETON) {
            p.stroke.color = outline
            p.stroke.strokeWidth = w * 0.12f
            when (style) {
                HandStyle.SWORD -> {
                    swordPath(len, w, tail)
                    c.drawPath(p.path, p.stroke)
                }
                HandStyle.BATON, HandStyle.AUTO -> {
                    p.rect.set(-w / 2f, -len, w / 2f, tail)
                    c.drawRoundRect(p.rect, w / 2f, w / 2f, p.stroke)
                }
                else -> {}
            }
        }
        p.fill.clearShadowLayer()
        c.restore()
    }

    private fun swordPath(len: Float, w: Float, tail: Float) {
        val path = p.path
        path.reset()
        path.moveTo(0f, -len)
        path.lineTo(w * 0.55f, -len * 0.82f)
        path.lineTo(w * 0.42f, tail)
        path.lineTo(-w * 0.42f, tail)
        path.lineTo(-w * 0.55f, -len * 0.82f)
        path.close()
    }

    private fun thinShaft(c: Canvas, len: Float, w: Float, tail: Float) {
        p.rect.set(-w * 0.18f, -len, w * 0.18f, tail)
        c.drawRect(p.rect, p.fill)
        p.fill.clearShadowLayer()
        c.drawCircle(0f, tail, w * 0.45f, p.fill)
    }

    fun second(c: Canvas, angle: Float, len: Float, color: Int) {
        c.save()
        c.rotate(angle)
        p.stroke.shader = null
        p.stroke.color = color
        p.stroke.strokeWidth = 6f
        c.drawLine(0f, len * 0.22f, 0f, -len, p.stroke)
        p.disc(c, 15f, color, 0f, len * 0.18f)
        c.restore()
    }
}
