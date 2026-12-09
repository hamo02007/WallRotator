package com.m7md.wallrotator.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import com.m7md.wallrotator.clock.ClockConfig
import com.m7md.wallrotator.clock.ClockPainter
import com.m7md.wallrotator.clock.ClockSpring
import kotlin.math.max

/** Live preview of the lock screen: wallpaper + the exact clock painter used by the engine. */
class ClockPreviewView(context: Context) : View(context) {

    var config: ClockConfig = ClockConfig()
        set(v) {
            field = v
            invalidate()
        }
    var wallpaper: Bitmap? = null
        set(v) {
            field = v
            invalidate()
        }
    var battery = 80
    var notifications = false
        set(v) {
            field = v
            spring.target = if (v && config.react) 1f else 0f
            lastNanos = 0L
            invalidate()
        }

    private val painter = ClockPainter()
    private val spring = ClockSpring(0f, 220f, 0.62f)
    private val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val clip = Path()
    private val rect = RectF()
    private val matrixTmp = Matrix()
    private val notifPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var lastNanos = 0L
    private val tick = Runnable { invalidate() }

    override fun onDraw(canvas: Canvas) {
        val w = width
        val h = height
        if (w == 0 || h == 0) return
        val now = System.nanoTime()
        val dt = if (lastNanos == 0L) 1f / 60f else ((now - lastNanos) / 1e9f).coerceIn(0f, 0.07f)
        lastNanos = now
        val moving = spring.step(dt)

        val r = w * 0.08f
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        val save = canvas.save()
        canvas.clipPath(clip)
        canvas.drawColor(0xFF15151A.toInt())
        wallpaper?.let { b ->
            val s = max(w.toFloat() / b.width, h.toFloat() / b.height)
            matrixTmp.setScale(s, s)
            matrixTmp.postTranslate((w - b.width * s) / 2f, (h - b.height * s) / 2f)
            canvas.drawBitmap(b, matrixTmp, bmpPaint)
        }
        painter.draw(canvas, w, h, config, System.currentTimeMillis(), battery, false, spring.value, 1f)
        if (notifications) {
            notifPaint.color = 0xCC2A2A2E.toInt()
            for (i in 0 until 2) {
                rect.set(w * 0.06f, h * (0.55f + i * 0.1f), w * 0.94f, h * (0.63f + i * 0.1f))
                canvas.drawRoundRect(rect, w * 0.04f, w * 0.04f, notifPaint)
            }
        }
        canvas.restoreToCount(save)

        removeCallbacks(tick)
        if (moving || config.needsFrames) {
            postInvalidateOnAnimation()
        } else {
            lastNanos = 0L
            val ms = System.currentTimeMillis()
            postDelayed(tick, 1000 - ms % 1000 + 10)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}

/** Static thumbnail of one face for the picker. */
class FaceThumbView(context: Context) : View(context) {
    var config: ClockConfig = ClockConfig()
        set(v) {
            field = v
            invalidate()
        }
    var selectedFace = false
        set(v) {
            field = v
            invalidate()
        }
    private val painter = ClockPainter()
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF222226.toInt() }
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val s = width.toFloat()
        rect.set(2f, 2f, s - 2f, height - 2f)
        canvas.drawRoundRect(rect, s * 0.12f, s * 0.12f, bg)
        val save = canvas.save()
        canvas.translate(s * 0.06f, (height - s * 0.88f) / 2f)
        painter.drawThumbnail(canvas, s * 0.88f, config)
        canvas.restoreToCount(save)
        border.strokeWidth = if (selectedFace) s * 0.04f else s * 0.01f
        border.color = if (selectedFace) Ui.GOLD else Color.argb(60, 255, 255, 255)
        canvas.drawRoundRect(rect, s * 0.12f, s * 0.12f, border)
    }
}
