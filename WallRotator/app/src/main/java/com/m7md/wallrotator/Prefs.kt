package com.m7md.wallrotator

import android.content.Context

/** كل الإعدادات وحالة الدورة محفوظة هنا علشان تفضل بعد قفل التطبيق أو إعادة التشغيل */
class Prefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("wall_prefs", Context.MODE_PRIVATE)

    var intervalMinutes: Int
        get() = sp.getInt("interval", 15)
        set(v) { sp.edit().putInt("interval", v).apply() }

    var syncMode: Boolean
        get() = sp.getBoolean("sync", true)
        set(v) { sp.edit().putBoolean("sync", v).apply() }

    var shuffle: Boolean
        get() = sp.getBoolean("shuffle", false)
        set(v) { sp.edit().putBoolean("shuffle", v).apply() }

    var running: Boolean
        get() = sp.getBoolean("running", false)
        set(v) { sp.edit().putBoolean("running", v).commit() }

    var nextChange: Long
        get() = sp.getLong("next", 0L)
        set(v) { sp.edit().putLong("next", v).apply() }

    fun order(set: String): MutableList<String> =
        split(sp.getString("order_$set", "")).toMutableList()

    fun setOrder(set: String, ids: List<String>) {
        sp.edit().putString("order_$set", ids.joinToString(",")).commit()
    }

    fun last(set: String): String? = sp.getString("last_$set", null)

    fun setLast(set: String, id: String) {
        sp.edit().putString("last_$set", id).commit()
    }

    /** الصور اللي اتعرضت في الدورة العشوائية الحالية */
    fun shown(set: String): MutableSet<String> =
        split(sp.getString("shown_$set", "")).toMutableSet()

    fun setShown(set: String, ids: Set<String>) {
        sp.edit().putString("shown_$set", ids.joinToString(",")).commit()
    }

    fun resetCycles() {
        val e = sp.edit()
        for (s in ImageStore.ALL_SETS) e.remove("shown_$s")
        e.commit()
    }

    fun resetSet(set: String) {
        sp.edit().remove("shown_$set").remove("last_$set").commit()
    }

    private fun split(s: String?): List<String> =
        s.orEmpty().split(',').filter { it.isNotBlank() }
}
