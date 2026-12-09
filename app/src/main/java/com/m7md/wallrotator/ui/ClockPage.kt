package com.m7md.wallrotator.ui

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.m7md.wallrotator.BitmapUtils
import com.m7md.wallrotator.ImageStore
import com.m7md.wallrotator.Prefs
import com.m7md.wallrotator.Rotation
import com.m7md.wallrotator.clock.ClockConfig
import com.m7md.wallrotator.clock.ClockFace
import com.m7md.wallrotator.clock.HandStyle

/** Clock designer: live preview, 21 faces, hand styles, colours and placement. */
class ClockPage(private val activity: AppCompatActivity) {

    private val c = activity
    private val prefs = Prefs(c)
    private var cfg: ClockConfig = prefs.clock()
    private val preview = ClockPreviewView(c)
    private lateinit var faceAdapter: FaceAdapter

    fun build(): View {
        val col = Ui.column(c)
        val pad = Ui.dp(c, 16)
        col.setPadding(pad, pad, pad, Ui.dp(c, 40))
        col.addView(Ui.header(c, "ساعة شاشة القفل"))

        val dm = c.resources.displayMetrics
        val ph = (dm.heightPixels * 0.42f).toInt()
        val pw = ph * dm.widthPixels / dm.heightPixels.coerceAtLeast(1)
        col.addView(preview, LinearLayout.LayoutParams(pw, ph).apply {
            topMargin = Ui.dp(c, 12)
            gravity = android.view.Gravity.CENTER_HORIZONTAL
        })
        preview.config = cfg
        loadBackground()

        col.addView(Ui.switchRow(c, "جرّب وصول إشعارات في المعاينة", false) { preview.notifications = it }, Ui.lp(c, 8))

        // faces
        val facesCard = Ui.card(c)
        facesCard.addView(Ui.title(c, "شكل الساعة (${ClockFace.entries.size})"))
        val list = RecyclerView(c)
        list.layoutManager = LinearLayoutManager(c, LinearLayoutManager.HORIZONTAL, false)
        faceAdapter = FaceAdapter { face ->
            cfg = cfg.copy(face = face, accent = 0, hands = HandStyle.AUTO)
            apply()
        }
        list.adapter = faceAdapter
        facesCard.addView(list, Ui.lp(c, 10, h = Ui.dp(c, 150)))
        list.scrollToPosition(ClockFace.entries.indexOf(cfg.face).coerceAtLeast(0))
        col.addView(facesCard, Ui.lp(c, 14))

        // hands
        val handsCard = Ui.card(c)
        handsCard.addView(Ui.title(c, "شكل العقارب"))
        handsCard.addView(Ui.hint(c, "بيشتغل مع الساعات اللي فيها عقارب"))
        handsCard.addView(Ui.chips(c, HandStyle.entries.map { it.id to it.title }, cfg.hands.id) { id ->
            cfg = cfg.copy(hands = HandStyle.byId(id))
            apply()
        }, Ui.lp(c, 8))
        col.addView(handsCard, Ui.lp(c, 14))

        // colour
        val colorCard = Ui.card(c)
        colorCard.addView(Ui.title(c, "اللون المميز"))
        colorCard.addView(swatches(), Ui.lp(c, 8))
        colorCard.addView(Ui.hint(c, "شفافية خلفية الساعة"), Ui.lp(c, 10))
        colorCard.addView(Ui.slider(c, 0f, 100f, cfg.dialAlpha.toFloat(), 5f, "%") {
            cfg = cfg.copy(dialAlpha = it.toInt())
            apply()
        })
        col.addView(colorCard, Ui.lp(c, 14))

        // size & position
        val posCard = Ui.card(c)
        posCard.addView(Ui.title(c, "الحجم والمكان"))
        posCard.addView(Ui.hint(c, "الحجم"), Ui.lp(c, 6))
        posCard.addView(Ui.slider(c, 40f, 160f, cfg.sizePct.toFloat(), 5f, "%") {
            cfg = cfg.copy(sizePct = it.toInt())
            apply()
        })
        posCard.addView(Ui.hint(c, "أفقي (X)"))
        posCard.addView(Ui.slider(c, 0f, 100f, cfg.posX.toFloat(), 1f, "%") {
            cfg = cfg.copy(posX = it.toInt())
            apply()
        })
        posCard.addView(Ui.hint(c, "رأسي (Y)"))
        posCard.addView(Ui.slider(c, 0f, 100f, cfg.posY.toFloat(), 1f, "%") {
            cfg = cfg.copy(posY = it.toInt())
            apply()
        })
        col.addView(posCard, Ui.lp(c, 14))

        // options
        val opt = Ui.card(c)
        opt.addView(Ui.title(c, "خيارات"))
        opt.addView(Ui.switchRow(c, "إظهار الساعة على شاشة القفل", prefs.clockEnabled) { prefs.clockEnabled = it }, Ui.lp(c, 6))
        opt.addView(Ui.switchRow(c, "إظهارها على الشاشة الرئيسية كمان", prefs.clockOnHome) { prefs.clockOnHome = it })
        opt.addView(Ui.switchRow(c, "عقرب ثواني", cfg.seconds) {
            cfg = cfg.copy(seconds = it)
            apply()
        })
        opt.addView(Ui.switchRow(c, "حركة الثواني ناعمة (Sweep) بدل متقطعة (Tick)", cfg.sweep) {
            cfg = cfg.copy(sweep = it)
            apply()
        })
        opt.addView(Ui.switchRow(c, "نظام 24 ساعة", cfg.h24) {
            cfg = cfg.copy(h24 = it)
            apply()
        })
        opt.addView(Ui.switchRow(c, "تطلع لفوق وتصغر لما توصل إشعارات", cfg.react) {
            cfg = cfg.copy(react = it)
            apply()
        })
        opt.addView(Ui.button(c, "رجّع الإعدادات الأصلية", filled = false) {
            cfg = ClockConfig(face = cfg.face)
            apply()
        }, Ui.lp(c, 8))
        col.addView(opt, Ui.lp(c, 14))
        return col
    }

    private fun apply() {
        prefs.saveClock(cfg)
        preview.config = cfg
        faceAdapter.selected = cfg.face
    }

    private fun loadBackground() {
        val set = if (prefs.syncMode) ImageStore.SYNC else ImageStore.LOCK
        val id = Rotation.current(c, set) ?: return
        Thread {
            val bmp = BitmapUtils.decodeFile(ImageStore.file(c, set, id), 540, 960)
            activity.runOnUiThread { preview.wallpaper = bmp }
        }.start()
    }

    private fun swatches(): View {
        val colors = listOf(
            0L, 0xFFFFFFFF, 0xFFD4AF37, 0xFF1EA7FF, 0xFF00F0FF, 0xFF9BEA2C, 0xFF30D158,
            0xFFFFD60A, 0xFFFF9F0A, 0xFFFF5A1F, 0xFFE53935, 0xFFFF6FAE, 0xFFBF5AF2, 0xFF5E5CE6,
        ).map { it.toInt() }
        val scroll = HorizontalScrollView(c).apply { isHorizontalScrollBarEnabled = false }
        val row = Ui.row(c)
        val views = ArrayList<View>()
        fun paint(v: View, color: Int, on: Boolean) {
            v.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (color == 0) 0xFF333338.toInt() else color)
                setStroke(Ui.dp(c, if (on) 3 else 1), if (on) Ui.GOLD else 0x55FFFFFF)
            }
        }
        colors.forEachIndexed { i, color ->
            val v: View = if (color == 0) TextView(c).apply {
                text = "A"
                gravity = android.view.Gravity.CENTER
                setTextColor(Ui.TEXT)
            } else View(c)
            paint(v, color, cfg.accent == color)
            v.contentDescription = if (color == 0) "لون الساعة الأصلي" else "لون"
            v.setOnClickListener {
                cfg = cfg.copy(accent = color)
                views.forEachIndexed { j, o -> paint(o, colors[j], j == i) }
                apply()
            }
            views.add(v)
            row.addView(v, LinearLayout.LayoutParams(Ui.dp(c, 38), Ui.dp(c, 38)).apply { marginEnd = Ui.dp(c, 10) })
        }
        scroll.addView(row)
        return scroll
    }

    private inner class FaceAdapter(val onPick: (ClockFace) -> Unit) : RecyclerView.Adapter<FaceAdapter.VH>() {
        var selected: ClockFace = cfg.face
            set(v) {
                val old = field
                field = v
                notifyItemChanged(ClockFace.entries.indexOf(old))
                notifyItemChanged(ClockFace.entries.indexOf(v))
            }

        inner class VH(val root: LinearLayout, val thumb: FaceThumbView, val name: TextView) : RecyclerView.ViewHolder(root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val root = Ui.column(c)
            root.gravity = android.view.Gravity.CENTER_HORIZONTAL
            val thumb = FaceThumbView(c)
            root.addView(thumb, LinearLayout.LayoutParams(Ui.dp(c, 110), Ui.dp(c, 110)))
            val name = TextView(c).apply {
                textSize = 11f
                setTextColor(Ui.MUTED)
                maxLines = 2
                gravity = android.view.Gravity.CENTER
            }
            root.addView(name, LinearLayout.LayoutParams(Ui.dp(c, 110), ViewGroup.LayoutParams.WRAP_CONTENT))
            root.layoutParams = RecyclerView.LayoutParams(Ui.dp(c, 120), ViewGroup.LayoutParams.MATCH_PARENT)
            return VH(root, thumb, name)
        }

        override fun getItemCount() = ClockFace.entries.size

        override fun onBindViewHolder(h: VH, position: Int) {
            val face = ClockFace.entries[position]
            h.thumb.config = ClockConfig(face = face)
            h.thumb.selectedFace = face == selected
            h.name.text = face.title
            h.root.setOnClickListener { onPick(face) }
        }
    }
}
