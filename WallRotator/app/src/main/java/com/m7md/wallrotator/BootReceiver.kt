package com.m7md.wallrotator

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** بعد إعادة تشغيل الموبايل أو تحديث التطبيق بنرجّع الجدولة تاني */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Prefs(context).running) Scheduler.scheduleNext(context)
    }
}
