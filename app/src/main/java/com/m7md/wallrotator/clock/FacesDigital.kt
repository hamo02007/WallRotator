package com.m7md.wallrotator.clock

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader

// ───────────────────────── Apple Watch tall digits (image 1) ─────────────────────────

internal fun ClockPainter.faceAppleTall(c: Canvas) {
    roundRect(c, -470f, -430f, 470f, 470f, 120f, a(Color.BLACK, bgAlpha))
    // tall condensed digits
    text.typeface = Fonts.condensedLight
    text.textSize = 300f
    text.color = accent
    text.textAlign = Paint.Align.CENTER
    text.style = Paint.Style.FILL
    c.save()
    c.translate(0f, -95f)
    c.scale(1f, 1.85f)
    text.getTextBounds("0", 0, 1, bounds)
    val baseline = -bounds.exactCenterY()
    val hh = t.hourText(cfg.h24, true)
    val mm = t.two(t.minute)
    c.drawText(hh, -150f, baseline, text)
    c.drawText(mm, 150f, baseline, text)
    c.restore()
    disc(c, 15f, accent, 0f, -155f)
    disc(c, 15f, accent, 0f, -35f)
    // three complications
    val cy = 300f
    val r = 105f
    for (x in floatArrayOf(-235f, 0f, 235f)) {
        disc(c, r, a(accent, 0.18f), x, cy)
        ring(c, r - 2f, 4f, a(accent, 0.35f), x, cy)
    }
    // left: date
    label(c, t.dayLocal(), -235f, cy - 40f, 34f, accent, Fonts.medium)
    label(c, t.day.toString(), -235f, cy + 22f, 70f, accent, Fonts.sansBold)
    // middle: activity rings = hours / minutes / seconds progress
    arc(c, 82f, 16f, 0f, (t.hour24 % 12 + t.minute / 60f) / 12f * 360f, accent, 0f, cy)
    arc(c, 60f, 14f, 0f, t.minute / 60f * 360f, a(accent, 0.8f), 0f, cy)
    arc(c, 38f, 12f, 0f, (t.second + 0.001f) / 60f * 360f, a(accent, 0.6f), 0f, cy)
    // right: battery gauge
    arc(c, 82f, 9f, -135f, 270f, a(accent, 0.3f), 235f, cy)
    arc(c, 82f, 9f, -135f, 270f * t.battery / 100f, accent, 235f, cy)
    label(c, t.battery.toString(), 235f, cy - 6f, 66f, accent, Fonts.sansBold)
    label(c, "0", 195f, cy + 60f, 26f, a(accent, 0.8f), Fonts.medium)
    label(c, "100", 280f, cy + 60f, 26f, a(accent, 0.8f), Fonts.medium)
}

// ───────────────────────── iPhone lock screen ─────────────────────────

internal fun ClockPainter.faceIos(c: Canvas) {
    label(c, t.dateLine(), 0f, -190f, 58f, accent, Fonts.medium)
    text.typeface = Fonts.black
    text.textSize = 330f
    text.color = accent
    text.textAlign = Paint.Align.CENTER
    text.setShadowLayer(12f, 0f, 4f, 0x55000000)
    text.getTextBounds("0", 0, 1, bounds)
    c.save()
    c.translate(0f, 30f)
    c.scale(1f, 1.12f)
    c.drawText(t.time(cfg.h24), 0f, -bounds.exactCenterY(), text)
    c.restore()
    text.clearShadowLayer()
    if (cfg.seconds) label(c, t.two(t.second), 0f, 260f, 60f, a(accent, 0.75f), Fonts.medium)
}

// ───────────────────────── Samsung One UI stacked ─────────────────────────

internal fun ClockPainter.faceOneUi(c: Canvas) {
    text.typeface = Fonts.condensed
    text.textSize = 300f
    text.textAlign = Paint.Align.CENTER
    text.getTextBounds("0", 0, 1, bounds)
    val off = -bounds.exactCenterY()
    text.setShadowLayer(12f, 0f, 4f, 0x55000000)
    text.color = Color.WHITE
    c.drawText(t.hourText(cfg.h24, true), 0f, -150f + off, text)
    text.color = accent
    c.drawText(t.two(t.minute), 0f, 150f + off, text)
    text.clearShadowLayer()
    label(c, t.dateLine(), 0f, -360f, 50f, Color.WHITE, Fonts.medium)
    if (cfg.seconds) label(c, t.two(t.second), 0f, 360f, 54f, a(Color.WHITE, 0.8f), Fonts.medium)
}

// ───────────────────────── LCD sport (image 14) ─────────────────────────

internal fun ClockPainter.faceLcdSport(c: Canvas) {
    dial(c, 500f, 0xFF0E0F0E.toInt())
    // green bezel segments
    val segs = floatArrayOf(-20f, 20f, 70f, 110f, 160f, 200f, 250f, 290f)
    var i = 0
    while (i < segs.size) {
        arc(c, 455f, 70f, segs[i], segs[i + 1] - segs[i], accent, round = false)
        i += 2
    }
    arc(c, 455f, 70f, 20f, 50f, a(accent, 0.25f), round = false)
    arc(c, 455f, 70f, 290f, 50f, a(accent, 0.25f), round = false)
    // bezel labels
    for ((s, ang) in listOf("SEC" to 45f, "BAT" to 135f, "DAY" to 225f, "WEEK" to 315f)) {
        curved(c, s, 455f, ang, 40f, 0xFFDDDDDD.toInt(), Fonts.black)
    }
    // LCD disc
    radialDisc(c, 405f, 0xFFD3D3CF.toInt(), 0xFF8F908B.toInt())
    val ink = 0xFF1C1E1C.toInt()
    val ghost = 0x14000000
    // date block
    roundRect(c, -95f, -350f, 95f, -170f, 22f, ink)
    seg.draw(c, t.two(t.day), 0f, -295f, 80f, 0xFFE6E6E6.toInt(), slant = 0f)
    label(c, t.monthEn(), 0f, -205f, 44f, 0xFFE6E6E6.toInt(), Fonts.black)
    label(c, t.dayEn(), -255f, -150f, 52f, ink, Fonts.condensed)
    // battery icon top-right
    batteryIcon(c, 250f, -200f, 90f, 44f, t.battery, ink, ink)
    // main time
    seg.draw(c, t.hourText(cfg.h24, true) + ":" + t.two(t.minute), -30f, 10f, 230f, ink, ghost, slant = 0.12f)
    label(c, "SEC", 175f, -118f, 34f, ink, Fonts.condensed)
    seg.draw(c, t.two(t.second), 270f, -118f, 64f, ink, ghost, slant = 0.12f)
    if (!cfg.h24) label(c, if (t.isPm) "PM" else "AM", 330f, 40f, 46f, ink, Fonts.condensed)
    stroke.color = ink
    stroke.strokeWidth = 5f
    c.drawLine(-330f, 150f, 300f, 150f, stroke)
    label(c, "HOUR", -150f, 180f, 30f, ink, Fonts.condensed)
    label(c, "MIN", 150f, 180f, 30f, ink, Fonts.condensed)
    roundRect(c, 40f, 205f, 230f, 260f, 26f, ink)
    label(c, "LOCK", 135f, 232f, 34f, 0xFFE6E6E6.toInt(), Fonts.black)
    // bottom row
    seg.draw(c, t.battery.toString(), -220f, 300f, 64f, ink, slant = 0.12f)
    seg.draw(c, t.three(t.dayOfYear), 0f, 300f, 64f, ink, slant = 0.12f)
    seg.draw(c, t.two(t.week), 220f, 300f, 64f, ink, slant = 0.12f)
    label(c, "BAT%", -220f, 360f, 28f, ink, Fonts.condensed)
    label(c, "DAY", 0f, 360f, 28f, ink, Fonts.condensed)
    label(c, "WEEK", 220f, 360f, 28f, ink, Fonts.condensed)
}

// ───────────────────────── White big digital (image 15) ─────────────────────────

internal fun ClockPainter.faceWhiteDigital(c: Canvas) {
    dial(c, 500f, 0xFFF4F4F2.toInt())
    val ink = 0xFF111111.toInt()
    ticks(c, 120, 470f, 495f, 3f, 0xFFAAAAAA.toInt(), majorEvery = 10, mr1 = 445f, mw = 5f, majorColor = 0xFF777777.toInt())
    ring(c, 440f, 3f, 0xFFCCCCCC.toInt())
    // battery ring (top-left)
    disc(c, 95f, 0xFF222222.toInt(), -230f, -260f)
    for (k in 0 until 10) {
        val on = k < (t.battery + 9) / 10
        arc(c, 78f, 22f, k * 36f + 3f, 30f, if (on) accent else 0xFF555555.toInt(), -230f, -260f, round = false)
    }
    label(c, t.battery.toString() + "%", -230f, -270f, 40f, Color.WHITE, Fonts.sansBold)
    batteryIcon(c, -230f, -225f, 42f, 20f, t.battery, Color.WHITE, Color.WHITE)
    // date
    label(c, t.two(t.day), 0f, -285f, 150f, ink, Fonts.black, scaleX = 0.9f)
    // weekday strip
    val days = TimeInfo.EN_DAYS2
    val order = intArrayOf(1, 2, 3, 4, 5, 6, 0)
    for (k in 0 until 7) {
        val idx = order[k]
        val today = idx == t.dow - 1
        label(c, days[idx], -150f + k * 58f, -175f, 36f, if (today) accent else ink, Fonts.black)
    }
    stroke.color = ink
    stroke.strokeWidth = 4f
    c.drawLine(-360f, -130f, 360f, -130f, stroke)
    // big time
    text.typeface = Fonts.black
    text.textSize = 260f
    text.color = ink
    text.textAlign = Paint.Align.CENTER
    text.getTextBounds("0", 0, 1, bounds)
    c.save()
    c.translate(-55f, 10f)
    c.scale(0.86f, 1.15f)
    c.drawText(t.hourText(true, true) + ":" + t.two(t.minute), 0f, -bounds.exactCenterY(), text)
    c.restore()
    label(c, if (cfg.h24) "24h" else if (t.isPm) "PM" else "AM", 330f, -60f, 52f, accent, Fonts.black)
    label(c, t.two(t.second), 330f, 50f, 110f, ink, Fonts.black, scaleX = 0.85f)
    c.drawLine(-360f, 150f, 360f, 150f, stroke)
    // bottom
    label(c, t.three(t.dayOfYear), -95f, 250f, 96f, ink, Fonts.black, scaleX = 0.85f)
    label(c, t.two(t.week), 95f, 250f, 96f, accent, Fonts.black, scaleX = 0.85f)
    stroke.strokeWidth = 4f
    c.drawLine(0f, 200f, 0f, 300f, stroke)
    label(c, "DAY", -95f, 330f, 30f, ink, Fonts.condensed)
    label(c, "WEEK", 95f, 330f, 30f, accent, Fonts.condensed)
}

// ───────────────────────── Neon tunnel (image 10) ─────────────────────────

internal fun ClockPainter.faceNeonTunnel(c: Canvas) {
    val w = 480f
    val h = 780f
    roundRect(c, -w, -h, w, h, 150f, a(0xFF050505.toInt(), bgAlpha))
    // tunnel depth: inner frames fading towards the centre
    for (k in 1..7) {
        val f = 1f - k * 0.11f
        rect.set(-w * f, -h * f, w * f, h * f)
        stroke.shader = null
        stroke.strokeWidth = 6f
        stroke.color = a(accent, 0.55f - k * 0.07f)
        c.drawRoundRect(rect, 150f * f, 150f * f, stroke)
    }
    // radial lines from outer frame to inner frame
    stroke.strokeWidth = 4f
    for (k in 0 until 14) {
        val ang = k * 360f / 14f
        val ox = px(ang, 1300f).coerceIn(-w, w)
        val oy = py(ang, 1300f).coerceIn(-h, h)
        stroke.color = a(accent, 0.22f)
        c.drawLine(ox, oy, ox * 0.23f, oy * 0.23f, stroke)
    }
    // glowing outer frame
    for ((width, alpha) in listOf(46f to 0.12f, 26f to 0.25f, 12f to 1f)) {
        stroke.strokeWidth = width
        stroke.color = a(accent, alpha)
        rect.set(-w, -h, w, h)
        c.drawRoundRect(rect, 150f, 150f, stroke)
    }
    // inner dark well
    rect.set(-w * 0.23f, -h * 0.23f, w * 0.23f, h * 0.23f)
    fill.shader = null
    fill.color = Color.BLACK
    c.drawRoundRect(rect, 40f, 40f, fill)

    // neon digits along the edges
    fun neon(s: String, x: Float, y: Float, size: Float, rot: Float) {
        c.save()
        c.translate(x, y)
        c.rotate(rot)
        text.typeface = Fonts.condensed
        text.textSize = size
        text.textAlign = Paint.Align.CENTER
        text.getTextBounds("0", 0, 1, bounds)
        val base = -bounds.exactCenterY()
        text.style = Paint.Style.STROKE
        for ((sw, al) in listOf(26f to 0.15f, 14f to 0.35f)) {
            text.strokeWidth = sw
            text.color = a(accent, al)
            c.drawText(s, 0f, base, text)
        }
        text.style = Paint.Style.FILL
        text.color = a(accent, 0.85f)
        c.drawText(s, 0f, base, text)
        text.style = Paint.Style.STROKE
        text.strokeWidth = 4f
        text.color = 0xFFFFD2B0.toInt()
        c.drawText(s, 0f, base, text)
        text.style = Paint.Style.FILL
        c.restore()
    }
    neon(t.hourText(cfg.h24, true), -w + 75f, 0f, 330f, -90f)
    neon(t.two(t.minute), w - 75f, 0f, 330f, 90f)
    neon(t.two(t.second), 0f, h - 70f, 150f, 0f)
    roundRect(c, -110f, -h + 150f, 110f, -h + 230f, 6f, 0xFFE62429.toInt())
    label(c, t.dayEn(), 0f, -h + 190f, 60f, Color.WHITE, Fonts.black)
    label(c, t.day.toString() + " " + t.monthEn(), 0f, -h + 70f, 70f, accent, Fonts.condensed)
}

/** Horizontal metallic gradient helper for bezels. */
internal fun ClockPainter.metal(x0: Float, x1: Float): LinearGradient =
    LinearGradient(x0, x0, x1, x1, intArrayOf(0xFFEDEDED.toInt(), 0xFF8C8C8C.toInt(), 0xFFF5F5F5.toInt(), 0xFF6E6E6E.toInt()), null, Shader.TileMode.CLAMP)
