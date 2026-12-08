package com.m7md.wallrotator

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object Scheduler {
    private const val REQ = 4201
    private const val ACTION = "com.m7md.wallrotator.CHANGE"

    private fun pending(c: Context): PendingIntent =
        PendingIntent.getBroadcast(
            c, REQ,
            Intent(c, AlarmReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /**
     * بنستخدم RTC (مش WAKEUP) علشان مانصحّيش الموبايل وهو نايم ونصرف بطارية:
     * والشاشة شغالة بيتغير في معاده، ولو مقفولة بيتغير أول ما تفتحها.
     */
    fun scheduleNext(context: Context) {
        val c = context.applicationContext
        val p = Prefs(c)
        if (!p.running) return
        val am = c.getSystemService(AlarmManager::class.java)
        val at = System.currentTimeMillis() + p.intervalMinutes * 60_000L
        p.nextChange = at
        val pi = pending(c)
        am.cancel(pi)
        val canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        try {
            if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC, at, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC, at, pi)
        }
    }

    fun cancel(context: Context) {
        val c = context.applicationContext
        c.getSystemService(AlarmManager::class.java).cancel(pending(c))
        Prefs(c).nextChange = 0L
    }
}
