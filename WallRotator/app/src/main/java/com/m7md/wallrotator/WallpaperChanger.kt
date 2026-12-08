package com.m7md.wallrotator

import android.app.WallpaperManager
import android.content.Context

object WallpaperChanger {
    private val lock = Any()

    /** بيغيّر الخلفية للصورة اللي عليها الدور. بيرجع true لو نجح */
    fun changeNext(context: Context): Boolean = synchronized(lock) {
        val c = context.applicationContext
        val p = Prefs(c)
        val wm = WallpaperManager.getInstance(c)
        val (w, h) = BitmapUtils.wallpaperSize(c)

        if (p.syncMode) {
            apply(c, p, wm, ImageStore.SYNC, w, h,
                WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        } else {
            // الرئيسية الأول وبعدين القفل علشان القفل يفضل مستقل
            val home = apply(c, p, wm, ImageStore.HOME, w, h, WallpaperManager.FLAG_SYSTEM)
            val lockOk = apply(c, p, wm, ImageStore.LOCK, w, h, WallpaperManager.FLAG_LOCK)
            home || lockOk
        }
    }

    private fun apply(
        c: Context, p: Prefs, wm: WallpaperManager,
        set: String, w: Int, h: Int, which: Int
    ): Boolean {
        val id = pickNext(c, p, set) ?: return false
        return try {
            val raw = BitmapUtils.decodeFileFor(ImageStore.imageFile(c, set, id), w, h) ?: return false
            val bmp = BitmapUtils.centerCrop(raw, w, h)
            if (bmp !== raw) raw.recycle()
            wm.setBitmap(bmp, null, true, which)
            bmp.recycle()
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * بالترتيب: الصورة اللي بعد آخر واحدة اتعرضت.
     * عشوائي: صورة لسه ماتعرضتش في الدورة دي، ولما الدورة تخلص تبدأ دورة جديدة
     * (ومن غير ما أول صورة فيها تبقى نفس آخر صورة في اللي قبلها).
     */
    private fun pickNext(c: Context, p: Prefs, set: String): String? {
        val ids = ImageStore.list(c, set)
        if (ids.isEmpty()) return null
        val last = p.last(set)

        val next = if (!p.shuffle) {
            val i = ids.indexOf(last) // -1 لو مش موجودة → نبدأ من الأول
            ids[(i + 1) % ids.size]
        } else {
            val shown = p.shown(set).filter { it in ids }.toMutableSet()
            var pool = ids.filter { it !in shown }
            if (pool.isEmpty()) {
                shown.clear()
                pool = ids.filter { it != last }.ifEmpty { ids }
            }
            val pick = pool.random()
            shown.add(pick)
            p.setShown(set, shown)
            pick
        }
        p.setLast(set, next)
        return next
    }
}
