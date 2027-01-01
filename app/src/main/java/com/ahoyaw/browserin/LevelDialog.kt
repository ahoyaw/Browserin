package com.ahoyaw.browserin

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Dialog pilihan blokir iklan. */
object LevelDialog {
    /**
     * current: -1 untuk "Ikuti pengaturan umum", 0 mati, 2 nyala.
     * inherit: tampilkan pilihan "Ikuti pengaturan umum".
     */
    fun show(
        ctx: Context, heading: String, sub: String, inherit: Boolean, current: Int,
        before: ((LinearLayout) -> Unit)? = null,
        onPick: (Int) -> Unit
    ) {
        val dm = ctx.resources.displayMetrics
        fun dp(v: Int) = (v * dm.density).toInt()

        val ta = ctx.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
        val ripple = ta.getResourceId(0, 0)
        ta.recycle()

        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(0, dp(28), 0, dp(20))

        val h = TextView(ctx)
        h.text = heading
        h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
        h.setTypeface(h.typeface, Typeface.BOLD)
        h.setPadding(dp(28), 0, dp(28), 0)
        col.addView(h)

        val s = TextView(ctx)
        s.text = sub
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        s.alpha = 0.6f
        s.setPadding(dp(28), dp(4), dp(28), dp(16))
        col.addView(s)

        before?.let {
            it(col)
            val t = TextView(ctx)
            t.text = "Blokir iklan di situs ini"
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            t.alpha = 0.6f
            t.setPadding(dp(28), dp(18), dp(28), dp(4))
            col.addView(t)
        }

        val dlg = MaterialAlertDialogBuilder(ctx).setView(ScrollView(ctx).apply { addView(col) }).create()

        fun row(value: Int, title: String, desc: String) {
            val r = LinearLayout(ctx)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.minimumHeight = dp(80)
            r.setPadding(dp(24), dp(10), dp(24), dp(10))
            if (ripple != 0) r.setBackgroundResource(ripple)

            val rb = RadioButton(ctx)
            rb.isChecked = value == current
            rb.isClickable = false
            rb.isFocusable = false
            r.addView(rb, LinearLayout.LayoutParams(-2, -2))

            val t = LinearLayout(ctx)
            t.orientation = LinearLayout.VERTICAL
            t.setPadding(dp(12), 0, 0, 0)
            val a = TextView(ctx)
            a.text = title
            a.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            t.addView(a)
            val b = TextView(ctx)
            b.text = desc
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            b.alpha = 0.65f
            b.setPadding(0, dp(2), 0, 0)
            t.addView(b)
            r.addView(t, LinearLayout.LayoutParams(0, -2, 1f))

            r.setOnClickListener {
                dlg.dismiss()
                onPick(value)
            }
            col.addView(r, LinearLayout.LayoutParams(-1, -2))
        }

        if (inherit) row(-1, "Ikuti pengaturan umum", "Pakai pilihan dari Pengaturan, Blokir iklan.")
        for ((i, v) in AdLevels.values.withIndex()) row(v, AdLevels.short[i], AdLevels.desc[i])

        dlg.show()
        dlg.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
}
