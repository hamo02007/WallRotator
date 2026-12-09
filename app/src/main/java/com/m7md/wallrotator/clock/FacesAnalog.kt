package com.m7md.wallrotator.clock

import android.graphics.Canvas
import android.graphics.Color
import kotlin.math.sin

private val ARABIC = listOf("12", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")
private val ROMAN = listOf("XII", "I", "II", "III", "IIII", "V", "VI", "VII", "VIII", "IX", "X", "XI")

// ───────────────────────── G-Shock red (image 21) ─────────────────────────

internal fun ClockPainter.faceGShock(c: Canvas) {
    // carbon square case
    roundRect(c, -500f, -500f, 500f, 500f, 60f, a(0xFF1A1A1A.toInt(), bgAlpha))
    stroke.shader = null
    stroke.strokeWidth = 3f
    stroke.color = a(0xFF2A2A2A.toInt(), bgAlpha)
    var k = -500f
    while (k < 500f) {
        c.drawLine(k, -500f, k + 40f, 500f, stroke)
        k += 22f
    }
    // screws
    for ((sx, sy) in listOf(-440f to -440f, 440f to -440f, -440f to 440f, 440f to 440f)) {
        radialDisc(c, 42f, 0xFFF2F2F2.toInt(), 0xFF5E5E5E.toInt(), sx, sy)
        stroke.color = 0xFF3A3A3A.toInt()
        stroke.strokeWidth = 7f
        c.drawLine(sx - 22f, sy - 22f, sx + 22f, sy + 22f, stroke)
    }
    // red bezel blocks
    disc(c, 470f, 0xFF262626.toInt())
    ticks(c, 60, 440f, 465f, 4f, 0xFF888888.toInt())
    for (i in 0 until 12) {
        c.save()
        c.rotate(i * 30f)
        roundRect(c, -38f, -462f, 38f, -372f, 10f, accent)
        roundRect(c, -22f, -448f, 22f, -386f, 6f, a(Color.BLACK, 0.35f))
        stroke.color = Color.WHITE
        stroke.strokeWidth = 7f
        c.drawLine(0f, -440f, 0f, -405f, stroke)
        c.restore()
    }
    // LCD panel
    radialDisc(c, 360f, 0xFFD6E4CF.toInt(), 0xFFAFC2A6.toInt())
    val ink = 0xFF1E241C.toInt()
    // left sub display
    disc(c, 110f, 0xFF2B2B2B.toInt(), -175f, -10f)
    label(c, t.time(true), -175f, -10f, 52f, 0xFFB9C7B0.toInt(), Fonts.condensed)
    // right info
    label(c, t.monthEn() + " " + t.day, 175f, 70f, 56f, ink, Fonts.mono)
    label(c, t.dayEn(), 175f, 150f, 56f, ink, Fonts.mono)
    batteryIcon(c, 140f, -150f, 70f, 34f, t.battery, ink, ink)
    label(c, t.battery.toString() + "%", 250f, -150f, 44f, ink, Fonts.mono)
    roundRect(c, 70f, -80f, 320f, 20f, 8f, ink, strokeW = 3f)
    label(c, "WEEK " + t.week, 195f, -30f, 40f, ink, Fonts.mono)
    // bottom LCD time
    seg.draw(c, t.hourText(cfg.h24, false) + ":" + t.two(t.minute), -10f, 260f, 110f, ink, 0x18000000, slant = 0.08f)
    label(c, t.two(t.second), 175f, 280f, 44f, ink, Fonts.mono)
    // hands
    analogHands(c, 230f, 330f, accent, accent, widthScale = 1.25f, outline = Color.WHITE)
    disc(c, 38f, accent)
    disc(c, 12f, Color.BLACK)
}

// ───────────────────────── Orange multi-dial (image 17) ─────────────────────────

internal fun ClockPainter.faceOrangeMulti(c: Canvas) {
    dial(c, 500f, 0xFF121212.toInt())
    metalRing(c, 482f, 26f, 0xFF5A5A5A.toInt(), 0xFF1E1E1E.toInt())
    ticks(c, 60, 445f, 465f, 3f, 0xFF777777.toInt())
    for (i in 0 until 12) {
        if (i == 0 || i == 3) continue
        c.save()
        c.rotate(i * 30f)
        roundRect(c, -16f, -470f, 16f, -425f, 4f, 0xFFDDDDDD.toInt())
        c.restore()
    }
    label(c, "12", 0f, -370f, 160f, accent, Fonts.black, scaleX = 0.85f)
    label(c, "3", 370f, 0f, 160f, accent, Fonts.black, scaleX = 0.85f)
    val ink = 0xFF1B1B1B.toInt()
    // centre LCD window
    roundRect(c, -125f, -125f, 125f, -45f, 40f, accent)
    seg.draw(c, t.time(true), 0f, -85f, 54f, ink, slant = 0.08f)
    // side pills
    roundRect(c, -365f, -125f, -165f, -45f, 40f, accent)
    seg.draw(c, t.two(t.second), -265f, -85f, 54f, ink, slant = 0.08f)
    label(c, "SEC", -265f, -18f, 34f, Color.WHITE, Fonts.condensed)
    roundRect(c, 165f, -125f, 365f, -45f, 40f, accent)
    seg.draw(c, t.two(t.week), 265f, -85f, 54f, ink, slant = 0.08f)
    label(c, "WEEK", 265f, -18f, 34f, Color.WHITE, Fonts.condensed)
    // left subdial: battery gauge
    val lx = -215f
    val ly = 190f
    disc(c, 150f, 0xFF1C1C1C.toInt(), lx, ly)
    stroke.shader = metal(lx - 150f, lx + 150f)
    stroke.strokeWidth = 16f
    c.drawCircle(lx, ly, 150f, stroke)
    stroke.shader = null
    arc(c, 118f, 8f, -120f, 240f, a(accent, 0.4f), lx, ly)
    arc(c, 118f, 8f, -120f, 240f * t.battery / 100f, accent, lx, ly)
    label(c, "0", lx - 90f, ly + 60f, 26f, accent, Fonts.condensed)
    label(c, "100", lx + 90f, ly + 60f, 26f, accent, Fonts.condensed)
    c.save()
    c.rotate(-120f + 240f * t.battery / 100f, lx, ly)
    stroke.color = accent
    stroke.strokeWidth = 7f
    c.drawLine(lx, ly, lx, ly - 110f, stroke)
    c.restore()
    disc(c, 14f, accent, lx, ly)
    label(c, t.battery.toString(), lx, ly + 70f, 64f, Color.WHITE, Fonts.condensed)
    // right subdial: weekday ring + date
    val rx = 215f
    disc(c, 150f, 0xFF1C1C1C.toInt(), rx, ly)
    stroke.shader = metal(rx - 150f, rx + 150f)
    stroke.strokeWidth = 16f
    c.drawCircle(rx, ly, 150f, stroke)
    stroke.shader = null
    val days = TimeInfo.EN_DAYS
    for (d in 0 until 7) {
        val ang = -150f + d * 50f
        val today = d == t.dow - 1
        c.save()
        c.translate(rx, ly)
        c.rotate(ang)
        label(c, days[d], 0f, -112f, 28f, if (today) accent else 0xFFBBBBBB.toInt(), Fonts.condensed)
        c.restore()
    }
    label(c, t.monthEn(), rx, ly - 30f, 44f, Color.WHITE, Fonts.condensed)
    label(c, t.two(t.day), rx, ly + 35f, 72f, Color.WHITE, Fonts.condensed)
    // bottom: day of year
    disc(c, 62f, 0xFF1C1C1C.toInt(), 0f, 300f)
    ring(c, 62f, 5f, accent, 0f, 300f)
    label(c, t.three(t.dayOfYear), 0f, 290f, 40f, Color.WHITE, Fonts.condensed)
    label(c, "DAY", 0f, 330f, 22f, accent, Fonts.condensed)
    analogHands(c, 230f, 360f, Color.WHITE, accent, widthScale = 1.2f, capColor = 0xFF333333.toInt())
}

// ───────────────────────── Red sport (image 14) ─────────────────────────

internal fun ClockPainter.faceRedSport(c: Canvas) {
    dial(c, 500f, 0xFF141414.toInt())
    disc(c, 485f, 0xFF202020.toInt())
    dots(c, 60, 470f, 7f, 0xFFE6E6E6.toInt())
    for (i in 1..12) {
        c.save()
        c.rotate(i * 30f)
        label(c, t.two(i * 5 % 60).let { if (it == "00") "60" else it }, 0f, -435f, 24f, 0xFFAAAAAA.toInt(), Fonts.condensed)
        c.restore()
    }
    disc(c, 420f, 0xFF161616.toInt())
    for (ang in floatArrayOf(0f, 90f, 180f, 270f)) {
        if (ang == 90f) continue
        triangle(c, ang, 330f, 400f, 32f, 0xFFD0D0D0.toInt())
    }
    val nums = listOf("", "1", "2", "", "4", "5", "", "7", "8", "", "10", "11")
    numerals(c, nums, 335f, 100f, 0xFFCFCFCF.toInt(), Fonts.condensed)
    disc(c, 210f, 0xFF1D1D1D.toInt())
    ring(c, 210f, 4f, 0xFF333333.toInt())
    // date box
    roundRect(c, 215f, -50f, 445f, 50f, 8f, 0xFF262626.toInt())
    roundRect(c, 215f, -50f, 445f, 50f, 8f, 0xFF777777.toInt(), strokeW = 4f)
    label(c, t.day.toString() + " " + t.monthEn(), 330f, 0f, 50f, Color.WHITE, Fonts.condensed)
    // info: battery top, seconds left, year day bottom
    path.reset()
    path.moveTo(5f, -205f); path.lineTo(-25f, -160f); path.lineTo(0f, -160f); path.lineTo(-8f, -125f)
    path.lineTo(25f, -175f); path.lineTo(0f, -175f); path.close()
    fill.color = accent
    c.drawPath(path, fill)
    label(c, t.battery.toString(), 0f, -85f, 64f, Color.WHITE, Fonts.condensed)
    path.reset()
    path.moveTo(-200f, 15f)
    path.cubicTo(-250f, -25f, -215f, -60f, -200f, -30f)
    path.cubicTo(-185f, -60f, -150f, -25f, -200f, 15f)
    c.drawPath(path, fill)
    label(c, t.two(t.second), -110f, -5f, 64f, Color.WHITE, Fonts.condensed)
    label(c, t.three(t.dayOfYear), 0f, 100f, 64f, Color.WHITE, Fonts.condensed)
    disc(c, 10f, accent, -14f, 170f)
    disc(c, 10f, accent, 14f, 160f)
    analogHands(c, 250f, 360f, accent, Color.WHITE, widthScale = 1.35f, outline = 0xFFBDBDBD.toInt(), capColor = 0xFF999999.toInt())
}

// ───────────────────────── Stencil sport (image 13) ─────────────────────────

internal fun ClockPainter.faceStencilSport(c: Canvas) {
    val bg = 0xFF1B1B1B.toInt()
    dial(c, 500f, bg)
    disc(c, 340f, 0xFF262626.toInt())
    // stencil numerals: draw, then cut a thin band through each glyph
    for (i in 0 until 12) {
        val ang = i * 30f
        val x = px(ang, 420f)
        val y = py(ang, 420f)
        label(c, ARABIC[i], x, y, 140f, Color.WHITE, Fonts.black, scaleX = 0.9f)
        fill.color = bg
        c.drawRect(x - 90f, y - 5f, x + 90f, y + 5f, fill)
    }
    for (i in 0 until 12) {
        if (i % 3 == 0) continue
        c.save()
        c.rotate(i * 30f)
        path.reset()
        path.moveTo(-14f, -320f); path.lineTo(14f, -320f); path.lineTo(8f, -255f); path.lineTo(-8f, -255f); path.close()
        fill.color = Color.WHITE
        c.drawPath(path, fill)
        c.restore()
    }
    numerals(c, listOf("60", "", "", "45", "", "", "30", "", "", "15", "", ""), 250f, 62f, 0xFFCFCFCF.toInt(), Fonts.condensed)
    // date window
    roundRect(c, -65f, -160f, 65f, -70f, 10f, 0xFF0E0E0E.toInt())
    roundRect(c, -65f, -160f, 65f, -70f, 10f, 0xFF777777.toInt(), strokeW = 5f)
    label(c, t.two(t.day), 0f, -115f, 66f, Color.WHITE, Fonts.mono)
    batteryIcon(c, 0f, 140f, 70f, 34f, t.battery, Color.WHITE, accent)
    analogHands(c, 240f, 370f, Color.WHITE, accent, widthScale = 1.3f, capColor = 0xFF666666.toInt())
}

// ───────────────────────── Pilot type B (image 9) ─────────────────────────

internal fun ClockPainter.facePilot(c: Canvas) {
    val lume = accent
    dial(c, 500f, 0xFF0B0B0B.toInt())
    ticks(c, 60, 450f, 490f, 7f, lume, majorEvery = 5, mr1 = 430f, mw = 16f, majorColor = Color.WHITE, skipMajor = false)
    triangle(c, 0f, 400f, 488f, 42f, lume)
    val outer = mutableListOf("")
    for (i in 1..11) outer.add((i * 5).toString())
    numerals(c, outer, 375f, 92f, Color.WHITE, Fonts.sansBold)
    ring(c, 250f, 4f, Color.WHITE)
    dots(c, 12, 250f, 9f, lume)
    numerals(c, ARABIC, 205f, 46f, Color.WHITE, Fonts.sans)
    analogHands(c, 210f, 400f, 0xFFF0F0F0.toInt(), lume, widthScale = 1.1f, capColor = Color.WHITE)
}

// ───────────────────────── Military chrono (image 19) ─────────────────────────

private fun ClockPainter.subDial(c: Canvas, x: Float, y: Float, r: Float, labels: List<String>, angle: Float, ink: Int, hand: Int) {
    ticks(c, 60, r * 0.86f, r, 2.5f, ink, majorEvery = 5, mr1 = r * 0.78f, mw = 5f, x = x, y = y)
    for (i in labels.indices) {
        val ang = i * 360f / labels.size
        label(c, labels[i], x + px(ang, r * 0.6f), y + py(ang, r * 0.6f), r * 0.2f, ink, Fonts.condensed)
    }
    c.save()
    c.rotate(angle, x, y)
    stroke.color = hand
    stroke.strokeWidth = 6f
    c.drawLine(x, y + r * 0.12f, x, y - r * 0.82f, stroke)
    c.restore()
    disc(c, r * 0.09f, 0xFF222222.toInt(), x, y)
    disc(c, r * 0.04f, hand, x, y)
}

internal fun ClockPainter.faceMilitary(c: Canvas) {
    val teal = accent
    val lume = 0xFFEEF2C2.toInt()
    dial(c, 500f, 0xFF0A0A0A.toInt())
    val outer = mutableListOf("60")
    for (i in 1..11) outer.add((i * 5).toString())
    numerals(c, outer, 465f, 34f, teal, Fonts.condensed)
    ticks(c, 60, 405f, 438f, 4f, teal, majorEvery = 5, skipMajor = true)
    dots(c, 12, 420f, 13f, lume)
    numerals(c, listOf("12", "1", "2", "", "4", "5", "6", "7", "8", "", "10", "11"), 335f, 100f, lume, Fonts.condensed, scaleX = 0.85f)
    label(c, "3", 345f, 0f, 90f, lume, Fonts.condensed)
    label(c, "9", -345f, 0f, 90f, lume, Fonts.condensed)
    val sixty = mutableListOf("60")
    for (i in 1..11) sixty.add((i * 5).toString())
    subDial(c, 0f, -180f, 125f, sixty, t.secondAngle(false), teal, lume)
    subDial(c, -195f, 15f, 105f, listOf("30", "5", "10", "15", "20", "25"), t.day * 360f / 31f, teal, lume)
    label(c, "CIVIL", -195f, -110f, 30f, teal, Fonts.condensed)
    label(c, "DATE", -195f, 140f, 30f, teal, Fonts.condensed)
    subDial(c, 195f, 15f, 105f, listOf("60", "10", "20", "30", "40", "50"), t.minuteAngle(), teal, lume)
    subDial(c, 0f, 205f, 125f, ARABIC, t.hourAngle(), teal, lume)
    label(c, "ELAPSED TIME", 0f, 60f, 30f, teal, Fonts.condensed)
    disc(c, 22f, 0xFFE53935.toInt(), 0f, 290f)
    analogHands(c, 230f, 390f, lume, 0xFFE53935.toInt(), widthScale = 0.8f, capColor = lume)
}

// ───────────────────────── Skeleton with gears (image 11) ─────────────────────────

private fun ClockPainter.gear(c: Canvas, x: Float, y: Float, r: Float, teeth: Int, rot: Float, color: Int, dark: Int) {
    path.reset()
    val steps = teeth * 4
    for (i in 0..steps) {
        val ang = rot + i * 360f / steps
        val rr = if (i % 4 < 2) r else r * 0.86f
        val gx = x + px(ang, rr)
        val gy = y + py(ang, rr)
        if (i == 0) path.moveTo(gx, gy) else path.lineTo(gx, gy)
    }
    path.close()
    fill.shader = null
    fill.color = color
    c.drawPath(path, fill)
    ring(c, r * 0.62f, r * 0.05f, a(dark, 0.6f), x, y)
    for (j in 0 until 5) {
        val ang = rot + j * 72f + 36f
        disc(c, r * 0.17f, dark, x + px(ang, r * 0.42f), y + py(ang, r * 0.42f))
    }
    disc(c, r * 0.16f, dark, x, y)
    disc(c, r * 0.07f, 0xFFB3122E.toInt(), x, y)
}

internal fun ClockPainter.faceSkeletonGears(c: Canvas) {
    stroke.shader = metal(-500f, 500f)
    stroke.strokeWidth = 40f
    c.drawCircle(0f, 0f, 480f, stroke)
    stroke.shader = null
    dial(c, 460f, 0xFF0C0C0C.toInt())
    numerals(c, ARABIC, 395f, 100f, Color.WHITE, Fonts.serifBold, scaleX = 0.9f)
    stroke.shader = metal(-340f, 340f)
    stroke.strokeWidth = 18f
    c.drawCircle(0f, 0f, 330f, stroke)
    stroke.shader = null
    radialDisc(c, 321f, 0xFF4A4A4C.toInt(), 0xFF1F1F21.toInt())
    val secs = if (nowMillis == 0L) 36f else (t.second + t.millis / 1000f)
    val rot = secs * 6f
    val dark = 0xFF26262A.toInt()
    gear(c, -95f, -85f, 140f, 26, rot, 0xFFBDC0C6.toInt(), dark)
    gear(c, 110f, -60f, 95f, 18, -rot * 1.45f, 0xFFD3B36E.toInt(), dark)
    gear(c, -40f, 150f, 80f, 16, -rot * 1.7f, 0xFFD3B36E.toInt(), dark)
    gear(c, 150f, 140f, 62f, 12, rot * 2.2f, 0xFFBDC0C6.toInt(), dark)
    // balance wheel
    val osc = (sin(secs * Math.PI * 2.5) * 40.0).toFloat()
    c.save()
    c.rotate(osc, 30f, 230f)
    ring(c, 70f, 10f, 0xFFD3B36E.toInt(), 30f, 230f)
    stroke.color = 0xFFD3B36E.toInt()
    stroke.strokeWidth = 7f
    c.drawLine(-40f, 230f, 100f, 230f, stroke)
    c.drawLine(30f, 160f, 30f, 300f, stroke)
    c.restore()
    disc(c, 12f, 0xFFB3122E.toInt(), 30f, 230f)
    // bridges and jewels
    c.save()
    c.rotate(-25f)
    roundRect(c, -260f, -30f, 40f, 15f, 20f, 0xFF9EA2A8.toInt())
    c.restore()
    for ((jx, jy) in listOf(-200f to 60f, 210f to -150f, -150f to -230f, 230f to 30f)) {
        disc(c, 14f, 0xFFDDDDDD.toInt(), jx, jy)
        disc(c, 8f, 0xFFB3122E.toInt(), jx, jy)
    }
    analogHands(c, 210f, 300f, 0xFFF0F0F0.toInt(), accent, capColor = 0xFFBDBDBD.toInt())
}

// ───────────────────────── Classic white (image 20, first row) ─────────────────────────

internal fun ClockPainter.faceClassic(c: Canvas) {
    val ink = 0xFF111111.toInt()
    dial(c, 500f, 0xFFFAFAF7.toInt())
    ring(c, 478f, 40f, ink)
    ticks(c, 60, 432f, 452f, 4f, ink, majorEvery = 5, mr1 = 415f, mw = 10f)
    numerals(c, ARABIC, 350f, 92f, ink, Fonts.serifBold)
    // small seconds-style decor
    ring(c, 90f, 3f, a(ink, 0.6f), 0f, 210f)
    ticks(c, 12, 75f, 90f, 3f, ink, x = 0f, y = 210f)
    analogHands(c, 230f, 345f, ink, accent, capColor = ink)
}

// ───────────────────────── Roman ornate black (image 20, last row) ─────────────────────────

internal fun ClockPainter.faceRoman(c: Canvas) {
    val ivory = 0xFFEDEDED.toInt()
    dial(c, 500f, 0xFF0F0F0F.toInt())
    ring(c, 482f, 24f, ivory)
    ring(c, 452f, 4f, ivory)
    ticks(c, 60, 430f, 445f, 3f, ivory, majorEvery = 5, mr1 = 418f, mw = 8f)
    for (i in 0 until 12) {
        val ang = i * 30f
        disc(c, 48f, ivory, px(ang, 360f), py(ang, 360f))
    }
    numerals(c, ROMAN, 360f, 40f, 0xFF111111.toInt(), Fonts.serifBold, scaleX = 0.85f)
    // rosette pattern
    stroke.shader = null
    stroke.strokeWidth = 4f
    stroke.color = a(ivory, 0.55f)
    for (i in 0 until 12) {
        c.save()
        c.rotate(i * 30f)
        rect.set(-60f, -250f, 60f, 0f)
        c.drawOval(rect, stroke)
        c.restore()
    }
    ring(c, 255f, 4f, a(ivory, 0.7f))
    ring(c, 120f, 3f, a(ivory, 0.5f))
    analogHands(c, 205f, 320f, ivory, accent, capColor = ivory)
}

// ───────────────────────── Vintage engraving (image 8) ─────────────────────────

internal fun ClockPainter.faceVintage(c: Canvas) {
    val ink = 0xFF1B1B1B.toInt()
    dial(c, 500f, 0xFFF2EEE2.toInt())
    ring(c, 488f, 10f, ink)
    ring(c, 468f, 3f, ink)
    ring(c, 425f, 3f, ink)
    val mins = mutableListOf("60")
    for (i in 1..11) mins.add((i * 5).toString())
    numerals(c, mins, 447f, 28f, ink, Fonts.serif, upright = false)
    ticks(c, 60, 412f, 425f, 2.5f, ink, majorEvery = 5, mr1 = 400f, mw = 5f)
    numerals(c, ROMAN, 345f, 80f, ink, Fonts.serif, upright = false, scaleX = 0.9f)
    ring(c, 280f, 3f, ink)
    // guilloché centre
    disc(c, 175f, 0xFFC9C4B6.toInt())
    for (k in 0 until 22) ring(c, 20f + k * 7f, 1.5f, a(ink, 0.35f))
    stroke.color = a(ink, 0.25f)
    stroke.strokeWidth = 1.5f
    for (k in 0 until 72) {
        val ang = k * 5f
        c.drawLine(px(ang, 30f), py(ang, 30f), px(ang, 170f), py(ang, 170f), stroke)
    }
    ring(c, 175f, 4f, ink)
    ornament(c, 0f, -225f, 220f, ink)
    label(c, "A", 0f, 235f, 36f, ink, Fonts.serifItalic)
    analogHands(c, 200f, 330f, ink, accent, widthScale = 0.9f, capColor = ink)
}

/** Decorative divider (diamonds, dots and tapered spikes). */
internal fun ClockPainter.ornament(c: Canvas, cx: Float, cy: Float, width: Float, color: Int) {
    val h = width * 0.04f
    fill.shader = null
    fill.color = color
    for (side in intArrayOf(-1, 1)) {
        path.reset()
        path.moveTo(cx + side * width * 0.18f, cy - h)
        path.lineTo(cx + side * width * 0.5f, cy)
        path.lineTo(cx + side * width * 0.18f, cy + h)
        path.close()
        c.drawPath(path, fill)
        for (j in 0..2) c.drawCircle(cx + side * width * (0.07f + j * 0.035f), cy, h * (0.9f - j * 0.2f), fill)
    }
    path.reset()
    path.moveTo(cx, cy - h * 2.4f)
    path.lineTo(cx + h * 1.7f, cy)
    path.lineTo(cx, cy + h * 2.4f)
    path.lineTo(cx - h * 1.7f, cy)
    path.close()
    c.drawPath(path, fill)
}

// ───────────────────────── Minimal ─────────────────────────

internal fun ClockPainter.faceMinimal(c: Canvas) {
    dial(c, 500f, a(Color.BLACK, 0.35f))
    for (i in 0 until 12) {
        c.save()
        c.rotate(i * 30f)
        val w = if (i % 3 == 0) 18f else 10f
        roundRect(c, -w / 2f, -470f, w / 2f, if (i % 3 == 0) -370f else -400f, w / 2f, Color.WHITE)
        c.restore()
    }
    label(c, t.dayEn() + " " + t.day, 0f, 210f, 48f, Color.WHITE, Fonts.medium)
    analogHands(c, 260f, 400f, Color.WHITE, accent)
}
