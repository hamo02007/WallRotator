package com.m7md.wallrotator.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider

/** Small helpers to build the dark-gold UI in code. */
object Ui {
    val BG = 0xFF0B0B0D.toInt()
    val CARD = 0xFF17171A.toInt()
    val GOLD = 0xFFD4AF37.toInt()
    val GOLD_LIGHT = 0xFFF3DC8B.toInt()
    val TEXT = 0xFFF5F5F0.toInt()
    val MUTED = 0xFFA1A1AA.toInt()

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    fun lp(c: Context, top: Int = 0, w: Int = ViewGroup.LayoutParams.MATCH_PARENT, h: Int = ViewGroup.LayoutParams.WRAP_CONTENT) =
        LinearLayout.LayoutParams(w, h).apply { topMargin = dp(c, top) }

    fun column(c: Context): LinearLayout = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

    fun row(c: Context): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun card(c: Context): LinearLayout = column(c).apply {
        val pad = dp(c, 16)
        setPadding(pad, pad, pad, pad)
        background = GradientDrawable().apply {
            setColor(CARD)
            cornerRadius = dp(c, 22).toFloat()
            setStroke(dp(c, 1), 0x33D4AF37)
        }
    }

    fun header(c: Context, s: String): TextView = TextView(c).apply {
        text = s
        textSize = 26f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(GOLD)
    }

    fun title(c: Context, s: String): TextView = TextView(c).apply {
        text = s
        textSize = 16f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(TEXT)
    }

    fun hint(c: Context, s: String): TextView = TextView(c).apply {
        text = s
        textSize = 13f
        setTextColor(MUTED)
        setLineSpacing(0f, 1.15f)
    }

    fun button(c: Context, s: String, filled: Boolean = true, onClick: () -> Unit): MaterialButton {
        val b = if (filled) MaterialButton(c) else MaterialButton(c, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
        b.text = s
        b.isAllCaps = false
        b.cornerRadius = dp(c, 14)
        if (filled) {
            b.backgroundTintList = ColorStateList.valueOf(GOLD)
            b.setTextColor(Color.BLACK)
        } else {
            b.setTextColor(GOLD_LIGHT)
            b.strokeColor = ColorStateList.valueOf(0x80D4AF37.toInt())
        }
        b.setOnClickListener { onClick() }
        return b
    }

    fun switchRow(c: Context, label: String, checked: Boolean, onChange: (Boolean) -> Unit): MaterialSwitch =
        MaterialSwitch(c).apply {
            text = label
            textSize = 15f
            setTextColor(TEXT)
            isChecked = checked
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }

    fun slider(c: Context, from: Float, to: Float, value: Float, step: Float, suffix: String, onChange: (Float) -> Unit): Slider =
        Slider(c).apply {
            valueFrom = from
            valueTo = to
            stepSize = step
            this.value = value.coerceIn(from, to)
            setLabelFormatter { "${it.toInt()}$suffix" }
            thumbTintList = ColorStateList.valueOf(GOLD)
            trackActiveTintList = ColorStateList.valueOf(GOLD)
            trackInactiveTintList = ColorStateList.valueOf(0x33FFFFFF)
            addOnChangeListener { _, v, fromUser -> if (fromUser) onChange(v) }
        }

    /** Single-selection chips in a horizontal scroller. */
    fun chips(c: Context, items: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit): HorizontalScrollView {
        val scroll = HorizontalScrollView(c).apply { isHorizontalScrollBarEnabled = false }
        val group = ChipGroup(c).apply {
            isSingleLine = true
            isSingleSelection = true
            isSelectionRequired = true
        }
        val bg = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(0x55D4AF37, 0x14FFFFFF))
        val strokes = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(GOLD, 0x33FFFFFF))
        for ((id, label) in items) {
            val chip = Chip(c).apply {
                this.id = View.generateViewId()
                tag = id
                text = label
                isCheckable = true
                isCheckedIconVisible = false
                chipBackgroundColor = bg
                chipStrokeColor = strokes
                chipStrokeWidth = dp(c, 1).toFloat()
                setTextColor(TEXT)
            }
            group.addView(chip)
            if (id == selected) chip.isChecked = true
        }
        group.setOnCheckedStateChangeListener { g, ids ->
            val first = ids.firstOrNull() ?: return@setOnCheckedStateChangeListener
            (g.findViewById<Chip>(first)?.tag as? String)?.let(onSelect)
        }
        scroll.addView(group)
        return scroll
    }
}
