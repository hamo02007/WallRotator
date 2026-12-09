package com.m7md.wallrotator.clock

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws every clock face. Each face is drawn around (0,0) in a 1000 x 1000 box
 * (radius 500 units); [draw] maps that box onto the real canvas.
 * One instance per drawing thread (paints are reused).
 */
class ClockPainter {

    internal val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    internal val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    internal val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    internal val path = Path()
    internal val rect = RectF()
    internal val bounds = Rect()
    internal val t = TimeInfo()
    internal val seg = SevenSegment(this)
    internal val math = MathFormula(this)
    internal val hands = HandPainter(this)

    internal var accent = Color.WHITE
    internal var bgAlpha = 1f
    internal var cfg = ClockConfig()
    internal var nowMillis = 0L

    /**
     * @param compression 0 normal → 1 moved up and scaled to 75 % (notifications).
     * @param visibility  0..1 overall fade.
     */
    fun draw(
        canvas: Canvas,
        width: Int,
        height: Int,
        config: ClockConfig,
        now: Long,
        battery: Int,
        charging: Boolean,
        compression: Float,
        visibility: Float,
        sample: Boolean = false,
    ) {
        if (width <= 0 || height <= 0 || visibility <= 0.01f) return
        cfg = config
        nowMillis = now
        accent = if (config.accent != 0) config.accent else config.face.defaultAccent
        bgAlpha = config.dialAlpha.coerceIn(0, 100) / 100f
        if (sample) t.setSample() else t.set(now)
        t.battery = battery
        t.charging = charging

        val p = compression.coerceIn(-0.25f, 1.25f)
        val base = min(width, height) * 0.82f * config.sizePct.coerceIn(40, 160) / 100f / 1000f
        val scale = base * (1f - 0.25f * p)
        val restY = height * config.posY.coerceIn(0, 100) / 100f
        val topY = height * 0.20f
        val cy = restY + (min(restY, topY) - restY) * p
        val cx = width * config.posX.coerceIn(0, 100) / 100f

        val save = if (visibility < 0.99f) {
            canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), (visibility * 255).toInt())
        } else {
            canvas.save()
        }
        canvas.translate(cx, cy)
        canvas.scale(scale, scale)
        drawFace(canvas, config.face)
        canvas.restoreToCount(save)
    }

    /** Draws only the face into a box of [size] px (used for the picker thumbnails). */
    fun drawThumbnail(canvas: Canvas, size: Float, config: ClockConfig) {
        cfg = config
        accent = if (config.accent != 0) config.accent else config.face.defaultAccent
        bgAlpha = 1f
        nowMillis = 0L
        t.setSample()
        val save = canvas.save()
        val box = if (config.face.tall) 1650f else 1060f
        val s = size / box
        canvas.translate(size / 2f, size / 2f)
        canvas.scale(s, s)
        drawFace(canvas, config.face)
        canvas.restoreToCount(save)
    }

    private fun drawFace(c: Canvas, face: ClockFace) {
        when (face) {
            ClockFace.APPLE_TALL -> faceAppleTall(c)
            ClockFace.IOS -> faceIos(c)
            ClockFace.ONE_UI -> faceOneUi(c)
            ClockFace.LCD_SPORT -> faceLcdSport(c)
            ClockFace.WHITE_DIGITAL -> faceWhiteDigital(c)
            ClockFace.NEON_TUNNEL -> faceNeonTunnel(c)
            ClockFace.GSHOCK -> faceGShock(c)
            ClockFace.ORANGE_MULTI -> faceOrangeMulti(c)
            ClockFace.RED_SPORT -> faceRedSport(c)
            ClockFace.STENCIL_SPORT -> faceStencilSport(c)
            ClockFace.PILOT -> facePilot(c)
            ClockFace.MILITARY -> faceMilitary(c)
            ClockFace.SKELETON_GEARS -> faceSkeletonGears(c)
            ClockFace.CLASSIC -> faceClassic(c)
            ClockFace.ROMAN -> faceRoman(c)
            ClockFace.VINTAGE -> faceVintage(c)
            ClockFace.MATH_DARK -> faceMathDark(c)
            ClockFace.MATH_WHITE -> faceMathWhite(c)
            ClockFace.MATH_ADVANCED -> faceMathAdvanced(c)
            ClockFace.MATH_CHALK -> faceMathChalk(c)
            ClockFace.MINIMAL -> faceMinimal(c)
        }
    }

    // ───────────────────────── helpers used by every face ─────────────────────────

    internal fun a(color: Int, alpha: Float): Int =
        Color.argb((Color.alpha(color) * alpha.coerceIn(0f, 1f)).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    internal fun disc(c: Canvas, r: Float, color: Int, x: Float = 0f, y: Float = 0f) {
        fill.shader = null
        fill.color = color
        c.drawCircle(x, y, r, fill)
    }

    /** Dial background respecting the user's dial-opacity setting. */
    internal fun dial(c: Canvas, r: Float, color: Int) = disc(c, r, a(color, bgAlpha))

    internal fun radialDisc(c: Canvas, r: Float, inner: Int, outer: Int, x: Float = 0f, y: Float = 0f) {
        fill.shader = RadialGradient(x, y, r, a(inner, bgAlpha), a(outer, bgAlpha), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, fill)
        fill.shader = null
    }

    internal fun metalRing(c: Canvas, r: Float, width: Float, light: Int, dark: Int) {
        stroke.shader = LinearGradient(-r, -r, r, r, intArrayOf(light, dark, light, dark), null, Shader.TileMode.CLAMP)
        stroke.strokeWidth = width
        c.drawCircle(0f, 0f, r, stroke)
        stroke.shader = null
    }

    internal fun ring(c: Canvas, r: Float, width: Float, color: Int, x: Float = 0f, y: Float = 0f) {
        stroke.shader = null
        stroke.strokeCap = Paint.Cap.BUTT
        stroke.strokeWidth = width
        stroke.color = color
        c.drawCircle(x, y, r, stroke)
        stroke.strokeCap = Paint.Cap.ROUND
    }

    internal fun arc(c: Canvas, r: Float, width: Float, startDeg: Float, sweepDeg: Float, color: Int, x: Float = 0f, y: Float = 0f, round: Boolean = true) {
        rect.set(x - r, y - r, x + r, y + r)
        stroke.shader = null
        stroke.strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        stroke.strokeWidth = width
        stroke.color = color
        c.drawArc(rect, startDeg - 90f, sweepDeg, false, stroke)
        stroke.strokeCap = Paint.Cap.ROUND
    }

    /** Radial ticks: [count] around the dial, from radius [r1] to [r2]; every [majorEvery] uses the major style. */
    internal fun ticks(
        c: Canvas, count: Int, r1: Float, r2: Float, w: Float, color: Int,
        majorEvery: Int = 0, mr1: Float = r1, mw: Float = w, majorColor: Int = color, skipMajor: Boolean = false,
        x: Float = 0f, y: Float = 0f, round: Boolean = false,
    ) {
        stroke.shader = null
        stroke.strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        for (i in 0 until count) {
            val major = majorEvery > 0 && i % majorEvery == 0
            if (major && skipMajor) continue
            val ang = Math.toRadians(i * 360.0 / count)
            val s = sin(ang).toFloat()
            val co = -cos(ang).toFloat()
            val inner = if (major) mr1 else r1
            stroke.strokeWidth = if (major) mw else w
            stroke.color = if (major) majorColor else color
            c.drawLine(x + s * inner, y + co * inner, x + s * r2, y + co * r2, stroke)
        }
        stroke.strokeCap = Paint.Cap.ROUND
    }

    internal fun dots(c: Canvas, count: Int, r: Float, size: Float, color: Int, skipEvery: Int = 0, x: Float = 0f, y: Float = 0f) {
        fill.shader = null
        fill.color = color
        for (i in 0 until count) {
            if (skipEvery > 0 && i % skipEvery == 0) continue
            val ang = Math.toRadians(i * 360.0 / count)
            c.drawCircle(x + (sin(ang) * r).toFloat(), y - (cos(ang) * r).toFloat(), size, fill)
        }
    }

    internal fun px(angleDeg: Float, r: Float): Float = (sin(Math.toRadians(angleDeg.toDouble())) * r).toFloat()
    internal fun py(angleDeg: Float, r: Float): Float = (-cos(Math.toRadians(angleDeg.toDouble())) * r).toFloat()

    /** Text centered horizontally and vertically on (x, y). */
    internal fun label(
        c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int,
        tf: Typeface = Fonts.sansBold, align: Paint.Align = Paint.Align.CENTER, scaleX: Float = 1f,
    ) {
        text.typeface = tf
        text.textSize = size
        text.color = color
        text.textAlign = align
        text.textScaleX = scaleX
        text.style = Paint.Style.FILL
        text.getTextBounds("0", 0, 1, bounds)
        c.drawText(s, x, y - bounds.exactCenterY(), text)
        text.textScaleX = 1f
        text.textAlign = Paint.Align.CENTER
    }

    /** Text along a circle (used for bezel labels). Angle 0 = top. */
    internal fun curved(c: Canvas, s: String, r: Float, centerDeg: Float, size: Float, color: Int, tf: Typeface = Fonts.sansBold) {
        text.typeface = tf
        text.textSize = size
        text.color = color
        text.textAlign = Paint.Align.CENTER
        path.reset()
        rect.set(-r, -r, r, r)
        val bottom = centerDeg > 90f && centerDeg < 270f
        if (bottom) {
            path.addArc(rect, centerDeg + 90f + 60f, -120f)
        } else {
            path.addArc(rect, centerDeg - 90f - 60f, 120f)
        }
        text.getTextBounds("A", 0, 1, bounds)
        val off = if (bottom) -bounds.exactCenterY() * 2f else 0f
        c.drawTextOnPath(s, path, 0f, if (bottom) off else -bounds.exactCenterY(), text)
    }

    /** Numerals placed around the dial. [values] index 0 is 12 o'clock. */
    internal fun numerals(c: Canvas, values: List<String>, r: Float, size: Float, color: Int, tf: Typeface, upright: Boolean = true, scaleX: Float = 1f) {
        val n = values.size
        for (i in 0 until n) {
            val s = values[i]
            if (s.isEmpty()) continue
            val ang = i * 360f / n
            if (upright) {
                label(c, s, px(ang, r), py(ang, r), size, color, tf, scaleX = scaleX)
            } else {
                c.save()
                c.rotate(ang)
                label(c, s, 0f, -r, size, color, tf, scaleX = scaleX)
                c.restore()
            }
        }
    }

    internal fun triangle(c: Canvas, angleDeg: Float, rTip: Float, rBase: Float, halfWidth: Float, color: Int) {
        c.save()
        c.rotate(angleDeg)
        path.reset()
        path.moveTo(0f, -rTip)
        path.lineTo(halfWidth, -rBase)
        path.lineTo(-halfWidth, -rBase)
        path.close()
        fill.shader = null
        fill.color = color
        c.drawPath(path, fill)
        c.restore()
    }

    internal fun roundRect(c: Canvas, l: Float, tp: Float, r: Float, b: Float, rad: Float, color: Int, strokeW: Float = 0f) {
        rect.set(l, tp, r, b)
        if (strokeW > 0f) {
            stroke.shader = null
            stroke.strokeWidth = strokeW
            stroke.color = color
            c.drawRoundRect(rect, rad, rad, stroke)
        } else {
            fill.shader = null
            fill.color = color
            c.drawRoundRect(rect, rad, rad, fill)
        }
    }

    /** Standard analog hands with the selected (or face default) style + second hand + cap. */
    internal fun analogHands(
        c: Canvas, hourLen: Float, minLen: Float, color: Int, secColor: Int = accent,
        widthScale: Float = 1f, capColor: Int = color, secLen: Float = minLen * 1.08f,
        outline: Int = 0,
    ) {
        val style = cfg.hands.resolve(cfg.face)
        hands.draw(c, style, t.hourAngle(), hourLen, 34f * widthScale, color, outline)
        hands.draw(c, style, t.minuteAngle(), minLen, 26f * widthScale, color, outline)
        if (cfg.seconds) hands.second(c, t.secondAngle(cfg.sweep), secLen, secColor)
        disc(c, 22f * widthScale, capColor)
        disc(c, 9f * widthScale, if (cfg.seconds) secColor else Color.DKGRAY)
    }

    internal fun batteryIcon(c: Canvas, x: Float, y: Float, w: Float, h: Float, level: Int, color: Int, fillColor: Int) {
        rect.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2)
        stroke.shader = null
        stroke.strokeWidth = h * 0.1f
        stroke.color = color
        c.drawRoundRect(rect, h * 0.18f, h * 0.18f, stroke)
        fill.shader = null
        fill.color = color
        c.drawRect(x + w / 2, y - h * 0.2f, x + w / 2 + h * 0.15f, y + h * 0.2f, fill)
        val inset = h * 0.18f
        val lvl = level.coerceIn(0, 100) / 100f
        fill.color = fillColor
        c.drawRect(x - w / 2 + inset, y - h / 2 + inset, x - w / 2 + inset + (w - inset * 2) * lvl, y + h / 2 - inset, fill)
    }
}
