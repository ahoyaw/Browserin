package com.ahoyaw.browserin

import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.webkit.WebView
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File

/** Pembersihan data penjelajahan dan dialog pilihan data. */
object Cleaner {
    private val choices = listOf(
        "cookies" to "Cookie",
        "cache" to "Cache",
        "history" to "Riwayat",
        "downloads" to "Riwayat unduhan",
        "tabs" to "Tab",
        "storage" to "Penyimpanan situs",
        "bookmarked" to "Data situs di markah"
    )

    val defaultNow = setOf("cookies", "cache", "history", "downloads", "tabs", "storage")
    val defaultExit = setOf("cache", "history", "downloads", "storage")

    private fun showDialog(
        ctx: Context,
        title: String,
        positive: String,
        initial: Set<String>,
        allowEmpty: Boolean,
        onPick: (Set<String>) -> Unit
    ) {
        val checked = BooleanArray(choices.size) { choices[it].first in initial }
        val names = choices.map { it.second }.toTypedArray<CharSequence>()
        MaterialAlertDialogBuilder(ctx).setTitle(title)
            .setMultiChoiceItems(names, checked) { _, i, c -> checked[i] = c }
            .setPositiveButton(positive) { _, _ ->
                val items = choices.indices.filter { checked[it] }.map { choices[it].first }.toSet()
                if (!allowEmpty && (items - "bookmarked").isEmpty()) {
                    Toast.makeText(ctx, "Tidak ada data yang dipilih", Toast.LENGTH_SHORT).show()
                } else {
                    onPick(items)
                }
            }
            .setNegativeButton("Batal", null).show()
    }

    /** Tampilkan dialog hapus data penjelajahan sekarang. */
    fun ask(ctx: Context, onPick: (Set<String>) -> Unit) {
        val last = Prefs.sp.getStringSet("stat_clear_now", null) ?: defaultNow
        showDialog(ctx, "Hapus data penjelajahan", "Hapus", last, false) { items ->
            Prefs.sp.edit().putStringSet("stat_clear_now", items).apply()
            onPick(items)
        }
    }

    /** Tampilkan dialog pengaturan hapus otomatis saat keluar. */
    fun askExit(ctx: Context, onDone: () -> Unit) {
        showDialog(ctx, "Hapus otomatis saat keluar", "Simpan", Prefs.clearItems, true) { items ->
            Prefs.sp.edit().putStringSet("clear_items", items).apply()
            onDone()
        }
    }

    /** Ringkasan pilihan hapus otomatis saat keluar. */
    fun summary(items: Set<String>): String {
        val active = choices.filter { it.first != "bookmarked" && it.first in items }.map { it.second }
        return if (active.isEmpty()) "Tidak ada" else active.joinToString(", ")
    }

    /** Jalankan pembersihan data sesuai item terpilih. */
    fun run(ctx: Context, items: Set<String>, wv: WebView? = null) {
        val keepBookmarks = "bookmarked" !in items
        val bookmarkHosts = Store.bookmarks.all().mapNotNull {
            try { Uri.parse(it.url).host?.lowercase() } catch (_: Exception) { null }
        }.toSet()
        val protectedSites = if (keepBookmarks) {
            bookmarkHosts.map { SiteRules.site(it) }.filter { it.isNotEmpty() }.toSet()
        } else emptySet()

        val clearCookies = "cookies" in items
        val clearStorage = "storage" in items
        if (clearCookies || clearStorage) SiteData.clear(ctx, protectedSites, Whitelist.list(), clearCookies, clearStorage)
        if ("cache" in items) {
            wv?.clearCache(true)
            ctx.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        }
        if ("history" in items) {
            Store.history.clear()
            wv?.clearHistory()
            Favicons.pruneExcept(ctx, bookmarkHosts)
        }
        if ("tabs" in items) {
            File(ctx.filesDir, "session.json").delete()
        }
        if ("downloads" in items) {
            Dl.clearHistory(ctx)
        }
    }
}

/** Layanan untuk membersihkan data saat aplikasi ditutup dari daftar aplikasi terbaru. */
class ClearDataService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onTaskRemoved(rootIntent: Intent?) {
        Incognito.wipe()
        if (Prefs.clearOnExit) Cleaner.run(applicationContext, Prefs.clearItems)
        Handler(Looper.getMainLooper()).postDelayed({ stopSelf() }, 600)
    }
}
