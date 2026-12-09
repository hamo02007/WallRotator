package com.m7md.wallrotator

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** Copies picked images into app storage so they survive deletion from the gallery. */
object ImageStore {
    const val SYNC = "sync"
    const val HOME = "home"
    const val LOCK = "lock"
    val ALL_SETS = listOf(SYNC, HOME, LOCK)
    const val MIN = 3
    const val MAX = 100

    private const val MAX_DIM = 2560

    private fun dir(c: Context, set: String) = File(c.filesDir, "img/$set").apply { mkdirs() }
    private fun thumbDir(c: Context, set: String) = File(c.filesDir, "thumb/$set").apply { mkdirs() }

    fun file(c: Context, set: String, id: String) = File(dir(c, set), "$id.jpg")
    fun thumb(c: Context, set: String, id: String) = File(thumbDir(c, set), "$id.jpg")

    fun list(c: Context, set: String): List<String> = Prefs(c).order(set).filter { file(c, set, it).exists() }

    fun count(c: Context, set: String) = list(c, set).size

    /** Returns how many images were added. */
    fun import(c: Context, set: String, uris: List<Uri>, progress: (Int, Int) -> Unit): Int {
        val prefs = Prefs(c)
        val order = list(c, set).toMutableList()
        val todo = uris.take((MAX - order.size).coerceAtLeast(0))
        var added = 0
        todo.forEachIndexed { i, uri ->
            progress(i, todo.size)
            val id = UUID.randomUUID().toString().replace("-", "").take(16)
            try {
                val full = BitmapUtils.decodeUri(c, uri, MAX_DIM) ?: return@forEachIndexed
                FileOutputStream(file(c, set, id)).use { full.compress(Bitmap.CompressFormat.JPEG, 93, it) }
                val small = BitmapUtils.centerCrop(full, 216, 384)
                FileOutputStream(thumb(c, set, id)).use { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                if (small !== full) small.recycle()
                full.recycle()
                order.add(id)
                added++
            } catch (_: Throwable) {
                file(c, set, id).delete()
                thumb(c, set, id).delete()
            }
        }
        progress(todo.size, todo.size)
        prefs.setOrder(set, order)
        return added
    }

    fun remove(c: Context, set: String, id: String) {
        file(c, set, id).delete()
        thumb(c, set, id).delete()
        val p = Prefs(c)
        p.setOrder(set, p.order(set).filter { it != id })
    }

    fun clear(c: Context, set: String) {
        dir(c, set).listFiles()?.forEach { it.delete() }
        thumbDir(c, set).listFiles()?.forEach { it.delete() }
        Prefs(c).setOrder(set, emptyList())
    }
}
