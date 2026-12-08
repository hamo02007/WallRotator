package com.m7md.wallrotator

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateFormat
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Date
import kotlin.math.ceil
import kotlin.math.min

class MainActivity : AppCompatActivity() {

    private lateinit var p: Prefs
    private lateinit var thumbs: ThumbLoader
    private lateinit var adapter: ImageAdapter
    private var homeTab = true
    private var span = 3

    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var statusDetail: TextView
    private lateinit var btnStart: MaterialButton
    private lateinit var btnNow: MaterialButton
    private lateinit var switchSync: MaterialSwitch
    private lateinit var syncHint: TextView
    private lateinit var toggleOrder: MaterialButtonToggleGroup
    private lateinit var orderHint: TextView
    private lateinit var intervalLayout: TextInputLayout
    private lateinit var editInterval: TextInputEditText
    private lateinit var toggleScreen: MaterialButtonToggleGroup
    private lateinit var imagesTitle: TextView
    private lateinit var counter: TextView
    private lateinit var btnAdd: MaterialButton
    private lateinit var btnClear: MaterialButton
    private lateinit var recycler: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var loading: View
    private lateinit var loadingText: TextView

    private val picker =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (!uris.isNullOrEmpty()) importImages(uris)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        p = Prefs(this)
        thumbs = ThumbLoader(this)
        homeTab = savedInstanceState?.getBoolean("homeTab", true) ?: true

        bindViews()
        setupRecycler()
        setupControls()
        refreshAll()
        if (savedInstanceState == null) animateIn()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("homeTab", homeTab)
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    override fun onDestroy() {
        thumbs.shutdown()
        super.onDestroy()
    }

    // ───────────────────────── views ─────────────────────────

    private fun bindViews() {
        statusDot = findViewById(R.id.statusDot)
        statusText = findViewById(R.id.statusText)
        statusDetail = findViewById(R.id.statusDetail)
        btnStart = findViewById(R.id.btnStart)
        btnNow = findViewById(R.id.btnNow)
        switchSync = findViewById(R.id.switchSync)
        syncHint = findViewById(R.id.syncHint)
        toggleOrder = findViewById(R.id.toggleOrder)
        orderHint = findViewById(R.id.orderHint)
        intervalLayout = findViewById(R.id.intervalLayout)
        editInterval = findViewById(R.id.editInterval)
        toggleScreen = findViewById(R.id.toggleScreen)
        imagesTitle = findViewById(R.id.imagesTitle)
        counter = findViewById(R.id.counter)
        btnAdd = findViewById(R.id.btnAdd)
        btnClear = findViewById(R.id.btnClear)
        recycler = findViewById(R.id.recycler)
        emptyView = findViewById(R.id.emptyView)
        loading = findViewById(R.id.loading)
        loadingText = findViewById(R.id.loadingText)
    }

    private fun setupRecycler() {
        span = (resources.configuration.screenWidthDp / 115).coerceIn(3, 7)
        adapter = ImageAdapter(thumbs) { id, pos -> deleteImage(id, pos) }
        recycler.layoutManager = GridLayoutManager(this, span)
        recycler.adapter = adapter
        recycler.setHasFixedSize(false)
        recycler.itemAnimator?.changeDuration = 0

        val touch = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.START or ItemTouchHelper.END, 0
        ) {
            override fun onMove(
                rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder
            ): Boolean {
                val from = vh.bindingAdapterPosition
                val to = target.bindingAdapterPosition
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false
                adapter.move(from, to)
                return true
            }

            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {}

            override fun onSelectedChanged(vh: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(vh, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
                    vh?.itemView?.animate()?.scaleX(1.08f)?.scaleY(1.08f)?.alpha(0.92f)
                        ?.setDuration(120)?.start()
                }
            }

            override fun clearView(rv: RecyclerView, vh: RecyclerView.ViewHolder) {
                super.clearView(rv, vh)
                vh.itemView.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start()
                p.setOrder(adapter.set, adapter.items.toList())
                adapter.renumber()
            }
        }
        ItemTouchHelper(touch).attachToRecyclerView(recycler)
    }

    private fun setupControls() {
        switchSync.isChecked = p.syncMode
        switchSync.setOnCheckedChangeListener { _, on ->
            p.syncMode = on
            p.resetCycles()
            refreshAll()
            stopIfInvalid()
        }

        toggleOrder.check(if (p.shuffle) R.id.btnShuffle else R.id.btnSeq)
        toggleOrder.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            val shuffle = id == R.id.btnShuffle
            if (shuffle != p.shuffle) {
                p.shuffle = shuffle
                p.resetCycles()
            }
            updateOrderHint()
        }

        toggleScreen.check(if (homeTab) R.id.btnHome else R.id.btnLock)
        toggleScreen.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            homeTab = id == R.id.btnHome
            refreshImages()
        }

        editInterval.setText(p.intervalMinutes.toString())
        editInterval.setOnEditorActionListener { v, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) {
                commitInterval()
                hideKeyboard(v)
                v.clearFocus()
                true
            } else false
        }
        editInterval.setOnFocusChangeListener { _, hasFocus -> if (!hasFocus) commitInterval() }

        listOf(
            R.id.chip1 to 1, R.id.chip5 to 5, R.id.chip15 to 15,
            R.id.chip30 to 30, R.id.chip60 to 60
        ).forEach { (chipId, minutes) ->
            findViewById<Chip>(chipId).setOnClickListener {
                editInterval.setText(minutes.toString())
                commitInterval()
            }
        }

        btnAdd.setOnClickListener {
            val room = ImageStore.MAX - ImageStore.count(this, currentSet())
            if (room <= 0) toast("وصلت للحد الأقصى: ${ImageStore.MAX} صورة")
            else picker.launch("image/*")
        }
        btnClear.setOnClickListener { confirmClear() }
        btnStart.setOnClickListener { toggleRunning() }
        btnNow.setOnClickListener { changeNow(showToast = true) }
        findViewById<MaterialButton>(R.id.btnBattery).setOnClickListener { requestBattery() }
    }

    // ───────────────────────── state ─────────────────────────

    private fun currentSet() = when {
        p.syncMode -> ImageStore.SYNC
        homeTab -> ImageStore.HOME
        else -> ImageStore.LOCK
    }

    private fun refreshAll() {
        toggleScreen.visibility = if (p.syncMode) View.GONE else View.VISIBLE
        syncHint.text = if (p.syncMode)
            "نفس الصورة على شاشة القفل والشاشة الرئيسية مع بعض"
        else
            "كل شاشة ليها مجموعة صور لوحدها"
        updateOrderHint()
        refreshImages()
        updateStatus()
    }

    private fun updateOrderHint() {
        orderHint.text = if (p.shuffle)
            "عشوائي من غير تكرار: مفيش صورة بتتكرر غير لما كل الصور تتعرض"
        else
            "بيمشي على ترتيب الأرقام اللي على الصور (اسحبها علشان ترتّبها)"
    }

    private fun refreshImages() {
        val set = currentSet()
        val ids = ImageStore.list(this, set)
        adapter.submit(set, ids)
        imagesTitle.text = when (set) {
            ImageStore.SYNC -> "صور الشاشتين"
            ImageStore.HOME -> "صور الشاشة الرئيسية"
            else -> "صور شاشة القفل"
        }
        updateCounter(ids.size)
    }

    private fun updateCounter(n: Int) {
        counter.text = "$n / ${ImageStore.MAX}"
        counter.setTextColor(
            if (n < ImageStore.MIN) Color.parseColor("#FF7A7A")
            else ContextCompat.getColor(this, R.color.gold)
        )
        emptyView.visibility = if (n == 0) View.VISIBLE else View.GONE
        recycler.visibility = if (n == 0) View.GONE else View.VISIBLE
        btnClear.isEnabled = n > 0
        btnAdd.isEnabled = n < ImageStore.MAX
        fitRecyclerHeight(n)
    }

    /** طول الشبكة على قد الصور، وبحد أقصى معين وبعدها تبقى قابلة للتمرير */
    private fun fitRecyclerHeight(n: Int) {
        recycler.post {
            val w = recycler.width.takeIf { it > 0 }
                ?: (resources.displayMetrics.widthPixels - dp(72)).coerceAtLeast(dp(200))
            val itemH = (w / span) * 16 / 9
            val rows = ceil(n / span.toDouble()).toInt()
            val maxH = (resources.displayMetrics.heightPixels * 0.62).toInt()
            val target = min(rows * itemH + dp(4), maxH)
            val lp = recycler.layoutParams
            if (lp.height != target) {
                lp.height = target
                recycler.layoutParams = lp
            }
        }
    }

    private fun updateStatus() {
        val gold = ContextCompat.getColor(this, R.color.gold)
        if (p.running) {
            statusText.text = "شغّال"
            statusDot.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#4ADE80"))
            val next = p.nextChange
            val time = if (next > 0) DateFormat.getTimeFormat(this).format(Date(next)) else "—"
            statusDetail.text = "بيغيّر كل ${p.intervalMinutes} دقيقة • التغيير الجاي: $time"
            btnStart.text = "إيقاف"
            btnStart.setIconResource(R.drawable.ic_stop)
            btnStart.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2A2410"))
            btnStart.setTextColor(gold)
            btnStart.iconTint = ColorStateList.valueOf(gold)
            btnStart.strokeColor = ColorStateList.valueOf(gold)
            btnStart.strokeWidth = dp(1)
        } else {
            statusText.text = "متوقف"
            statusDot.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#71717A"))
            statusDetail.text = "ضيف من ${ImageStore.MIN} لـ ${ImageStore.MAX} صورة واضغط ابدأ"
            btnStart.text = "ابدأ"
            btnStart.setIconResource(R.drawable.ic_play)
            btnStart.backgroundTintList = ColorStateList.valueOf(gold)
            btnStart.setTextColor(Color.BLACK)
            btnStart.iconTint = ColorStateList.valueOf(Color.BLACK)
            btnStart.strokeWidth = 0
        }
    }

    // ───────────────────────── actions ─────────────────────────

    private fun commitInterval(): Boolean {
        val raw = toWesternDigits(editInterval.text?.toString().orEmpty().trim())
        val v = raw.toIntOrNull()
        if (v == null || v < 1 || v > 1440) {
            intervalLayout.error = "اكتب رقم من 1 لـ 1440 دقيقة"
            return false
        }
        intervalLayout.error = null
        if (v != p.intervalMinutes) {
            p.intervalMinutes = v
            if (p.running) Scheduler.scheduleNext(this)
        }
        updateStatus()
        return true
    }

    private fun validationError(): String? {
        val sets = if (p.syncMode) listOf(ImageStore.SYNC to "صور الشاشتين")
        else listOf(ImageStore.HOME to "الشاشة الرئيسية", ImageStore.LOCK to "شاشة القفل")
        for ((s, name) in sets) {
            val n = ImageStore.count(this, s)
            if (n < ImageStore.MIN) return "$name محتاجة ${ImageStore.MIN} صور على الأقل (عندك $n)"
            if (n > ImageStore.MAX) return "$name فيها أكتر من ${ImageStore.MAX} صورة"
        }
        return null
    }

    private fun toggleRunning() {
        if (p.running) {
            p.running = false
            Scheduler.cancel(this)
            updateStatus()
            toast("وقّفت التقليب")
            return
        }
        if (!commitInterval()) return
        validationError()?.let { toast(it); return }
        p.running = true
        Scheduler.scheduleNext(this)
        updateStatus()
        changeNow(showToast = false)
        toast("بدأ ✨ هيغيّر كل ${p.intervalMinutes} دقيقة")
    }

    private fun changeNow(showToast: Boolean) {
        validationError()?.let { toast(it); return }
        btnNow.isEnabled = false
        if (p.running) Scheduler.scheduleNext(this) // نبدأ العداد من جديد
        updateStatus()
        Bg.io.execute {
            val ok = runCatching { WallpaperChanger.changeNext(applicationContext) }.getOrDefault(false)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                btnNow.isEnabled = true
                if (showToast) toast(if (ok) "اتغيّرت الخلفية ✨" else "معرفتش أغيّر الخلفية، جرّب تاني")
            }
        }
    }

    private fun importImages(uris: List<Uri>) {
        val set = currentSet()
        val room = ImageStore.MAX - ImageStore.count(this, set)
        if (room <= 0) { toast("وصلت للحد الأقصى: ${ImageStore.MAX} صورة"); return }
        val total = min(room, uris.size)
        showLoading(true, "بجهّز الصور… 0 / $total")
        Bg.io.execute {
            val added = ImageStore.import(applicationContext, set, uris) { done, all ->
                runOnUiThread { loadingText.text = "بجهّز الصور… $done / $all" }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                showLoading(false)
                refreshImages()
                val skipped = uris.size - total
                when {
                    skipped > 0 -> toast("اتضاف $added بس، الحد الأقصى ${ImageStore.MAX} صورة")
                    added < total -> toast("اتضاف $added من $total (في صور مقدرتش أفتحها)")
                    else -> toast("اتضاف $added صورة")
                }
            }
        }
    }

    private fun deleteImage(id: String, pos: Int) {
        val set = adapter.set
        ImageStore.remove(this, set, id)
        thumbs.evict(set, id)
        adapter.removeAt(pos)
        updateCounter(adapter.itemCount)
        stopIfInvalid()
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(this)
            .setTitle("مسح كل الصور؟")
            .setMessage("هيتمسح كل صور «${imagesTitle.text}» من التطبيق (الصور الأصلية في المعرض مش هتتأثر).")
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("امسح") { _, _ ->
                ImageStore.clear(this, currentSet())
                refreshImages()
                stopIfInvalid()
            }
            .show()
    }

    private fun stopIfInvalid() {
        if (!p.running) return
        val err = validationError() ?: return
        p.running = false
        Scheduler.cancel(this)
        updateStatus()
        toast("وقّفت التقليب: $err")
    }

    private fun requestBattery() {
        val pm = getSystemService(PowerManager::class.java)
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            toast("متظبط بالفعل ✅")
            return
        }
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
            )
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
                toast("افتح إعدادات البطارية وخلي التطبيق «بدون قيود»")
            }
        }
    }

    // ───────────────────────── helpers ─────────────────────────

    private fun showLoading(show: Boolean, text: String = "") {
        loadingText.text = text
        if (show) {
            loading.alpha = 0f
            loading.visibility = View.VISIBLE
            loading.animate().alpha(1f).setDuration(180).start()
        } else {
            loading.animate().alpha(0f).setDuration(180)
                .withEndAction { loading.visibility = View.GONE }.start()
        }
    }

    private fun animateIn() {
        val content = findViewById<LinearLayout>(R.id.content)
        for (i in 0 until content.childCount) {
            val v = content.getChildAt(i)
            v.alpha = 0f
            v.translationY = dp(22).toFloat()
            v.animate().alpha(1f).translationY(0f)
                .setStartDelay(40L * i).setDuration(320).start()
        }
    }

    private fun toWesternDigits(s: String): String = buildString {
        for (ch in s) append(
            when (ch) {
                in '٠'..'٩' -> '0' + (ch - '٠')
                in '۰'..'۹' -> '0' + (ch - '۰')
                else -> ch
            }
        )
    }

    private fun hideKeyboard(v: View) {
        getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(v.windowToken, 0)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
