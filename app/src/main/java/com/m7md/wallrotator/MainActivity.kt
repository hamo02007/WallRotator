package com.m7md.wallrotator

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.m7md.wallrotator.ui.ClockPage
import com.m7md.wallrotator.ui.SetupPage
import com.m7md.wallrotator.ui.Ui
import com.m7md.wallrotator.ui.WallpapersPage

class MainActivity : AppCompatActivity() {

    private lateinit var wallpapers: WallpapersPage
    private lateinit var setup: SetupPage
    private val pages = ArrayList<View>()

    private val picker = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(ImageStore.MAX)) { uris ->
        wallpapers.onImagesPicked(uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Ui.BG)
        }
        val content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        wallpapers = WallpapersPage(this) {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        setup = SetupPage(this)
        val builders = listOf<() -> View>({ wallpapers.build() }, { ClockPage(this).build() }, { setup.build() })
        for (b in builders) {
            val scroll = ScrollView(this).apply { isFillViewport = true }
            scroll.addView(b())
            scroll.visibility = View.GONE
            content.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            pages.add(scroll)
        }
        pages[0].visibility = View.VISIBLE

        val nav = BottomNavigationView(this)
        nav.menu.add(0, 0, 0, "الخلفيات").setIcon(R.drawable.ic_photo)
        nav.menu.add(0, 1, 1, "الساعة").setIcon(R.drawable.ic_clock)
        nav.menu.add(0, 2, 2, "الإعداد").setIcon(R.drawable.ic_settings)
        nav.setOnItemSelectedListener { item ->
            pages.forEachIndexed { i, v -> v.visibility = if (i == item.itemId) View.VISIBLE else View.GONE }
            if (item.itemId == 2) setup.refresh()
            if (item.itemId == 0) wallpapers.refreshStatus()
            true
        }
        root.addView(nav, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    override fun onResume() {
        super.onResume()
        if (::setup.isInitialized) setup.refresh()
        if (::wallpapers.isInitialized) wallpapers.refreshStatus()
        if (NotificationState.isGranted(this)) {
            NotificationListenerServiceHelper.rebind(this)
        }
    }
}
