package com.ahoyaw.browserin

import java.util.Locale

object Fmt {
    private val units = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
    private val id = Locale("id", "ID")

    /** Ukuran berkas dengan satuan otomatis, contoh 3,00 MB. */
    fun size(bytes: Long): String {
        if (bytes < 0) return "?"
        var v = bytes.toDouble()
        var i = 0
        while (v >= 1024.0 && i < units.size - 1) {
            v /= 1024.0
            i++
        }
        return if (i == 0) "$bytes B" else String.format(id, "%.2f %s", v, units[i])
    }
}
