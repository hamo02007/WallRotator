package com.m7md.wallrotator

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        if (!Prefs(app).running) return
        val pending = goAsync()
        Thread {
            try {
                Scheduler.scheduleNext(app)
                WallpaperChanger.changeNext(app)
            } catch (_: Throwable) {
            } finally {
                pending.finish()
            }
        }.start()
    }
}
