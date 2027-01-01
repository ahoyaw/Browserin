package com.ahoyaw.browserin

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

object Ui {
    /** Isi dialog berupa keterangan dan kolom isian. */
    fun fields(ctx: Context, note: String?, vararg views: View): LinearLayout {
        val pad = (24 * ctx.resources.displayMetrics.density).toInt()
        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(pad, pad / 6, pad, 0)
        if (!note.isNullOrEmpty()) {
            val t = TextView(ctx)
            t.text = note
            t.textSize = 14f
            t.alpha = 0.65f
            box.addView(t)
        }
        for (v in views) box.addView(v, LinearLayout.LayoutParams(-1, -2))
        return box
    }
}

/** Bilah atas yang menangkap geser horizontal untuk berpindah tab. */
class SwipeBar @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : LinearLayout(ctx, attrs) {
    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    var canSwipe: () -> Boolean = { false }
    /** Jarak geser dari titik sentuh awal, dipanggil selama jari bergerak. */
    var onDrag: (Float) -> Unit = {}
    /** Jari dilepas. True berarti pindah tab. */
    var onRelease: (Boolean) -> Unit = {}

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!canSwipe()) return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.x - downX
                val dy = ev.y - downY
                if (abs(dx) > slop && abs(dx) > abs(dy) * 1.25f) {
                    dragging = true
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return false
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!canSwipe()) return super.onTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && abs(ev.x - downX) > slop && abs(ev.x - downX) > abs(ev.y - downY) * 1.25f) {
                    dragging = true
                }
                if (dragging) onDrag(ev.x - downX)
                return dragging
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    val dist = abs(ev.x - downX)
                    val flick = ev.eventTime - ev.downTime < 250 && dist >= 40f * resources.displayMetrics.density
                    dragging = false
                    onRelease(flick || dist >= width * 0.25f)
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                if (dragging) onRelease(false)
                dragging = false
            }
        }
        return super.onTouchEvent(ev)
    }
}
