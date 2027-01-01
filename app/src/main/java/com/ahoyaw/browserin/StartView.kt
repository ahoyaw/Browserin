package com.ahoyaw.browserin

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat

/** Halaman awal asli Android, tampil di atas WebView tanpa memuat halaman web. */
class StartView(context: Context, attrs: AttributeSet?) : ScrollView(context, attrs) {
    private var key = ""

    init {
        isFillViewport = true
        isClickable = true
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    fun bind(priv: Boolean, dark: Boolean, chips: List<String>) {
        val next = "$priv $dark $chips"
        if (next == key) return
        key = next
        val fg = Color.parseColor(if (dark) "#E7E9EE" else "#14171C")
        val muted = Color.parseColor(if (dark) "#9AA0AB" else "#5F6672")
        setBackgroundColor(Color.parseColor(if (dark) "#111318" else "#FFFFFF"))

        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER
        col.setPadding(dp(24), dp(24), dp(24), dp(24))

        fun text(s: String, size: Float, color: Int): TextView {
            val t = TextView(context)
            t.text = s
            t.textSize = size
            t.setTextColor(color)
            t.gravity = Gravity.CENTER
            return t
        }

        val icon = ImageView(context)
        val art = ContextCompat.getDrawable(
            context, if (priv) R.drawable.ic_incognito else R.drawable.ic_launcher_fg
        )?.mutate()
        if (priv) art?.setTint(muted)
        icon.setImageDrawable(art)
        val side = dp(if (priv) 72 else 168)
        col.addView(icon, LinearLayout.LayoutParams(side, side))

        val title = text(if (priv) "Mode samaran" else "Browserin", 28f, fg)
        title.setTypeface(title.typeface, Typeface.BOLD)
        col.addView(title)
        val sub = text(
            if (priv) "Riwayat, cookie, data situs, dan tab samaran tidak disimpan. Berkas yang diunduh dan " +
                "markah tetap ada. Situs dan penyedia internet masih bisa melihat aktivitas Anda."
            else "Cari atau ketik alamat di kolom atas",
            15f, muted
        )
        sub.setPadding(0, dp(6), 0, dp(20))
        col.addView(sub)

        if (!priv) for (c in chips) {
            val chip = text(c, 13f, fg)
            chip.setPadding(dp(14), dp(8), dp(14), dp(8))
            chip.background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor(if (dark) "#1E2128" else "#F1F3F7"))
            }
            val lp = LinearLayout.LayoutParams(-2, -2)
            lp.topMargin = dp(8)
            col.addView(chip, lp)
        }
        removeAllViews()
        addView(col, android.widget.FrameLayout.LayoutParams(-1, -1))
    }
}
