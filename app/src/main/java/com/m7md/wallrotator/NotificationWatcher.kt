package com.m7md.wallrotator

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import java.util.concurrent.CopyOnWriteArrayList

/** Process-wide notification count shared with the wallpaper engine. */
object NotificationState {
    @Volatile
    var count: Int = 0
        private set

    @Volatile
    var connected: Boolean = false

    private val listeners = CopyOnWriteArrayList<(Int) -> Unit>()
    private val main = Handler(Looper.getMainLooper())

    fun publish(value: Int) {
        val old = count
        count = value.coerceAtLeast(0)
        if ((old > 0) != (count > 0)) main.post { listeners.forEach { it(count) } }
    }

    fun addListener(l: (Int) -> Unit) = listeners.add(l)
    fun removeListener(l: (Int) -> Unit) = listeners.remove(l)

    fun isGranted(c: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(c).contains(c.packageName)
}

/** Counts notifications that really show on the lock screen (no content is read). */
class NotificationWatcher : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private val recount = Runnable { NotificationState.publish(countVisible()) }

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationState.connected = true
        NotificationState.publish(countVisible())
    }

    override fun onListenerDisconnected() {
        NotificationState.connected = false
        NotificationState.publish(0)
        super.onListenerDisconnected()
        NotificationListenerService.requestRebind(ComponentName(this, NotificationWatcher::class.java))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = schedule()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = schedule()

    private fun schedule() {
        handler.removeCallbacks(recount)
        handler.postDelayed(recount, 150L)
    }

    private fun countVisible(): Int {
        val active = try {
            activeNotifications ?: return 0
        } catch (_: Throwable) {
            return 0
        }
        val ranking = try {
            currentRanking
        } catch (_: Throwable) {
            null
        }
        val r = NotificationListenerService.Ranking()
        return active.count { sbn ->
            val n = sbn.notification
            val ongoing = sbn.isOngoing || (n.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
            val summary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            val secret = n.visibility == Notification.VISIBILITY_SECRET
            val media = n.category == Notification.CATEGORY_TRANSPORT
            val hasRank = ranking?.getRanking(sbn.key, r) == true
            val low = hasRank && (r.importance <= NotificationManager.IMPORTANCE_MIN || r.isAmbient)
            sbn.packageName != packageName && !ongoing && !summary && !secret && !media && !low
        }
    }
}

object NotificationListenerServiceHelper {
    fun rebind(c: Context) {
        runCatching {
            NotificationListenerService.requestRebind(ComponentName(c, NotificationWatcher::class.java))
        }
    }
}
