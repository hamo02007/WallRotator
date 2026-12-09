package com.m7md.wallrotator.ui

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.m7md.wallrotator.LockWallpaperService
import com.m7md.wallrotator.NotificationState
import com.m7md.wallrotator.NotificationWatcher

/** One-tap setup for the live wallpaper and the special permissions. */
class SetupPage(private val activity: AppCompatActivity) {

    private val c = activity
    private lateinit var wallStatus: TextView
    private lateinit var notifStatus: TextView
    private lateinit var batteryStatus: TextView

    fun build(): View {
        val col = Ui.column(c)
        val pad = Ui.dp(c, 16)
        col.setPadding(pad, pad, pad, Ui.dp(c, 40))
        col.addView(Ui.header(c, "الإعداد"))
        col.addView(Ui.hint(c, "اعمل الخطوات دي مرة واحدة بالترتيب"))

        val wall = Ui.card(c)
        wall.addView(Ui.title(c, "1. الخلفية الحية"))
        wall.addView(Ui.hint(c, "التطبيق بيرسم الخلفيات والساعة بنفسه. لو سألك، اختار «الشاشة الرئيسية وشاشة القفل»."))
        wallStatus = Ui.title(c, "")
        wall.addView(wallStatus, Ui.lp(c, 8))
        wall.addView(Ui.button(c, "تعيين كخلفية حية") { openWallpaperPicker() }, Ui.lp(c, 8))
        col.addView(wall, Ui.lp(c, 14))

        val notif = Ui.card(c)
        notif.addView(Ui.title(c, "2. إذن الإشعارات"))
        notif.addView(Ui.hint(c, "علشان الساعة تطلع لفوق وتصغر لما توصل إشعارات. التطبيق بيعرف عددها بس ومش بيقرا محتواها.\n\nلو الخيار رمادي ومكتوب «إعداد مقيّد»: اضغط الزرار التاني، ومن ⋮ اختار «السماح بالإعدادات المقيّدة»، وارجع فعّل الإذن."))
        notifStatus = Ui.title(c, "")
        notif.addView(notifStatus, Ui.lp(c, 8))
        notif.addView(Ui.button(c, "افتح إذن الإشعارات") { openNotificationAccess() }, Ui.lp(c, 8))
        notif.addView(Ui.button(c, "السماح بالإعدادات المقيّدة (معلومات التطبيق)", filled = false) { openAppDetails() }, Ui.lp(c, 6))
        col.addView(notif, Ui.lp(c, 14))

        val battery = Ui.card(c)
        battery.addView(Ui.title(c, "3. البطارية"))
        battery.addView(Ui.hint(c, "على شاومي وريدمي: ألغي قيود البطارية، وفعّل «التشغيل التلقائي» من معلومات التطبيق. الخلفية بتقف لوحدها لما الشاشة تتقفل فمش هتصرف بطارية."))
        batteryStatus = Ui.title(c, "")
        battery.addView(batteryStatus, Ui.lp(c, 8))
        battery.addView(Ui.button(c, "إلغاء قيود البطارية") { openBattery() }, Ui.lp(c, 8))
        col.addView(battery, Ui.lp(c, 14))

        val note = Ui.card(c)
        note.addView(Ui.title(c, "عن ساعة النظام"))
        note.addView(Ui.hint(c, "أندرويد مش بيسمح لأي تطبيق يخفي ساعة القفل الأصلية، فهتفضل ظاهرة. صغّرها من إعدادات شاشة القفل لو موبايلك بيسمح، أو حرّك ساعتنا بشريط المكان."))
        col.addView(note, Ui.lp(c, 14))

        refresh()
        return col
    }

    fun refresh() {
        wallStatus.text = if (liveWallpaperActive(c)) "✅ مفعّلة" else "⚠️ مش مفعّلة"
        notifStatus.text = if (NotificationState.isGranted(c)) "✅ مفعّل" else "⚠️ مقفول"
        val pm = c.getSystemService(PowerManager::class.java)
        batteryStatus.text = if (pm.isIgnoringBatteryOptimizations(c.packageName)) "✅ من غير قيود" else "⚠️ عليه قيود"
    }

    private fun openWallpaperPicker() {
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(c, LockWallpaperService::class.java),
        )
        if (!tryStart(direct) && !tryStart(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))) {
            toast("افتح إعدادات الخلفية واختار «دوّارة الخلفيات» من الخلفيات الحية")
        }
    }

    private fun openNotificationAccess() {
        val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tryStart(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(c, NotificationWatcher::class.java).flattenToString(),
                ),
            )
        } else {
            false
        }
        if (!ok && !tryStart(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))) openAppDetails()
    }

    private fun openAppDetails() {
        tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", c.packageName, null)))
    }

    @SuppressLint("BatteryLife")
    private fun openBattery() {
        if (!tryStart(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + c.packageName)))) {
            tryStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun tryStart(i: Intent): Boolean = try {
        c.startActivity(i)
        true
    } catch (_: Exception) {
        false
    }

    private fun toast(s: String) = Toast.makeText(c, s, Toast.LENGTH_LONG).show()

    companion object {
        fun liveWallpaperActive(c: Context): Boolean {
            val info = runCatching { WallpaperManager.getInstance(c).wallpaperInfo }.getOrNull() ?: return false
            return info.packageName == c.packageName
        }
    }
}
