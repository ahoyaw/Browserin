package com.ahoyaw.browserin

import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Base64InputStream
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONArray
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Pemindahan berkas blob:, data:, dan filesystem: dari halaman ke folder Unduhan. */
object PageGrab {
    private class Job(
        val web: WebView, val url: String, val failed: () -> Unit,
        var ready: ((String, String, String, Long) -> Unit)?
    ) {
        @Volatile var file: PageFile? = null
    }

    private val jobs = ConcurrentHashMap<String, Job>()
    private val main = Handler(Looper.getMainLooper())

    private fun call(j: Job, cmd: String, id: String) =
        j.web.evaluateJavascript("window.__brDl&&__brDl(${JSONArray(listOf(cmd, j.url, id))})", null)

    /** Kunci pendek untuk mencari nama berkas milik url di halaman. */
    fun key(url: String) = "${url.length}${url.takeLast(80)}"

    /** Minta halaman menyiapkan berkas, lalu serahkan token, nama, tipe, dan ukurannya ke ready. */
    fun request(web: WebView, url: String, failed: () -> Unit, ready: (String, String, String, Long) -> Unit) {
        val id = UUID.randomUUID().toString()
        val job = Job(web, url, failed, ready)
        jobs[id] = job
        call(job, "info", id)
        main.postDelayed({ if (jobs[id]?.ready != null) end(id, false) }, 10000)
    }

    /** Alirkan isi berkas dari halaman ke file. */
    fun send(id: String, file: PageFile) {
        val j = jobs[id] ?: return file.close(false)
        j.file = file
        call(j, "send", id)
    }

    /** Batalkan sesi dan lepaskan berkas yang ditahan halaman. */
    fun cancel(id: String) {
        jobs.remove(id)?.let { call(it, "send", id) }
    }

    fun info(id: String, name: String, type: String, size: Long) {
        main.post {
            val j = jobs[id] ?: return@post
            val ready = j.ready ?: return@post
            j.ready = null
            ready(id, name, type, size)
        }
    }

    fun write(id: String, data: String): Boolean {
        val f = jobs[id]?.file ?: return false
        val b = Base64.decode(data, Base64.DEFAULT)
        return f.write(b, b.size)
    }

    fun end(id: String, ok: Boolean) {
        val j = jobs.remove(id) ?: return
        j.file?.close(ok) ?: main.post { j.failed() }
    }

    /** Akhiri semua sesi milik web. */
    fun abort(web: WebView) {
        for ((id, j) in jobs) if (j.web === web) end(id, false)
    }

    /** Dekode URL data: bertahap ke file. */
    fun copyData(url: String, file: PageFile) {
        var i = url.indexOf(',') + 1
        if (i == 0) return file.close(false)
        val raw = object : InputStream() {
            override fun read(): Int {
                if (i >= url.length) return -1
                val c = url[i++]
                if (c == '%' && i + 1 < url.length) {
                    val h = Character.digit(url[i], 16)
                    val l = Character.digit(url[i + 1], 16)
                    if (h >= 0 && l >= 0) {
                        i += 2
                        return h * 16 + l
                    }
                }
                return c.code and 255
            }
        }
        var ok = false
        try {
            val src = if (url.substring(0, i - 1).endsWith(";base64", true)) Base64InputStream(raw, Base64.DEFAULT) else raw
            val b = ByteArray(65536)
            while (true) {
                val n = src.read(b)
                if (n < 0) {
                    ok = true
                    break
                }
                if (!file.write(b, n)) break
            }
        } catch (e: IOException) {
        }
        file.close(ok)
    }
}

/** Antarmuka yang dipanggil dari halaman. */
class PageBridge(private val web: AppWebView) {
    /** Pilih selektor kosmetik yang relevan. */
    @JavascriptInterface
    fun pick(tokens: String?): String = if (web.adLevel <= 0) "" else AdBlocker.matchGeneric(tokens.orEmpty())

    @JavascriptInterface
    fun dlInfo(id: String, name: String, type: String, size: String) = PageGrab.info(id, name, type, size.toLongOrNull() ?: -1L)

    @JavascriptInterface
    fun dlWrite(id: String, data: String): Boolean = PageGrab.write(id, data)

    @JavascriptInterface
    fun dlEnd(id: String, ok: Boolean) = PageGrab.end(id, ok)
}
