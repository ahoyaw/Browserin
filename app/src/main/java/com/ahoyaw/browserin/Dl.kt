package com.ahoyaw.browserin

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

class DlItem(
    val id: Int, val url: String, val referer: String?, val ua: String,
    val hint: String?, val created: Long
) {
    @Volatile var name = ""
    @Volatile var mime: String? = null
    @Volatile var total = -1L
    @Volatile var done = 0L
    @Volatile var state = Dl.RUNNING
    @Volatile var waiting = false
    @Volatile var uri: String? = null
    @Volatile var error: String? = null
    @Volatile var ranged = false
    @Volatile var block = 0L
    @Volatile var bits = ""
    @Volatile var fixedName: String? = null
    /** Profil samaran untuk entri sementara. */
    @Volatile var priv: String? = null
}

/** Pengelola daftar riwayat unduhan dalam berkas JSON. */
object Dl {
    const val RUNNING = 0
    const val PAUSED = 1
    const val DONE = 2
    const val FAILED = 3

    /** Penanda url untuk berkas yang berasal dari halaman. */
    const val LOCAL = "lokal"

    val items = CopyOnWriteArrayList<DlItem>()
    private val listeners = CopyOnWriteArrayList<(DlItem, Int) -> Unit>()
    private lateinit var file: File
    private var nextId = 1
    @Volatile private var lastStartToast = 0L

    fun addListener(l: (DlItem, Int) -> Unit) = listeners.add(l)
    fun removeListener(l: (DlItem, Int) -> Unit) = listeners.remove(l)

    /** Kirim status unduhan ke layar aktif (0 dimulai, 1 selesai). */
    fun emit(it: DlItem, ev: Int): Boolean {
        if (ev == 0) {
            val now = System.currentTimeMillis()
            if (now - lastStartToast < 500) return listeners.isNotEmpty()
            lastStartToast = now
        }
        var handled = false
        for (l in listeners) {
            l(it, ev)
            handled = true
        }
        return handled
    }

    fun init(ctx: Context) {
        file = File(ctx.filesDir, "downloads.json")
        try {
            if (file.exists()) {
                val a = JSONArray(file.readText())
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    val it = DlItem(
                        o.getInt("id"), o.getString("url"), o.optString("referer").ifEmpty { null },
                        o.optString("ua"), o.optString("hint").ifEmpty { null }, o.optLong("created")
                    )
                    it.name = o.optString("name")
                    it.mime = o.optString("mime").ifEmpty { null }
                    it.total = o.optLong("total", -1L)
                    it.done = o.optLong("done")
                    it.state = o.optInt("state", PAUSED)
                    it.uri = o.optString("uri").ifEmpty { null }
                    it.error = o.optString("error").ifEmpty { null }
                    it.ranged = o.optBoolean("ranged")
                    it.block = o.optLong("block")
                    it.bits = o.optString("bits")
                    it.fixedName = o.optString("fixed").ifEmpty { null }
                    // Proses yang terhenti saat aplikasi mati dianggap dijeda, berkas halaman dianggap gagal.
                    if (it.state == RUNNING) it.state = if (it.url != LOCAL) PAUSED else {
                        runCatching { ctx.contentResolver.delete(Uri.parse(it.uri), null, null) }
                        it.uri = null
                        it.error = "Tidak selesai"
                        FAILED
                    }
                    items.add(it)
                    if (it.id >= nextId) nextId = it.id + 1
                }
            }
        } catch (e: Exception) {
        }
        // Hapus berkas sementara tanpa entri.
        File(ctx.filesDir, "dl").listFiles()?.forEach { f ->
            val id = f.name.removeSuffix(".part").toIntOrNull()
            if (id != null && items.none { it.id == id }) f.delete()
        }
    }

    /** Keluarkan unduhan samaran yang tidak sedang berjalan dari daftar. */
    fun dropPrivate(ctx: Context) {
        for (it in items) {
            if (it.priv != null && it.state != RUNNING) {
                items.remove(it)
                part(ctx, it.id).delete()
            }
        }
    }

    @Synchronized
    fun newId(): Int = nextId++

    fun find(id: Int): DlItem? = items.firstOrNull { it.id == id }

    fun part(ctx: Context, id: Int): File {
        val dir = File(ctx.filesDir, "dl")
        dir.mkdirs()
        return File(dir, "$id.part")
    }

    @Synchronized
    fun save() {
        try {
            val a = JSONArray()
            for (it in items) {
                if (it.priv != null) continue
                val o = JSONObject()
                o.put("id", it.id).put("url", it.url).put("referer", it.referer ?: "")
                    .put("ua", it.ua).put("hint", it.hint ?: "").put("created", it.created)
                    .put("name", it.name).put("mime", it.mime ?: "").put("total", it.total)
                    .put("done", it.done).put("state", it.state).put("uri", it.uri ?: "")
                    .put("error", it.error ?: "").put("ranged", it.ranged)
                    .put("block", it.block).put("bits", it.bits).put("fixed", it.fixedName ?: "")
                a.put(o)
            }
            val tmp = File(file.path + ".tmp")
            tmp.writeText(a.toString())
            tmp.renameTo(file)
        } catch (e: Exception) {
        }
    }

    /** Hapus satu entri daftar beserta berkas sementaranya. */
    fun remove(ctx: Context, id: Int) {
        val it = find(id) ?: return
        items.remove(it)
        part(ctx, id).delete()
        save()
    }

    /** Hapus entri unduhan yang sudah selesai atau gagal. */
    fun clearHistory(ctx: Context): Int {
        var n = 0
        for (it in items) {
            if (it.state == DONE || it.state == FAILED) {
                items.remove(it)
                part(ctx, it.id).delete()
                n++
            }
        }
        save()
        return n
    }
}
