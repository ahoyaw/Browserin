package com.ahoyaw.browserin

import java.net.IDN

/** Daftar putih situs. Entri "*.domain" mencakup subdomain. */
object Whitelist {
    private val valid = Regex("([a-z0-9_-]+\\.)+[a-z0-9-]+")

    fun list(): List<String> = Prefs.sp.getString("whitelist", "").orEmpty().lines().filter { it.isNotEmpty() }

    fun save(items: List<String>) =
        Prefs.sp.edit().putString("whitelist", items.sortedBy { it.removePrefix("*.") }.joinToString("\n")).apply()

    /** Ambil nama domain dari masukan, atau null bila tidak valid. */
    fun normalize(raw: String): String? {
        val h = raw.trim().lowercase().substringAfter("://").substringBefore('/').substringBefore(':')
            .removePrefix("*.").removePrefix("www.")
        return try {
            IDN.toASCII(h).takeIf { valid.matches(it) }
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    /** Cek apakah host dilindungi oleh salah satu entri. */
    fun matches(host: String, items: List<String>): Boolean = items.any {
        val d = it.removePrefix("*.")
        host == d || if (it == d) host == "www.$d" else host.endsWith(".$d")
    }
}
