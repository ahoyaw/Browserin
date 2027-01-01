package com.ahoyaw.browserin

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.app.NotificationCompat
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object Downloads {
    const val ACT_PAUSE = "com.ahoyaw.browserin.DL_PAUSE"
    const val ACT_RESUME = "com.ahoyaw.browserin.DL_RESUME"
    const val ACT_CANCEL = "com.ahoyaw.browserin.DL_CANCEL"

    fun start(ctx: Context, url: String, page: String?, hint: String? = null, mime: String? = null, name: String? = null, priv: String? = null) {
        val i = Intent(ctx, DownloadService::class.java)
            .putExtra("url", url)
            .putExtra("referer", Privacy.referer(page))
            .putExtra("hint", hint)
            .putExtra("mime", mime)
            .putExtra("fixed", name)
            .putExtra("priv", priv)
            .putExtra("ua", Privacy.userAgent(ctx))
        ctx.startForegroundService(i)
    }

    private fun send(ctx: Context, act: String, id: Int) {
        ctx.startForegroundService(Intent(ctx, DownloadService::class.java).setAction(act).putExtra("id", id))
    }

    fun cleanName(name: String) = name.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
        .trim().trimStart('.').take(150).ifBlank { "unduhan" }

    /** Buat berkas tertunda di folder unduhan aplikasi. */
    fun pending(ctx: Context, name: String, mime: String): Uri? {
        val cv = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Browserin")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        return ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)
    }

    /** Tampilkan berkas tertunda yang sudah lengkap. */
    fun publish(ctx: Context, uri: Uri) {
        val cv = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        ctx.contentResolver.update(uri, cv, null, null)
    }

    /** Kirim status unduhan ke layar aktif, atau tampilkan sebagai toast. */
    fun announce(ctx: Context, item: DlItem, ev: Int) {
        val app = ctx.applicationContext
        Handler(Looper.getMainLooper()).post {
            if (!Dl.emit(item, ev)) {
                val msg = if (ev == 0) "Unduhan dimulai" else "Unduhan selesai: ${item.name}"
                Toast.makeText(app, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun pause(ctx: Context, id: Int) = send(ctx, ACT_PAUSE, id)
    fun resume(ctx: Context, id: Int) = send(ctx, ACT_RESUME, id)
    fun cancel(ctx: Context, id: Int) = send(ctx, ACT_CANCEL, id)
}

/** Berkas dari halaman yang ditulis per potongan dan tercatat di daftar unduhan. */
class PageFile(ctx: Context, name: String, mime: String, total: Long, priv: String?) {
    private val app = ctx.applicationContext
    private val uri = Downloads.pending(app, name, mime) ?: throw IOException("Gagal membuat berkas")
    private val out = app.contentResolver.openOutputStream(uri) ?: run {
        app.contentResolver.delete(uri, null, null)
        throw IOException("Gagal menulis berkas")
    }
    private val item = DlItem(Dl.newId(), Dl.LOCAL, null, "", null, System.currentTimeMillis())
    private var open = true

    init {
        item.name = name
        item.mime = mime
        item.total = total
        item.uri = uri.toString()
        item.priv = priv
        Dl.items.add(item)
        Dl.save()
        Downloads.announce(app, item, 0)
    }

    /** Tulis satu potongan. Hasil false berarti unduhan sudah berhenti. */
    @Synchronized
    fun write(b: ByteArray, n: Int): Boolean {
        if (open && item in Dl.items) {
            try {
                out.write(b, 0, n)
                item.done += n
                return true
            } catch (e: IOException) {
            }
        }
        close(false)
        return false
    }

    /** Akhiri berkas: simpan bila lengkap, hapus bila tidak. */
    @Synchronized
    fun close(ok: Boolean) {
        if (!open) return
        open = false
        var saved = false
        try {
            out.close()
            if (ok && item in Dl.items && (item.total < 0 || item.done == item.total)) {
                Downloads.publish(app, uri)
                saved = true
            }
        } catch (e: Exception) {
        }
        if (saved) {
            item.total = item.done
            item.state = Dl.DONE
            Downloads.announce(app, item, 1)
        } else {
            app.contentResolver.delete(uri, null, null)
            item.uri = null
            item.state = Dl.FAILED
            item.error = "Tidak selesai"
        }
        Dl.save()
    }
}

/**
 * Unduhan paralel yang bisa dijeda dan dilanjutkan.
 * Berkas dibagi menjadi blok Range. Jumlah koneksi per berkas dan unduhan bersamaan diatur di Pengaturan.
 * Blok yang sudah selesai dicatat, jadi unduhan yang dijeda atau terputus lanjut dari blok berikutnya.
 */
class DownloadService : Service() {
    private val exec = Executors.newCachedThreadPool()
    private val jobs = ConcurrentHashMap<Int, Job>()
    private val queue = ArrayList<Int>()
    private var active = 0

    @Volatile
    private var lastStart = 0
    private lateinit var nm: NotificationManager

    @Volatile
    private var lastNotify = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "Unduhan", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        lastStart = startId
        startForeground(1, summary(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

        val id = i?.getIntExtra("id", -1) ?: -1
        when (i?.action) {
            Downloads.ACT_PAUSE -> jobs[id]?.stop = PAUSE
            Downloads.ACT_CANCEL -> {
                val j = jobs[id]
                if (j != null) j.stop = CANCEL else Dl.remove(this, id)
            }
            Downloads.ACT_RESUME -> {
                val it = Dl.find(id)
                if (it != null && jobs[id] == null && it.state != Dl.DONE) launch(it)
            }
            else -> {
                val url = i?.getStringExtra("url")
                if (url != null) {
                    val it = DlItem(
                        Dl.newId(), url, i.getStringExtra("referer"), i.getStringExtra("ua") ?: "",
                        i.getStringExtra("hint"), System.currentTimeMillis()
                    )
                    it.mime = i.getStringExtra("mime")
                    it.priv = i.getStringExtra("priv")
                    it.fixedName = i.getStringExtra("fixed")?.trim()?.ifEmpty { null }
                    Dl.items.add(it)
                    Dl.save()
                    launch(it)
                }
            }
        }
        if (jobs.isEmpty()) stopNow()
        return START_NOT_STICKY
    }

    private fun launch(item: DlItem) {
        item.state = Dl.RUNNING
        item.error = null
        Downloads.announce(this@DownloadService, item, 0)
        val job = Job(item)
        jobs[item.id] = job
        exec.execute {
            try {
                job.run()
            } catch (e: Throwable) {
                job.fail(e.message ?: "Gagal")
            } finally {
                jobs.remove(item.id)
                if (jobs.isEmpty()) stopNow() else notifySummary(true)
            }
        }
    }

    private fun stopNow() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(lastStart)
    }

    override fun onDestroy() {
        exec.shutdown()
        super.onDestroy()
    }

    // ------------------------------------------------------------ notifikasi

    private fun summary(): android.app.Notification {
        val act = Dl.items.filter { it.state == Dl.RUNNING }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, DownloadsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val b = NotificationCompat.Builder(this, CH)
            .setSmallIcon(R.drawable.ic_notif)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
        if (act.isEmpty()) return b.setContentTitle("Browserin").setContentText("Unduhan berjalan").build()
        val done = act.sumOf { it.done }
        val known = act.all { it.total > 0 }
        val total = act.sumOf { maxOf(it.total, 0L) }
        b.setContentTitle(if (act.size == 1) act[0].name.ifBlank { "Unduhan" } else "Mengunduh ${act.size} berkas")
        b.setContentText(if (known) "${Fmt.size(done)} / ${Fmt.size(total)}" else Fmt.size(done))
        if (known && total > 0) b.setProgress(100, (done * 100 / total).toInt().coerceIn(0, 100), false)
        else b.setProgress(0, 0, true)
        if (act.size == 1) {
            val pi = PendingIntent.getService(
                this, act[0].id,
                Intent(this, DownloadService::class.java).setAction(Downloads.ACT_PAUSE).putExtra("id", act[0].id),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            b.addAction(R.drawable.ic_n_pause, "Jeda", pi)
        }
        return b.build()
    }

    private fun notifySummary(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastNotify < 600) return
        lastNotify = now
        try {
            nm.notify(1, summary())
        } catch (e: Exception) {
        }
    }

    // ------------------------------------------------------------ pekerjaan

    private inner class Job(val item: DlItem) {
        @Volatile
        var stop = 0
        val client = Net.client.newBuilder().cookieJar(Incognito.jar(item.priv)).build()

        private fun req(range: String?): Request {
            val b = Request.Builder().url(item.url)
                .header("User-Agent", item.ua)
                .header("Accept-Encoding", "identity")
            if (!item.referer.isNullOrBlank()) b.header("Referer", item.referer)
            if (range != null) b.header("Range", range)
            return b.build()
        }

        /** Tunggu sampai jumlah unduhan aktif di bawah batas. */
        private fun takeSlot(): Boolean {
            synchronized(queue) { queue.add(item.id) }
            item.waiting = true
            while (stop == 0) {
                val ok = synchronized(queue) {
                    if (queue.firstOrNull() == item.id && active < Prefs.dlMax) {
                        queue.removeAt(0)
                        active++
                        true
                    } else false
                }
                if (ok) {
                    item.waiting = false
                    return true
                }
                Thread.sleep(300)
            }
            synchronized(queue) { queue.remove(item.id) }
            item.waiting = false
            return false
        }

        fun run() {
            notifySummary(true)
            val slot = takeSlot()
            try {
                work()
            } finally {
                if (slot) synchronized(queue) { active-- }
            }
        }

        private fun work() {
            val part = Dl.part(this@DownloadService, item.id)
            notifySummary(true)
            val isHlsUrl = Media.extOf(item.url) == "m3u8" || item.url.lowercase().contains(".m3u8") ||
                item.mime?.contains("mpegurl", true) == true
            if (isHlsUrl) {
                if (stop == 0) hls(part)
            } else {
                if (stop == 0 && item.name.isBlank()) probe()
                if (stop == 0) {
                    if (item.mime?.contains("mpegurl", true) == true || Media.extOf(item.name) == "m3u8") {
                        hls(part)
                    } else if (item.ranged) ranged(part) else single(part)
                }
            }
            when (stop) {
                PAUSE -> {
                    item.state = Dl.PAUSED
                    Dl.save()
                    return
                }
                CANCEL -> {
                    Dl.remove(this@DownloadService, item.id)
                    return
                }
            }
            if (item.ranged && part.length() != item.total) throw IOException("Ukuran berkas tidak cocok")
            val mime = item.mime?.takeIf { it != "application/octet-stream" }
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(item.name.substringAfterLast('.', "").lowercase())
                ?: "application/octet-stream"
            val uri = publish(part, item.name, mime)
            item.uri = uri.toString()
            item.mime = mime
            item.done = if (item.total > 0) item.total else item.done
            item.state = Dl.DONE
            Dl.save()
            finished(uri, mime)
        }

        private fun probe() {
            var total = -1L
            var ranged = false
            var name = ""
            var mime: String? = item.mime
            client.newCall(req("bytes=0-0")).execute().use { r ->
                when (r.code) {
                    206 -> {
                        total = r.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull() ?: -1L
                        ranged = total > 0
                    }
                    200 -> total = r.body?.contentLength() ?: -1L
                    else -> throw IOException("HTTP ${r.code}")
                }
                name = item.fixedName ?: nameFrom(r.header("Content-Disposition"), r.request.url, item.hint)
                val ct = r.header("Content-Type")?.substringBefore(';')?.trim()
                if (!ct.isNullOrBlank() && ct != "application/octet-stream") mime = ct
            }
            if (!name.contains('.')) {
                val e = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
                if (e != null) name = "$name.$e"
            }
            item.mime = mime
            item.total = total
            item.ranged = ranged
            if (ranged) {
                val bs = maxOf(BLOCK_MIN, total / 4096L + 1)
                item.block = bs
                item.bits = "0".repeat(((total + bs - 1) / bs).toInt())
            }
            item.name = name
            Dl.save()
        }

        private fun fetchBytes(u: String): ByteArray {
            val b = Request.Builder().url(u).header("User-Agent", item.ua)
            if (!item.referer.isNullOrBlank()) b.header("Referer", item.referer)
            client.newCall(b.build()).execute().use { r ->
                if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                return (r.body ?: throw IOException("Kosong")).bytes()
            }
        }

        private fun attrOf(line: String, key: String): String? {
            val m = Regex("$key=(?:\"([^\"]+)\"|([^,\\s]+))", RegexOption.IGNORE_CASE).find(line) ?: return null
            return (m.groupValues[1].ifEmpty { m.groupValues[2] }).trim()
        }

        private fun parseIv(hex: String?, seq: Long): ByteArray {
            val clean = hex?.removePrefix("0x")?.removePrefix("0X")
            if (clean != null && clean.length == 32) {
                return ByteArray(16) { i -> clean.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
            }
            val iv = ByteArray(16)
            var v = seq
            for (i in 15 downTo 8) {
                iv[i] = (v and 0xFF).toByte()
                v = v ushr 8
            }
            return iv
        }

        /** Unduh aliran HLS (.m3u8) dan gabungkan segmennya menjadi satu berkas video. */
        private fun hls(part: File) {
            item.ranged = false
            item.total = -1L
            item.done = 0L

            var plUrl = item.url.toHttpUrlOrNull() ?: throw IOException("URL tidak valid")
            var text = String(fetchBytes(plUrl.toString()), Charsets.UTF_8)
            val lines = text.lines().map { it.trim() }
            if (lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
                var bestBw = -1L
                var bestUrl: HttpUrl? = null
                var i = 0
                while (i < lines.size) {
                    if (lines[i].startsWith("#EXT-X-STREAM-INF")) {
                        val bw = attrOf(lines[i], "BANDWIDTH")?.toLongOrNull() ?: 0L
                        var j = i + 1
                        while (j < lines.size && (lines[j].isEmpty() || lines[j].startsWith("#"))) j++
                        if (j < lines.size) {
                            val u = plUrl.resolve(lines[j])
                            if (u != null && bw >= bestBw) {
                                bestBw = bw
                                bestUrl = u
                            }
                        }
                        i = j
                    }
                    i++
                }
                if (bestUrl != null) {
                    plUrl = bestUrl
                    text = String(fetchBytes(plUrl.toString()), Charsets.UTF_8)
                }
            }

            class Seg(val url: String, val keyUrl: String?, val iv: ByteArray)
            val segs = ArrayList<Seg>()
            var initUrl: String? = null
            var curKeyUrl: String? = null
            var curIvHex: String? = null
            var seq = 0L
            for (raw in text.lines()) {
                val l = raw.trim()
                if (l.isEmpty()) continue
                when {
                    l.startsWith("#EXT-X-MEDIA-SEQUENCE:") -> seq = l.substringAfter(':').trim().toLongOrNull() ?: 0L
                    l.startsWith("#EXT-X-MAP:") -> attrOf(l, "URI")?.let { u ->
                        initUrl = plUrl.resolve(u)?.toString()
                    }
                    l.startsWith("#EXT-X-KEY:") -> {
                        val method = attrOf(l, "METHOD")?.uppercase()
                        curKeyUrl = if (method == "AES-128") attrOf(l, "URI")?.let { plUrl.resolve(it)?.toString() } else null
                        curIvHex = attrOf(l, "IV")
                    }
                    !l.startsWith("#") -> {
                        val su = plUrl.resolve(l)?.toString() ?: continue
                        segs.add(Seg(su, curKeyUrl, parseIv(curIvHex, seq)))
                        seq++
                    }
                }
            }
            if (segs.isEmpty()) throw IOException("Playlist kosong")

            val mp4 = initUrl != null || segs.first().url.substringBefore('?').endsWith(".m4s", true) ||
                segs.first().url.substringBefore('?').endsWith(".mp4", true)
            val base = (item.fixedName ?: item.name.ifBlank { nameFrom(null, plUrl, item.hint) })
                .replace(Regex("\\.(m3u8?|txt)$", RegexOption.IGNORE_CASE), "")
                .ifBlank { "video" }
            item.name = if (mp4) "$base.mp4" else "$base.ts"
            item.mime = if (mp4) "video/mp4" else "video/mp2t"
            Dl.save()

            val keys = ConcurrentHashMap<String, ByteArray>()
            fun decrypt(data: ByteArray, keyUrl: String?, iv: ByteArray): ByteArray {
                if (keyUrl == null) return data
                val kb = keys.getOrPut(keyUrl) { fetchBytes(keyUrl) }
                val c = Cipher.getInstance("AES/CBC/PKCS5Padding")
                c.init(Cipher.DECRYPT_MODE, SecretKeySpec(kb, "AES"), IvParameterSpec(iv))
                return c.doFinal(data)
            }

            val pool = Executors.newFixedThreadPool(Prefs.dlParts)
            try {
                part.outputStream().use { out ->
                    if (stop == 0) {
                        initUrl?.let { u ->
                            val initBytes = fetchBytes(u)
                            out.write(initBytes)
                            item.done += initBytes.size
                            notifySummary()
                        }
                    }
                    val batch = maxOf(1, Prefs.dlParts)
                    var idx = 0
                    while (idx < segs.size && stop == 0) {
                        val end = minOf(segs.size, idx + batch)
                        val futures = (idx until end).map { k ->
                            pool.submit(java.util.concurrent.Callable {
                                val s = segs[k]
                                var tries = 0
                                while (true) {
                                    if (stop != 0) return@Callable ByteArray(0)
                                    try {
                                        return@Callable decrypt(fetchBytes(s.url), s.keyUrl, s.iv)
                                    } catch (e: IOException) {
                                        if (++tries > 3 || stop != 0) throw e
                                        Thread.sleep(600L * tries)
                                    }
                                }
                                @Suppress("UNREACHABLE_CODE")
                                ByteArray(0)
                            })
                        }
                        for (f in futures) {
                            val bytes = f.get()
                            if (stop != 0) break
                            out.write(bytes)
                            item.done += bytes.size
                            notifySummary()
                        }
                        idx = end
                    }
                }
            } finally {
                pool.shutdownNow()
            }
            if (stop != 0) {
                part.delete()
                item.done = 0
            }
        }

        // ---- satu aliran, tidak bisa dilanjutkan dari tengah

        private fun single(part: File) {
            item.done = 0
            client.newCall(req(null)).execute().use { r ->
                if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                val body = r.body ?: throw IOException("Kosong")
                if (item.total <= 0) item.total = body.contentLength()
                body.byteStream().use { input ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(65536)
                        while (true) {
                            if (stop != 0) break
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            item.done += n
                            notifySummary()
                        }
                    }
                }
            }
            if (stop != 0) {
                part.delete()
                item.done = 0
            }
        }

        // ---- blok paralel

        private fun ranged(part: File) {
            val total = item.total
            val bs = item.block
            val nb = ((total + bs - 1) / bs).toInt()
            val bits = BooleanArray(nb)
            val saved = item.bits
            if (saved.length == nb && part.exists() && part.length() == total) {
                for (i in 0 until nb) bits[i] = saved[i] == '1'
            } else {
                RandomAccessFile(part, "rw").use { it.setLength(total) }
            }
            fun blockLen(b: Int) = minOf(bs, total - b * bs)
            val done = AtomicLong(0)
            for (b in 0 until nb) if (bits[b]) done.addAndGet(blockLen(b))
            item.done = done.get()

            val claimed = bits.copyOf()
            val remaining = bits.count { !it }
            val n = maxOf(1, minOf(Prefs.dlParts, remaining))
            val fail = AtomicReference<Throwable?>(null)

            fun claim(): Int = synchronized(claimed) {
                for (i in claimed.indices) if (!claimed[i]) {
                    claimed[i] = true
                    return@synchronized i
                }
                -1
            }

            fun bitsString(): String = synchronized(bits) {
                val sb = StringBuilder(nb)
                for (v in bits) sb.append(if (v) '1' else '0')
                sb.toString()
            }

            fun fetch(b: Int) {
                val s = b * bs
                val e = s + blockLen(b) - 1
                var pos = s
                var got = 0L
                var tries = 0
                RandomAccessFile(part, "rw").use { raf ->
                    val ch = raf.channel
                    while (pos <= e) {
                        if (stop != 0) {
                            done.addAndGet(-got)
                            return
                        }
                        try {
                            client.newCall(req("bytes=$pos-$e")).execute().use { r ->
                                if (r.code != 206) throw IOException("Server mengabaikan Range")
                                val src = (r.body ?: throw IOException("Kosong")).byteStream()
                                val buf = ByteArray(65536)
                                while (pos <= e) {
                                    if (stop != 0) {
                                        done.addAndGet(-got)
                                        return
                                    }
                                    val k = src.read(buf)
                                    if (k < 0) break
                                    val m = minOf(k.toLong(), e - pos + 1).toInt()
                                    val bb = ByteBuffer.wrap(buf, 0, m)
                                    var w = pos
                                    while (bb.hasRemaining()) w += ch.write(bb, w)
                                    pos += m
                                    got += m
                                    done.addAndGet(m.toLong())
                                }
                            }
                            if (pos <= e) throw IOException("Koneksi terputus")
                        } catch (ex: IOException) {
                            tries++
                            if (stop != 0 || tries > 4) {
                                done.addAndGet(-got)
                                throw ex
                            }
                            Thread.sleep(800L * tries)
                        }
                    }
                }
                synchronized(bits) { bits[b] = true }
            }

            val pool = Executors.newFixedThreadPool(n)
            val futures = ArrayList<java.util.concurrent.Future<*>>()
            try {
                for (w in 0 until n) {
                    futures.add(pool.submit(Runnable {
                        try {
                            while (stop == 0 && fail.get() == null) {
                                val b = claim()
                                if (b < 0) break
                                fetch(b)
                            }
                        } catch (t: Throwable) {
                            fail.compareAndSet(null, t)
                        }
                    }))
                }
                var lastSave = 0L
                while (futures.any { !it.isDone }) {
                    Thread.sleep(250)
                    item.done = done.get()
                    notifySummary()
                    val now = System.currentTimeMillis()
                    if (now - lastSave > 2000) {
                        lastSave = now
                        item.bits = bitsString()
                        Dl.save()
                    }
                }
            } finally {
                pool.shutdownNow()
                item.done = done.get()
                item.bits = bitsString()
                Dl.save()
            }
            fail.get()?.let { throw it }
            if (stop == 0 && bits.any { !it }) throw IOException("Unduhan tidak lengkap")
        }

        // ---- hasil

        private fun publish(tmp: File, name: String, mime: String): Uri {
            val uri = Downloads.pending(this@DownloadService, name, mime) ?: throw IOException("Gagal membuat berkas")
            try {
                val out = contentResolver.openOutputStream(uri) ?: throw IOException("Gagal menulis berkas")
                out.use { o -> tmp.inputStream().use { it.copyTo(o, 65536) } }
                Downloads.publish(this@DownloadService, uri)
            } catch (e: Exception) {
                contentResolver.delete(uri, null, null)
                throw e
            }
            tmp.delete()
            return uri
        }

        private fun finished(uri: Uri, mime: String) {
            val view = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi = PendingIntent.getActivity(
                this@DownloadService, item.id, view,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            try {
                nm.notify(
                    100000 + item.id,
                    NotificationCompat.Builder(this@DownloadService, CH)
                        .setSmallIcon(R.drawable.ic_notif)
                        .setContentTitle(item.name)
                        .setContentText("Unduhan selesai")
                        .setContentIntent(pi)
                        .setAutoCancel(true)
                        .build()
                )
            } catch (_: Exception) {
            }
            Downloads.announce(this@DownloadService, item, 1)
        }

        fun fail(msg: String) {
            if (stop == CANCEL) {
                Dl.remove(this@DownloadService, item.id)
                return
            }
            item.state = Dl.FAILED
            item.error = msg
            Dl.save()
        }
    }

    private fun nameFrom(cd: String?, url: HttpUrl, hint: String?): String {
        var n: String? = null
        if (cd != null) {
            val m1 = Regex("filename\\*\\s*=\\s*[^']*''([^;]+)", RegexOption.IGNORE_CASE).find(cd)
            if (m1 != null) n = Uri.decode(m1.groupValues[1].trim().trim('"'))
            if (n.isNullOrBlank()) {
                val m2 = Regex("filename\\s*=\\s*\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(cd)
                if (m2 != null) n = m2.groupValues[1].trim()
            }
        }
        if (n.isNullOrBlank()) n = hint
        if (n.isNullOrBlank()) {
            n = url.pathSegments.lastOrNull { it.isNotEmpty() }?.let { Uri.decode(it) }
        }
        return Downloads.cleanName(n.orEmpty())
    }

    companion object {
        const val CH = "downloads"
        const val PAUSE = 1
        const val CANCEL = 2
        const val BLOCK_MIN = 2L * 1024 * 1024
    }
}
