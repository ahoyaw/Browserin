package com.ahoyaw.browserin

import android.content.Context
import android.content.res.TypedArray
import android.util.AttributeSet
import android.widget.TextView
import androidx.annotation.Keep
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.google.android.material.slider.Slider

/** Pengaturan angka paralel berdasarkan jumlah core perangkat. */
@Keep
class SliderPref(context: Context, attrs: AttributeSet?) : Preference(context, attrs) {
    private var value = Prefs.defaultDlSlots

    init {
        layoutResource = R.layout.pref_slider
        isSelectable = false
    }

    override fun onGetDefaultValue(a: TypedArray, index: Int): Any = Prefs.defaultDlSlots

    override fun onSetInitialValue(defaultValue: Any?) {
        val max = maxOf(2, Prefs.cpuCores)
        val def = (defaultValue as? Int ?: Prefs.defaultDlSlots).coerceIn(1, max)
        value = getPersistedInt(def).coerceIn(1, max)
        persistInt(value)
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val max = maxOf(2, Prefs.cpuCores)
        val slider = holder.findViewById(R.id.slider) as Slider
        val num = holder.findViewById(R.id.value) as TextView
        slider.clearOnChangeListeners()
        slider.valueFrom = 1f
        slider.valueTo = max.toFloat()
        value = value.coerceIn(1, max)
        slider.value = value.toFloat()
        num.text = value.toString()
        slider.addOnChangeListener { _, v, fromUser ->
            if (fromUser) {
                value = v.toInt()
                num.text = value.toString()
                persistInt(value)
            }
        }
    }
}
