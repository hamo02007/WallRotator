package com.m7md.wallrotator.ui

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.InputType
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.m7md.wallrotator.ImageStore
import com.m7md.wallrotator.Prefs
import java.util.Collections
import java.util.Date
import java.util.concurrent.Executors

/** Image library + rotation settings. */
class WallpapersPage(private val activity: AppCompatActivity, private val pickImages: () -> Unit) {

    private val c = activity
    private val prefs = Prefs(c)
    private val io = Executors.newSingleThreadExecutor()
    private var homeTab = true
    private val adapter = ImagesAdapter()
    private lateinit var counter: TextView
    private lateinit var status: TextView
    private lateinit var startButton: MaterialButton
    private lateinit var screenToggle: View
    private lateinit var grid: RecyclerView

    fun currentSet(): String = when {
        prefs.syncMode -> ImageStore.SYNC
        homeTab -> ImageStore.HOME
        else -> ImageStore.LOCK
    }

    fun build(): View {
        val col = Ui.column(c)
        val pad = Ui.dp(c, 16)
        col.setPadding(pad, pad, pad, Ui.dp(c, 40))
        col.addView(Ui.header(c, "دوّارة الخلفيات"))
        col.addView(Ui.hint(c, "خلفيات بتتبدّل لوحدها بـ Fade ناعم، مع ساعة قفل بتصممها بنفسك"))

        // status + start
        val top = Ui.card(c)
        status = Ui.title(c, "")
        top.addView(status)
        val btns = Ui.row(c)
        startButton = Ui.button(c, "ابدأ") { toggleRunning() }
        btns.addView(startButton, LinearLayout.LayoutParams(0, Ui.dp(c, 54), 1f))
        btns.addView(Ui.button(c, "غيّر دلوقتي", filled = false) { changeNow() },
            LinearLayout.LayoutParams(0, Ui.dp(c, 54), 1f).apply { marginStart = Ui.dp(c, 10) })
        top.addView(btns, Ui.lp(c, 12))
        col.addView(top, Ui.lp(c, 14))

        // timing
        val timing = Ui.card(c)
        timing.addView(Ui.title(c, "غيّر الخلفية كل"))
        val selected = if (prefs.onScreenOn) "screen" else prefs.intervalMinutes.toString()
        val options = listOf("1" to "دقيقة", "5" to "5 د", "15" to "15 د", "30" to "30 د", "60" to "ساعة", "180" to "3 ساعات", "screen" to "كل فتح للشاشة")
        timing.addView(Ui.chips(c, options, selected) { id ->
            if (id == "screen") {
                prefs.onScreenOn = true
            } else {
                prefs.onScreenOn = false
                prefs.intervalMinutes = id.toInt()
                prefs.nextChange = 0L
            }
            refreshStatus()
        }, Ui.lp(c, 8))
        val customRow = Ui.row(c)
        val input = EditText(c).apply {
            hint = "مدة تانية بالدقايق"
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(Ui.TEXT)
            setHintTextColor(Ui.MUTED)
        }
        customRow.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        customRow.addView(Ui.button(c, "تطبيق", filled = false) {
            val v = input.text.toString().trim().toIntOrNull()
            if (v == null || v !in 1..1440) {
                toast("اكتب رقم من 1 لـ 1440")
            } else {
                prefs.onScreenOn = false
                prefs.intervalMinutes = v
                prefs.nextChange = 0L
                toast("هتتغير كل $v دقيقة")
                refreshStatus()
            }
        })
        timing.addView(customRow, Ui.lp(c, 6))
        timing.addView(Ui.hint(c, "مدة الـ Fade"), Ui.lp(c, 8))
        timing.addView(Ui.slider(c, 300f, 3000f, prefs.fadeMs.toFloat(), 100f, " ms") { prefs.fadeMs = it.toInt() })
        col.addView(timing, Ui.lp(c, 14))

        // order + sync
        val mode = Ui.card(c)
        mode.addView(Ui.title(c, "ترتيب العرض"))
        mode.addView(Ui.chips(c, listOf("seq" to "بالترتيب", "shuffle" to "عشوائي من غير تكرار"), if (prefs.shuffle) "shuffle" else "seq") {
            prefs.shuffle = it == "shuffle"
            prefs.resetCycles()
        }, Ui.lp(c, 8))
        mode.addView(Ui.switchRow(c, "نفس الصور للشاشتين (مزامنة)", prefs.syncMode) {
            prefs.syncMode = it
            prefs.resetCycles()
            screenToggle.visibility = if (it) View.GONE else View.VISIBLE
            refreshImages()
        }, Ui.lp(c, 10))
        col.addView(mode, Ui.lp(c, 14))

        // images
        val imgs = Ui.card(c)
        val toggle = MaterialButtonToggleGroup(c).apply {
            isSingleSelection = true
            isSelectionRequired = true
        }
        val homeBtn = Ui.button(c, "الشاشة الرئيسية", filled = false) {}.apply { id = View.generateViewId() }
        val lockBtn = Ui.button(c, "شاشة القفل", filled = false) {}.apply { id = View.generateViewId() }
        toggle.addView(homeBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        toggle.addView(lockBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        toggle.check(homeBtn.id)
        toggle.addOnButtonCheckedListener { _, id, checked ->
            if (checked) {
                homeTab = id == homeBtn.id
                refreshImages()
            }
        }
        screenToggle = toggle
        toggle.visibility = if (prefs.syncMode) View.GONE else View.VISIBLE
        imgs.addView(toggle)
        val head = Ui.row(c)
        head.addView(Ui.title(c, "الصور"), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        counter = TextView(c).apply {
            textSize = 14f
            setTextColor(Ui.GOLD)
        }
        head.addView(counter)
        imgs.addView(head, Ui.lp(c, 10))
        imgs.addView(Ui.hint(c, "من 3 لـ 100 صورة • اضغط مطوّل على صورة واسحبها علشان ترتّبها"))
        val actions = Ui.row(c)
        actions.addView(Ui.button(c, "إضافة صور") { pickImages() }, LinearLayout.LayoutParams(0, Ui.dp(c, 52), 1f))
        actions.addView(Ui.button(c, "مسح الكل", filled = false) {
            ImageStore.clear(c, currentSet())
            refreshImages()
            stopIfInvalid()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(c, 52)).apply { marginStart = Ui.dp(c, 8) })
        imgs.addView(actions, Ui.lp(c, 10))

        grid = RecyclerView(c)
        grid.layoutManager = GridLayoutManager(c, 3)
        grid.adapter = adapter
        grid.isNestedScrollingEnabled = false
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.START or ItemTouchHelper.END, 0,
        ) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                val from = vh.bindingAdapterPosition
                val to = target.bindingAdapterPosition
                if (from < 0 || to < 0) return false
                Collections.swap(adapter.items, from, to)
                adapter.notifyItemMoved(from, to)
                return true
            }

            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {}

            override fun clearView(rv: RecyclerView, vh: RecyclerView.ViewHolder) {
                super.clearView(rv, vh)
                prefs.setOrder(currentSet(), adapter.items.toList())
                adapter.notifyItemRangeChanged(0, adapter.items.size)
            }
        }).attachToRecyclerView(grid)
        imgs.addView(grid, Ui.lp(c, 10))
        col.addView(imgs, Ui.lp(c, 14))

        refreshImages()
        refreshStatus()
        return col
    }

    fun onImagesPicked(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val set = currentSet()
        toast("بجهّز ${uris.size} صورة…")
        io.execute {
            val added = ImageStore.import(c, set, uris) { _, _ -> }
            activity.runOnUiThread {
                refreshImages()
                val skipped = uris.size - added
                toast(if (skipped > 0) "اتضاف $added (الحد الأقصى ${ImageStore.MAX})" else "اتضاف $added صورة")
            }
        }
    }

    fun refreshStatus() {
        if (prefs.running) {
            status.text = when {
                prefs.onScreenOn -> "شغّال • بتتغير مع كل فتح للشاشة"
                prefs.nextChange > 0 -> "شغّال • كل ${prefs.intervalMinutes} دقيقة • الجاي " +
                    DateFormat.getTimeFormat(c).format(Date(prefs.nextChange))
                else -> "شغّال • كل ${prefs.intervalMinutes} دقيقة"
            }
            startButton.text = "إيقاف"
        } else {
            status.text = "متوقف"
            startButton.text = "ابدأ"
        }
    }

    private fun refreshImages() {
        adapter.set = currentSet()
        adapter.items.clear()
        adapter.items.addAll(ImageStore.list(c, adapter.set))
        @Suppress("NotifyDataSetChanged")
        adapter.notifyDataSetChanged()
        val n = adapter.items.size
        counter.text = "$n / ${ImageStore.MAX}"
        counter.setTextColor(if (n < ImageStore.MIN) 0xFFFF7A7A.toInt() else Ui.GOLD)
    }

    private fun validationError(): String? {
        val sets = if (prefs.syncMode) listOf(ImageStore.SYNC to "الصور") else listOf(ImageStore.HOME to "الشاشة الرئيسية", ImageStore.LOCK to "شاشة القفل")
        for ((s, name) in sets) {
            val n = ImageStore.count(c, s)
            if (n < ImageStore.MIN) return "$name محتاجة ${ImageStore.MIN} صور على الأقل (عندك $n)"
        }
        return null
    }

    private fun toggleRunning() {
        if (prefs.running) {
            prefs.running = false
        } else {
            val err = validationError()
            if (err != null) {
                toast(err)
                return
            }
            prefs.nextChange = System.currentTimeMillis() + prefs.intervalMinutes * 60_000L
            prefs.running = true
            if (!SetupPage.liveWallpaperActive(c)) {
                toast("فعّل الخلفية الحية من تبويب الإعداد")
            }
        }
        refreshStatus()
    }

    private fun changeNow() {
        val err = validationError()
        if (err != null) {
            toast(err)
            return
        }
        if (prefs.running) prefs.nextChange = System.currentTimeMillis() + prefs.intervalMinutes * 60_000L
        prefs.requestChangeNow()
        refreshStatus()
        toast("اتغيّرت ✨")
    }

    private fun stopIfInvalid() {
        if (prefs.running && validationError() != null) {
            prefs.running = false
            refreshStatus()
            toast("وقّفت التبديل لأن الصور أقل من 3")
        }
    }

    private fun toast(s: String) = Toast.makeText(c, s, Toast.LENGTH_SHORT).show()

    private inner class ImagesAdapter : RecyclerView.Adapter<ImagesAdapter.VH>() {
        val items = ArrayList<String>()
        var set = ImageStore.SYNC

        inner class VH(val root: FrameLayout, val img: ImageView, val num: TextView, val del: TextView) : RecyclerView.ViewHolder(root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val root = FrameLayout(c)
            val size = (parent.width.takeIf { it > 0 } ?: c.resources.displayMetrics.widthPixels) / 3
            root.layoutParams = RecyclerView.LayoutParams(size, size * 16 / 9)
            val pad = Ui.dp(c, 3)
            root.setPadding(pad, pad, pad, pad)
            val img = ImageView(c).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                clipToOutline = true
                background = GradientDrawable().apply {
                    cornerRadius = Ui.dp(c, 12).toFloat()
                    setColor(0xFF222226.toInt())
                }
            }
            root.addView(img, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            val num = TextView(c).apply {
                setTextColor(Color.BLACK)
                textSize = 11f
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = Ui.dp(c, 12).toFloat()
                    setColor(Ui.GOLD)
                }
            }
            root.addView(num, FrameLayout.LayoutParams(Ui.dp(c, 24), Ui.dp(c, 22), Gravity.TOP or Gravity.START).apply {
                setMargins(Ui.dp(c, 6), Ui.dp(c, 6), 0, 0)
            })
            val del = TextView(c).apply {
                text = "✕"
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0xB3000000.toInt())
                }
            }
            root.addView(del, FrameLayout.LayoutParams(Ui.dp(c, 28), Ui.dp(c, 28), Gravity.TOP or Gravity.END).apply {
                setMargins(0, Ui.dp(c, 6), Ui.dp(c, 6), 0)
            })
            return VH(root, img, num, del)
        }

        override fun getItemCount() = items.size

        override fun onBindViewHolder(h: VH, position: Int) {
            val id = items[position]
            h.num.text = (position + 1).toString()
            h.img.setImageDrawable(null)
            h.img.tag = id
            val s = set
            io.execute {
                val bmp = BitmapFactory.decodeFile(ImageStore.thumb(c, s, id).path)
                activity.runOnUiThread { if (h.img.tag == id) h.img.setImageBitmap(bmp) }
            }
            h.del.setOnClickListener {
                val p = h.bindingAdapterPosition
                if (p < 0) return@setOnClickListener
                ImageStore.remove(c, set, items[p])
                refreshImages()
                stopIfInvalid()
            }
        }
    }
}
