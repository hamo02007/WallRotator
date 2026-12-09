package com.m7md.wallrotator

import android.content.Context

/** Sequential or no-repeat shuffle selection of the next image. */
object Rotation {
    private val lock = Any()

    fun current(c: Context, set: String): String? {
        val ids = ImageStore.list(c, set)
        val cur = Prefs(c).current(set)
        return if (cur != null && cur in ids) cur else ids.firstOrNull()
    }

    fun advanceAll(c: Context) {
        val p = Prefs(c)
        if (p.syncMode) {
            next(c, p, ImageStore.SYNC)
        } else {
            next(c, p, ImageStore.HOME)
            next(c, p, ImageStore.LOCK)
        }
    }

    fun next(c: Context, p: Prefs, set: String): String? {
        synchronized(lock) {
            val ids = ImageStore.list(c, set)
            if (ids.isEmpty()) return null
            val last = p.current(set)
            val pick: String
            if (!p.shuffle) {
                val i = ids.indexOf(last)
                pick = ids[(i + 1) % ids.size]
            } else {
                val shown = p.shown(set).filter { it in ids }.toMutableSet()
                if (last != null && last in ids) shown.add(last)
                var pool = ids.filter { it !in shown }
                if (pool.isEmpty()) {
                    shown.clear()
                    pool = ids.filter { it != last }.ifEmpty { ids }
                }
                pick = pool.random()
                shown.add(pick)
                p.setShown(set, shown)
            }
            p.setCurrent(set, pick)
            return pick
        }
    }
}
