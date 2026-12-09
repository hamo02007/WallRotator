package com.m7md.wallrotator

import android.content.Context
import android.content.SharedPreferences
import com.m7md.wallrotator.clock.ClockConfig
import com.m7md.wallrotator.clock.ClockFace
import com.m7md.wallrotator.clock.HandStyle

/** All settings + rotation state. Shared by the app UI and the wallpaper engine. */
class Prefs(context: Context) {
    val sp: SharedPreferences = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var running: Boolean
        get() = sp.getBoolean("running", false)
        set(v) = sp.edit().putBoolean("running", v).apply()

    var intervalMinutes: Int
        get() = sp.getInt("interval", 15)
        set(v) = sp.edit().putInt("interval", v.coerceIn(1, 1440)).apply()

    /** Change on every screen-on instead of a timer. */
    var onScreenOn: Boolean
        get() = sp.getBoolean("on_screen_on", false)
        set(v) = sp.edit().putBoolean("on_screen_on", v).apply()

    var syncMode: Boolean
        get() = sp.getBoolean("sync", true)
        set(v) = sp.edit().putBoolean("sync", v).apply()

    var shuffle: Boolean
        get() = sp.getBoolean("shuffle", false)
        set(v) = sp.edit().putBoolean("shuffle", v).apply()

    var fadeMs: Int
        get() = sp.getInt("fade", 900)
        set(v) = sp.edit().putInt("fade", v).apply()

    var clockOnHome: Boolean
        get() = sp.getBoolean("clock_home", false)
        set(v) = sp.edit().putBoolean("clock_home", v).apply()

    var nextChange: Long
        get() = sp.getLong("next", 0L)
        set(v) = sp.edit().putLong("next", v).apply()

    /** Bumped by the "change now" button; the engine listens for it. */
    fun requestChangeNow() = sp.edit().putLong("force", System.nanoTime()).apply()

    // ───────── image sets ─────────
    fun order(set: String): MutableList<String> = split(sp.getString("order_$set", ""))
    fun setOrder(set: String, ids: List<String>) = sp.edit().putString("order_$set", ids.joinToString(",")).commit()
    fun current(set: String): String? = sp.getString("cur_$set", null)
    fun setCurrent(set: String, id: String) = sp.edit().putString("cur_$set", id).commit()
    fun shown(set: String): MutableSet<String> = split(sp.getString("shown_$set", "")).toMutableSet()
    fun setShown(set: String, ids: Set<String>) = sp.edit().putString("shown_$set", ids.joinToString(",")).commit()

    fun resetCycles() {
        val e = sp.edit()
        for (s in ImageStore.ALL_SETS) e.remove("shown_$s")
        e.apply()
    }

    // ───────── clock ─────────
    var clockEnabled: Boolean
        get() = sp.getBoolean("clk_on", true)
        set(v) = sp.edit().putBoolean("clk_on", v).apply()

    fun clock(): ClockConfig = ClockConfig(
        face = ClockFace.byId(sp.getString("clk_face", null)),
        hands = HandStyle.byId(sp.getString("clk_hands", null)),
        accent = sp.getInt("clk_accent", 0),
        sizePct = sp.getInt("clk_size", 100),
        posX = sp.getInt("clk_x", 50),
        posY = sp.getInt("clk_y", 32),
        dialAlpha = sp.getInt("clk_dial", 100),
        sweep = sp.getBoolean("clk_sweep", true),
        seconds = sp.getBoolean("clk_sec", true),
        h24 = sp.getBoolean("clk_24", false),
        react = sp.getBoolean("clk_react", true),
    )

    fun saveClock(cfg: ClockConfig) {
        sp.edit()
            .putString("clk_face", cfg.face.id)
            .putString("clk_hands", cfg.hands.id)
            .putInt("clk_accent", cfg.accent)
            .putInt("clk_size", cfg.sizePct)
            .putInt("clk_x", cfg.posX)
            .putInt("clk_y", cfg.posY)
            .putInt("clk_dial", cfg.dialAlpha)
            .putBoolean("clk_sweep", cfg.sweep)
            .putBoolean("clk_sec", cfg.seconds)
            .putBoolean("clk_24", cfg.h24)
            .putBoolean("clk_react", cfg.react)
            .apply()
    }

    private fun split(s: String?): MutableList<String> =
        s.orEmpty().split(',').filter { it.isNotBlank() }.toMutableList()

    companion object {
        const val NAME = "wallrotator4"
    }
}
