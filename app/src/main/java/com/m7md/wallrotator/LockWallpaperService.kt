package com.m7md.wallrotator

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat
import com.m7md.wallrotator.clock.ClockConfig
import com.m7md.wallrotator.clock.ClockPainter
import com.m7md.wallrotator.clock.ClockSpring

/**
 * Live wallpaper: rotating images with a cross-fade + the custom lock-screen clock.
 * Nothing is drawn or scheduled while the wallpaper is invisible.
 */
class LockWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = LockEngine()

    private inner class LockEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {

        private val ctx: Context get() = this@LockWallpaperService
        private val main = Handler(Looper.getMainLooper())
        private val worker = HandlerThread("wall-decode").apply { start() }
        private val io = Handler(worker.looper)
        private val prefs = Prefs(this@LockWallpaperService)
        private val keyguard = getSystemService(KeyguardManager::class.java)
        private val painter = ClockPainter()
        private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)

        private var width = 0
        private var height = 0
        private var visible = false
        private var locked = false
        private var clock: ClockConfig = prefs.clock()
        private var battery = 80
        private var charging = false

        private val cache = LinkedHashMap<String, Bitmap>()
        private val loading = HashSet<String>()
        private var shownKey: String? = null
        private var fromKey: String? = null
        private var fading = false
        private var fadeStart = 0L

        private val compression = ClockSpring(0f, 260f, 0.62f)
        private val visibility = ClockSpring(1f, 300f, 1f)
        private var lastFrameNanos = 0L
        private var frameScheduled = false

        private val frame = Choreographer.FrameCallback { nanos ->
            frameScheduled = false
            onFrame(nanos)
        }
        private val tick = Runnable { requestFrame() }
        private val timer = Runnable { onTimer() }
        private val notificationListener: (Int) -> Unit = { updateTargets(true) }

        private val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                when (i.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        locked = true
                        updateTargets(false)
                        if (prefs.running && prefs.onScreenOn) {
                            Rotation.advanceAll(ctx)
                            showTarget(false)
                        }
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        locked = keyguard?.isKeyguardLocked ?: true
                        updateTargets(false)
                        showTarget(false)
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        locked = false
                        updateTargets(true)
                        showTarget(true)
                    }
                    Intent.ACTION_BATTERY_CHANGED -> readBattery(i)
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(false)
            locked = keyguard?.isKeyguardLocked ?: false
            prefs.sp.registerOnSharedPreferenceChangeListener(this)
            NotificationState.addListener(notificationListener)
            val f = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            ContextCompat.registerReceiver(ctx, receiver, f, ContextCompat.RECEIVER_EXPORTED)
            val sticky = ContextCompat.registerReceiver(
                ctx, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_EXPORTED,
            )
            if (sticky != null) readBattery(sticky)
            updateTargets(false)
            scheduleTimer()
        }

        override fun onDestroy() {
            prefs.sp.unregisterOnSharedPreferenceChangeListener(this)
            NotificationState.removeListener(notificationListener)
            runCatching { ctx.unregisterReceiver(receiver) }
            stopFrames()
            main.removeCallbacks(timer)
            worker.quitSafely()
            cache.clear()
            super.onDestroy()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
            super.onSurfaceChanged(holder, format, w, h)
            if (w != width || h != height) {
                width = w
                height = h
                cache.clear()
                loading.clear()
                shownKey = null
                fading = false
            }
            showTarget(false)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            stopFrames()
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            if (v) {
                locked = keyguard?.isKeyguardLocked ?: locked
                updateTargets(false)
                if (isDue()) advance() else showTarget(false)
                requestFrame()
            } else {
                stopFrames()
                if (fading) finishFade()
                compression.snap()
                visibility.snap()
            }
        }

        // ───────────── state ─────────────

        private fun readBattery(i: Intent) {
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0 && scale > 0) battery = level * 100 / scale
            val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        }

        private fun clockShown(): Boolean =
            prefs.clockEnabled && (locked || isPreview || prefs.clockOnHome)

        private fun updateTargets(animate: Boolean) {
            visibility.target = if (clockShown()) 1f else 0f
            compression.target = if (clockShown() && clock.react && NotificationState.count > 0 && locked) 1f else 0f
            if (!animate || !visible) {
                visibility.snap()
                compression.snap()
            }
            requestFrame()
        }

        override fun onSharedPreferenceChanged(sp: SharedPreferences?, key: String?) {
            val k = key ?: return
            when {
                k == "force" -> if (prefs.running) advance() else {
                    Rotation.advanceAll(ctx)
                    showTarget(true)
                }
                k == "running" || k == "interval" || k == "on_screen_on" -> scheduleTimer()
                k.startsWith("clk_") || k == "clock_home" -> {
                    clock = prefs.clock()
                    updateTargets(true)
                }
                k == "sync" || k.startsWith("order_") || k.startsWith("cur_") -> main.post { showTarget(true) }
            }
        }

        // ───────────── timer ─────────────

        private fun canRotate() = !isPreview && prefs.running && !prefs.onScreenOn

        private fun isDue(): Boolean {
            if (!canRotate()) return false
            val next = prefs.nextChange
            return next > 0 && System.currentTimeMillis() >= next - 500
        }

        private fun scheduleTimer() {
            main.removeCallbacks(timer)
            if (!canRotate()) return
            val now = System.currentTimeMillis()
            val interval = prefs.intervalMinutes * 60_000L
            var next = prefs.nextChange
            if (next <= 0 || next > now + interval) {
                next = now + interval
                prefs.nextChange = next
            }
            main.postDelayed(timer, (next - now).coerceAtLeast(500L))
        }

        private fun onTimer() {
            if (isDue()) advance() else scheduleTimer()
        }

        private fun advance() {
            prefs.nextChange = System.currentTimeMillis() + prefs.intervalMinutes * 60_000L
            Rotation.advanceAll(ctx)
            scheduleTimer()
            showTarget(visible)
        }

        // ───────────── images ─────────────

        private fun activeSet(): String = when {
            prefs.syncMode -> ImageStore.SYNC
            locked || isPreview -> ImageStore.LOCK
            else -> ImageStore.HOME
        }

        private fun showTarget(animated: Boolean) {
            if (width == 0 || height == 0) return
            val set = activeSet()
            val id = Rotation.current(ctx, set)
            val key = id?.let { "$set/$it" }
            if (key != null && !cache.containsKey(key)) {
                load(set, id, key) { showTarget(animated) }
                return
            }
            if (key == shownKey) {
                requestFrame()
                return
            }
            if (animated && visible && shownKey != null) {
                fromKey = shownKey
                shownKey = key
                fading = true
                fadeStart = SystemClock.uptimeMillis()
            } else {
                if (fading) finishFade()
                shownKey = key
                trim()
            }
            requestFrame()
        }

        private fun finishFade() {
            fading = false
            fromKey = null
            trim()
        }

        private fun load(set: String, id: String, key: String, then: () -> Unit) {
            if (!loading.add(key)) return
            val w = width
            val h = height
            io.post {
                val bmp = runCatching { BitmapUtils.loadCropped(ImageStore.file(ctx, set, id), w, h) }.getOrNull()
                main.post {
                    loading.remove(key)
                    if (bmp != null && w == width && h == height) {
                        cache[key] = bmp
                        then()
                    }
                }
            }
        }

        private fun trim() {
            val keep = setOfNotNull(shownKey, fromKey)
            val extra = cache.keys.filter { it !in keep }
            val drop = extra.size - 1
            if (drop > 0) extra.take(drop).forEach { cache.remove(it) }
        }

        // ───────────── drawing ─────────────

        private fun requestFrame() {
            if (!visible || frameScheduled) return
            main.removeCallbacks(tick)
            frameScheduled = true
            Choreographer.getInstance().postFrameCallback(frame)
        }

        private fun stopFrames() {
            main.removeCallbacks(tick)
            Choreographer.getInstance().removeFrameCallback(frame)
            frameScheduled = false
            lastFrameNanos = 0L
        }

        private fun onFrame(nanos: Long) {
            if (!visible) return
            val dt = if (lastFrameNanos == 0L) 1f / 60f else ((nanos - lastFrameNanos) / 1e9f).coerceIn(0f, 0.07f)
            lastFrameNanos = nanos
            val moving = compression.step(dt) or visibility.step(dt)

            var t = 1f
            if (fading) {
                t = ((SystemClock.uptimeMillis() - fadeStart).toFloat() / prefs.fadeMs.coerceIn(150, 4000)).coerceIn(0f, 1f)
                t = t * t * (3f - 2f * t)
            }
            draw(t)
            if (fading && t >= 1f) finishFade()

            val clockVisible = visibility.value > 0.01f
            if (fading || moving || (clockVisible && clock.needsFrames)) {
                requestFrame()
                return
            }
            lastFrameNanos = 0L
            if (clockVisible) {
                val now = System.currentTimeMillis()
                val delay = if (clock.seconds) 1000 - now % 1000 else 60_000 - now % 60_000
                main.postDelayed(tick, delay + 15)
            }
        }

        private fun draw(fadeT: Float) {
            val holder = surfaceHolder
            val canvas: Canvas = try {
                if (Build.VERSION.SDK_INT >= 26) holder.lockHardwareCanvas() else holder.lockCanvas()
            } catch (_: Throwable) {
                runCatching { holder.lockCanvas() }.getOrNull()
            } ?: return
            try {
                canvas.drawColor(Color.BLACK)
                val target = shownKey?.let { cache[it] }
                if (fading) {
                    fromKey?.let { cache[it] }?.let {
                        bitmapPaint.alpha = 255
                        canvas.drawBitmap(it, 0f, 0f, bitmapPaint)
                    }
                    if (target != null) {
                        bitmapPaint.alpha = (fadeT * 255).toInt()
                        canvas.drawBitmap(target, 0f, 0f, bitmapPaint)
                    }
                    bitmapPaint.alpha = 255
                } else if (target != null) {
                    canvas.drawBitmap(target, 0f, 0f, bitmapPaint)
                }
                if (visibility.value > 0.01f) {
                    painter.draw(
                        canvas, width, height, clock, System.currentTimeMillis(), battery, charging,
                        compression.value, visibility.value,
                    )
                }
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
        }
    }
}
