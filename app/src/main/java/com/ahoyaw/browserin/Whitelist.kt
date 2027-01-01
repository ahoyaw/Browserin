package com.ahoyaw.browserin

import java.net.IDN

/** Pengecualian hapus data per situs. Entri "*.domain" mencakup subdomain. */
object Whitelist {
    private val valid = Regex("([a-z0-9_-]+\\.)+[a-z0-9-]+")

    fun list(): List<String> = Prefs.sp.getString("whitelist", "").orEmpty().lines().filter { it.isNotEmpty() }

    fun save(items: List<String>) =
        Prefs.sp.edit().putString("whitelist", items.sortedBy { it.removePrefix("*.") }.joinToString("\n")).apply()

    /** Ambil entri dari masukan, atau null bila domain tidak valid. */
    fun parse(raw: String): String? {
        val s = raw.trim().lowercase().replace("*. ", "*.").substringAfter("://").substringBefore('/').substringBefore(':')
        val d = try {
            IDN.toASCII(s.removePrefix("*.").removePrefix("www."))
        } catch (e: IllegalArgumentException) {
            return null
        }
        return if (!valid.matches(d)) null else if (s.startsWith("*.")) "*.$d" else d
    }

    /** Simpan entri, menggantikan old dan entri berdomain sama. Hasil false bila sudah ada. */
    fun add(entry: String, old: String? = null): Boolean {
        val items = list()
        if (entry in items && entry != old) return false
        val base = entry.removePrefix("*.")
        save(items.filter { it != old && it.removePrefix("*.") != base } + entry)
        return true
    }

    /** Cek apakah host dilindungi oleh salah satu entri. */
    fun matches(host: String, items: List<String>): Boolean = items.any {
        val d = it.removePrefix("*.")
        host == d || if (it == d) host == "www.$d" else host.endsWith(".$d")
    }
}
