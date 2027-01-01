package com.ahoyaw.browserin

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import okhttp3.Call
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Mesin untuk daftar filter berformat umum dan hosts.
 * Mendukung cache biner (filters.bin), unduh paralel, aturan host/path/wildcard,
 * opsi ($third-party, $1p, $domain=, tipe resource, $popup, $important),
 * pengecualian "@@", serta selektor kosmetik umum dan khusus domain.
 */
object AdBlocker {
    private const val MAX_LIST_BYTES = 20L * 1024 * 1024
    private const val STD_GENERIC_LIMIT = 35000
    private const val CACHE_MAGIC = 0x42524649 // "BRFI"
    private const val CACHE_VERSION = 3

    const val T_SCRIPT = 1
    const val T_IMAGE = 2
    const val T_STYLE = 4
    const val T_FONT = 8
    const val T_MEDIA = 16
    const val T_XHR = 32
    const val T_SUBDOC = 64
    const val T_DOC = 128
    const val T_OTHER = 256
    const val T_PING = 512
    const val T_ALL = 1023
    private const val T_SUB_ANY = T_ALL and T_DOC.inv()

    private class NetRule(
        val exception: Boolean,
        val important: Boolean,
        val party: Int, // 0=semua, 1=first-party, 2=third-party
        val types: Int, // 0=semua/default, atau bitmask tipe
        val notTypes: Int,
        val incDoms: List<String>?,
        val excDoms: List<String>?,
        val useAfterHost: Boolean,
        val pat: String
    ) {
        @Volatile
        private var fn: ((String, String) -> Boolean)? = null

        fun matches(fullUrl: String, afterHost: String): Boolean {
            if (pat.isEmpty()) return true
            val f = fn ?: compilePattern(pat, useAfterHost).also { fn = it }
            return f(fullUrl, afterHost)
        }
    }

    private class NegCosmetic(val negDoms: List<String>, val sel: String)

    private class Db(
        val hosts: HashSet<String>,
        val hostsTp: HashSet<String>,
        val exceptions: HashSet<String>,
        val hostRules: HashMap<String, ArrayList<NetRule>>,
        val tokenBloom: LongArray,
        val tokenRules: HashMap<Int, ArrayList<NetRule>>,
        val fallbackRules: ArrayList<NetRule>,
        val siteCss: HashMap<String, ArrayList<Pair<List<String>?, String>>>,
        val negCss: ArrayList<NegCosmetic>,
        val genericStd: String
    )

    @Volatile
    private var db: Db? = null
    private val busy = AtomicBoolean(false)
    private val readyLatch = java.util.concurrent.CountDownLatch(1)

    /** Tahan permintaan sampai daftar filter siap atau batas waktu habis. */
    fun awaitReady(ms: Long) {
        if (readyLatch.count == 0L) return
        try {
            readyLatch.await(ms, java.util.concurrent.TimeUnit.MILLISECONDS)
        } catch (e: InterruptedException) {
        }
    }

    /** Jumlah filter jaringan dan kosmetik pada build terakhir. */
    fun counts(): Pair<Int, Int> = Prefs.sp.getInt("stat_net", 0) to Prefs.sp.getInt("stat_cos", 0)

    private val badSel = listOf(
        ":-abp-", ":has-text", ":xpath", ":matches-", ":upward", ":remove", ":style",
        ":contains", ":min-text", ":watch-attr", ":others", "{", "}", "\\", ";"
    )

    /** Cek apakah teks berbentuk host. */
    fun isHostLiteral(s: String): Boolean {
        val len = s.length
        if (len < 3) return false
        var dot = false
        var prevDot = true
        for (i in 0 until len) {
            val c = s[i]
            when {
                c in 'a'..'z' || c in '0'..'9' -> prevDot = false
                c == '-' -> {
                    if (prevDot || i == len - 1) return false
                    prevDot = false
                }
                c == '.' -> {
                    if (prevDot || i == len - 1) return false
                    dot = true
                    prevDot = true
                }
                else -> return false
            }
        }
        return dot
    }

    fun init(ctx: Context) {
        val app = ctx.applicationContext
        Net.io.execute {
            try {
                if (!loadCache(app)) rebuild(app)
            } finally {
                // Lepas penahan halaman setelah filter lokal siap.
                readyLatch.countDown()
            }
            val missing = Prefs.filterUrls.any { !listFile(app, it).exists() }
            if (Prefs.autoUpdate || missing) {
                val last = Prefs.sp.getLong("lists_updated", 0L)
                val stale = System.currentTimeMillis() - last > 3L * 86_400_000L
                if (stale || missing) update(app, onlyMissing = !stale && missing)
            }
        }
    }

    /** Judul daftar dari baris "Title:" di berkas yang sudah diunduh. Null jika belum ada. */
    fun listTitle(ctx: Context, url: String): String? {
        val f = listFile(ctx, url)
        if (!f.exists()) return null
        return try {
            f.bufferedReader().useLines { seq ->
                seq.take(40).firstNotNullOfOrNull { l ->
                    val m = Regex("""^[!#]\s*Title:\s*(.+)$""", RegexOption.IGNORE_CASE).find(l.trim())
                    m?.groupValues?.get(1)?.trim()?.ifEmpty { null }
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun forget(ctx: Context, url: String) {
        listFile(ctx, url).delete()
    }

    fun reload(ctx: Context) {
        val app = ctx.applicationContext
        Net.io.execute { rebuild(app) }
    }

    fun updateIfStale(ctx: Context) {
        val last = Prefs.sp.getLong("lists_updated", 0L)
        val stale = System.currentTimeMillis() - last > 3L * 86_400_000L
        val missing = Prefs.filterUrls.any { !listFile(ctx, it).exists() }
        if (stale || missing) Net.io.execute { update(ctx, onlyMissing = !stale && missing) }
    }

    /** Waktu unduh terakhir berkas daftar, 0 jika belum ada. */
    fun fileTime(ctx: Context, url: String): Long = listFile(ctx, url).lastModified()

    private val loading: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val errors = ConcurrentHashMap<String, String>()
    private val again = AtomicBoolean(false)
    @Volatile
    private var cancelled = false
    private val activeCalls: MutableSet<Call> = ConcurrentHashMap.newKeySet()
    private val main = Handler(Looper.getMainLooper())

    /** Dipanggil di thread utama saat status unduh daftar berubah. */
    @Volatile
    var onStatus: (() -> Unit)? = null

    fun isLoading(url: String) = url in loading
    fun isUpdating(): Boolean = busy.get()
    fun errorOf(url: String): String? = errors[url]

    fun cancelUpdate() {
        cancelled = true
        again.set(false)
        for (c in activeCalls) c.cancel()
        changed()
    }

    private fun changed() {
        main.post { onStatus?.invoke() }
    }

    /** Hapus berkas hasil unduhan semua daftar dan cache biner. URL tetap ada. */
    fun clearData(ctx: Context): Boolean {
        File(ctx.filesDir, "scriptlets.txt").delete()
        if (!busy.compareAndSet(false, true)) return false
        val app = ctx.applicationContext
        Net.io.execute {
            try {
                File(app.filesDir, "lists").listFiles()?.forEach { it.delete() }
                cacheFile(app).delete()
                errors.clear()
                Prefs.sp.edit().remove("lists_updated").apply()
                rebuild(app)
            } finally {
                busy.set(false)
                changed()
            }
        }
        return true
    }

    private fun listFile(ctx: Context, url: String): File {
        val dir = File(ctx.filesDir, "lists")
        dir.mkdirs()
        return File(dir, Integer.toHexString(url.hashCode()) + ".txt")
    }

    private fun cacheFile(ctx: Context): File = File(ctx.filesDir, "filters.bin")

    /** Unduh daftar filter secara paralel. Mengembalikan jumlah daftar yang berhasil. */
    fun update(ctx: Context, onlyMissing: Boolean = false): Int {
        if (!busy.compareAndSet(false, true)) {
            again.set(true)
            return 0
        }
        cancelled = false
        val ok = AtomicInteger(0)
        try {
            var missingOnly = onlyMissing
            do {
                again.set(false)
                val todo = Prefs.filterUrls.filter { !missingOnly || !listFile(ctx, it).exists() }
                if (todo.isEmpty()) break
                loading.addAll(todo)
                changed()
                val workers = minOf(4, todo.size)
                val pool = Executors.newFixedThreadPool(workers)
                try {
                    val futures = todo.map { u ->
                        pool.submit(Callable {
                            if (cancelled) {
                                loading.remove(u)
                                return@Callable
                            }
                            try {
                                download(ctx, u)
                                errors.remove(u)
                                ok.incrementAndGet()
                            } catch (e: Exception) {
                                if (!cancelled) errors[u] = e.message ?: "Gagal"
                            } finally {
                                loading.remove(u)
                                changed()
                            }
                        })
                    }
                    for (f in futures) {
                        try {
                            f.get()
                        } catch (e: Exception) {
                        }
                    }
                } finally {
                    pool.shutdownNow()
                }
                missingOnly = true
            } while (again.get() && !cancelled)
            if (ok.get() > 0) Prefs.sp.edit().putLong("lists_updated", System.currentTimeMillis()).apply()
            if (!cancelled || ok.get() > 0) rebuild(ctx)
        } finally {
            activeCalls.clear()
            loading.clear()
            busy.set(false)
            changed()
        }
        return ok.get()
    }

    private fun download(ctx: Context, u: String) {
        val req = Request.Builder().url(u).header("User-Agent", "Browserin").build()
        val call = Net.client.newCall(req)
        activeCalls.add(call)
        val target = listFile(ctx, u)
        val tmp = File(target.path + ".tmp")
        try {
            call.execute().use { r ->
                if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                val body = r.body ?: throw IOException("Kosong")
                var total = 0L
                tmp.outputStream().use { out ->
                    body.byteStream().use { input ->
                        val buf = ByteArray(32768)
                        while (true) {
                            if (cancelled || call.isCanceled()) throw IOException("Dibatalkan")
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > MAX_LIST_BYTES) throw IOException("Terlalu besar")
                            out.write(buf, 0, n)
                        }
                    }
                }
                target.delete()
                if (!tmp.renameTo(target)) throw IOException("Gagal menyimpan")
            }
        } catch (e: Exception) {
            tmp.delete()
            throw e
        } finally {
            activeCalls.remove(call)
        }
    }

    private fun compilePattern(pat: String, useAfterHost: Boolean): (String, String) -> Boolean {
        if (!pat.contains('*') && !pat.contains('^')) {
            val end = pat.endsWith("|")
            val start = pat.startsWith("|")
            val lit = pat.trim('|').lowercase()
            if (lit.isEmpty()) return { _, _ -> true }
            return if (useAfterHost) {
                if (end) { _, a -> a == lit } else { _, a -> a.startsWith(lit) }
            } else {
                when {
                    start && end -> { u, _ -> u == lit }
                    start -> { u, _ -> u.startsWith(lit) }
                    end -> { u, _ -> u.endsWith(lit) }
                    else -> { u, _ -> u.contains(lit) }
                }
            }
        }
        // Pencocokan wildcard * tanpa ^.
        if (!pat.contains('^')) {
            var s = pat
            val startAnchor = useAfterHost || s.startsWith("|")
            if (s.startsWith("|")) s = s.substring(1)
            val endAnchor = s.endsWith("|")
            if (endAnchor) s = s.substring(0, s.length - 1)
            val parts = s.lowercase().split('*').filter { it.isNotEmpty() }
            if (parts.isEmpty()) return { _, _ -> true }
            val hasStartLit = startAnchor && !s.startsWith("*")
            val hasEndLit = endAnchor && !s.endsWith("*")
            return { full, after ->
                val target = if (useAfterHost) after else full
                matchGlob(target, parts, hasStartLit, hasEndLit)
            }
        }
        val sb = StringBuilder()
        var s = pat
        val startAnchor = useAfterHost || s.startsWith("|")
        if (s.startsWith("|")) s = s.substring(1)
        val endAnchor = s.endsWith("|")
        if (endAnchor) s = s.substring(0, s.length - 1)
        if (startAnchor) sb.append('^')
        for (c in s) {
            when (c) {
                '*' -> sb.append(".*")
                '^' -> sb.append("(?:[^a-z0-9_.\\-%]|$)")
                else -> sb.append(Regex.escape(c.lowercase()))
            }
        }
        if (endAnchor) sb.append('$')
        val re = Regex(sb.toString())
        return if (useAfterHost) { _, a -> re.containsMatchIn(a) }
        else { u, _ -> re.containsMatchIn(u) }
    }

    private fun matchGlob(s: String, parts: List<String>, startLit: Boolean, endLit: Boolean): Boolean {
        var pos = 0
        val lastIdx = parts.size - 1
        for (i in parts.indices) {
            val p = parts[i]
            if (i == 0 && startLit) {
                if (!s.startsWith(p)) return false
                pos = p.length
            } else if (i == lastIdx && endLit) {
                if (s.length - pos < p.length || !s.endsWith(p)) return false
                pos = s.length
            } else {
                val found = s.indexOf(p, pos)
                if (found < 0) return false
                pos = found + p.length
            }
        }
        return true
    }

    private fun pack4(s: String, idx: Int): Int {
        return ((s[idx].code and 0xFF) shl 24) or
            ((s[idx + 1].code and 0xFF) shl 16) or
            ((s[idx + 2].code and 0xFF) shl 8) or
            (s[idx + 3].code and 0xFF)
    }

    private fun bloomHash(k: Int): Int {
        val h = k * 0x9E3779B9.toInt()
        return (h ushr 16) and 0xFFFF
    }

    private class Builder {
        val hosts = HashSet<String>()
        val hostsTp = HashSet<String>()
        val exceptions = HashSet<String>()
        val hostRules = HashMap<String, ArrayList<NetRule>>()
        val tokenBloom = LongArray(1024)
        val tokenRules = HashMap<Int, ArrayList<NetRule>>()
        val fallbackRules = ArrayList<NetRule>()
        val siteCss = HashMap<String, ArrayList<Pair<List<String>?, String>>>()
        val negCss = ArrayList<NegCosmetic>()
        val generic = LinkedHashSet<String>()
        var ruleCount = 0

        private fun selOk(sel: String): Boolean {
            if (sel.isEmpty() || sel.length > 350 || sel.startsWith("+js")) return false
            for (b in badSel) if (sel.contains(b)) return false
            var parens = 0
            var brackets = 0
            var quote = '\u0000'
            for (c in sel) {
                if (quote != '\u0000') {
                    if (c == quote) quote = '\u0000'
                    continue
                }
                when (c) {
                    '"', '\'' -> quote = c
                    '(' -> parens++
                    ')' -> if (--parens < 0) return false
                    '[' -> brackets++
                    ']' -> if (--brackets < 0) return false
                }
            }
            return parens == 0 && brackets == 0 && quote == '\u0000'
        }

        private fun bestToken(pat: String): String? {
            var best: String? = null
            var start = -1
            for (i in 0..pat.length) {
                val c = if (i < pat.length) pat[i] else '*'
                val sep = c == '*' || c == '^' || c == '|' || c == ':' || c == '/' || c.code > 127
                if (!sep && start < 0) {
                    start = i
                } else if (sep && start >= 0) {
                    val len = i - start
                    if (len >= 4) {
                        val sub = pat.substring(start, i).lowercase()
                        if (sub != "http" && sub != "https" && (best == null || len > best.length)) {
                            best = sub
                        }
                    }
                    start = -1
                }
            }
            return best
        }

        fun add(raw: String) {
            val l = raw.trim()
            if (l.isEmpty() || l[0] == '!' || l[0] == '[' || (l[0] == '#' && !l.startsWith("##"))) return

            if (l.startsWith("0.0.0.0 ") || l.startsWith("127.0.0.1 ")) {
                val h = l.substringAfter(' ').substringBefore('#').trim().substringBefore(' ').lowercase()
                if (h != "localhost" && isHostLiteral(h)) hosts.add(h)
                return
            }

            if (l.contains("#@#") || l.contains("#?#") || l.contains("#$#") || l.contains("#%#")) return

            val ci = l.indexOf("##")
            if (ci >= 0) {
                val sel = l.substring(ci + 2).trim()
                if (!selOk(sel)) return
                val doms = l.substring(0, ci)
                if (doms.isEmpty()) {
                    generic.add(sel)
                } else {
                    val pos = ArrayList<String>()
                    val neg = ArrayList<String>()
                    for (d in doms.split(',')) {
                        val dd = d.trim().lowercase()
                        if (dd.isEmpty()) continue
                        if (dd.startsWith("~")) neg.add(dd.substring(1)) else pos.add(dd)
                    }
                    if (pos.isEmpty() && neg.isNotEmpty()) {
                        negCss.add(NegCosmetic(neg, sel))
                    } else {
                        val negList = if (neg.isEmpty()) null else neg
                        for (pd in pos) siteCss.getOrPut(pd) { ArrayList() }.add(negList to sel)
                    }
                }
                return
            }

            val lowerL = l.lowercase()
            if (!l.contains('/') && isHostLiteral(lowerL)) {
                hosts.add(lowerL)
                return
            }

            var rule = l
            var exception = false
            if (rule.startsWith("@@")) {
                exception = true
                rule = rule.substring(2)
            }

            var party = 0
            var types = 0
            var notTypes = 0
            var important = false
            var incDoms: ArrayList<String>? = null
            var excDoms: ArrayList<String>? = null

            val di = rule.lastIndexOf('$')
            if (di > 0) {
                val optStr = rule.substring(di + 1)
                rule = rule.substring(0, di)
                if (optStr.isNotEmpty()) {
                    for (rawOpt in optStr.split(',')) {
                        val o = rawOpt.trim().lowercase()
                        if (o.isEmpty()) continue
                        when {
                            o == "third-party" || o == "3p" -> party = 2
                            o == "~third-party" || o == "~3p" || o == "first-party" || o == "1p" -> party = 1
                            o == "important" -> important = true
                            o == "all" -> types = types or T_ALL
                            o == "match-case" || o == "empty" || o.startsWith("redirect=") || o.startsWith("redirect-rule=") -> {}
                            o == "script" -> types = types or T_SCRIPT
                            o == "~script" -> notTypes = notTypes or T_SCRIPT
                            o == "image" -> types = types or T_IMAGE
                            o == "~image" -> notTypes = notTypes or T_IMAGE
                            o == "stylesheet" || o == "css" -> types = types or T_STYLE
                            o == "~stylesheet" || o == "~css" -> notTypes = notTypes or T_STYLE
                            o == "font" -> types = types or T_FONT
                            o == "~font" -> notTypes = notTypes or T_FONT
                            o == "media" -> types = types or T_MEDIA
                            o == "~media" -> notTypes = notTypes or T_MEDIA
                            o == "xmlhttprequest" || o == "xhr" -> types = types or T_XHR
                            o == "~xmlhttprequest" || o == "~xhr" -> notTypes = notTypes or T_XHR
                            o == "subdocument" || o == "frame" -> types = types or T_SUBDOC
                            o == "~subdocument" || o == "~frame" -> notTypes = notTypes or T_SUBDOC
                            o == "document" || o == "doc" || o == "popup" -> types = types or T_DOC
                            o == "~document" || o == "~doc" || o == "~popup" -> notTypes = notTypes or T_DOC
                            o == "ping" || o == "beacon" -> types = types or T_PING
                            o == "~ping" || o == "~beacon" -> notTypes = notTypes or T_PING
                            o == "other" || o == "object" || o == "object-subrequest" || o == "websocket" || o == "webrtc" ->
                                types = types or T_OTHER
                            o == "~other" || o == "~object" || o == "~websocket" ->
                                notTypes = notTypes or T_OTHER
                            o.startsWith("domain=") || o.startsWith("from=") -> {
                                val list = o.substringAfter('=')
                                for (d in list.split('|')) {
                                    val dd = d.trim()
                                    if (dd.isEmpty()) continue
                                    if (dd.startsWith("~")) {
                                        if (excDoms == null) excDoms = ArrayList()
                                        excDoms.add(dd.substring(1))
                                    } else {
                                        if (incDoms == null) incDoms = ArrayList()
                                        incDoms.add(dd)
                                    }
                                }
                            }
                            else -> return
                        }
                    }
                }
            }

            if (rule.isEmpty() || (rule.startsWith("/") && rule.endsWith("/") && rule.length > 2)) return

            if (rule.startsWith("||")) {
                val body = rule.substring(2)
                var end = body.length
                for (c in "/^*?:|") {
                    val i = body.indexOf(c)
                    if (i in 0 until end) end = i
                }
                val host = body.substring(0, end).lowercase()
                if (!isHostLiteral(host)) return
                val rest = body.substring(end)
                val pureHost = rest.isEmpty() || rest == "^" || rest == "^|" || rest == "|"
                val simpleOpts = !important && types == 0 && notTypes == 0 && incDoms == null && excDoms == null
                if (pureHost && simpleOpts) {
                    when {
                        exception && party == 0 -> exceptions.add(host)
                        !exception && party == 0 -> hosts.add(host)
                        !exception && party == 2 -> hostsTp.add(host)
                        else -> {
                            ruleCount++
                            hostRules.getOrPut(host) { ArrayList() }.add(
                                NetRule(exception, important, party, types, notTypes, incDoms, excDoms, true, "")
                            )
                        }
                    }
                    return
                }
                ruleCount++
                hostRules.getOrPut(host) { ArrayList() }.add(
                    NetRule(exception, important, party, types, notTypes, incDoms, excDoms, true, if (pureHost) "" else rest)
                )
                return
            }

            // Aturan umum (bukan ||): |https://..., /ads/*, *doubleclick*, dll.
            if (rule.length < 4) return
            val nr = NetRule(exception, important, party, types, notTypes, incDoms, excDoms, false, rule)
            ruleCount++
            val tok = bestToken(rule)
            if (tok != null) {
                val k = pack4(tok, 0)
                val b = bloomHash(k)
                tokenBloom[b ushr 6] = tokenBloom[b ushr 6] or (1L shl (b and 63))
                tokenRules.getOrPut(k) { ArrayList() }.add(nr)
            } else {
                fallbackRules.add(nr)
            }
        }
    }

    private fun batches(sels: Collection<String>): String {
        val sb = StringBuilder()
        var n = 0
        for (s in sels) {
            if (n > 0) sb.append(',')
            sb.append(s)
            if (++n == 64) {
                sb.append("{display:none!important}\n")
                n = 0
            }
        }
        if (n > 0) sb.append("{display:none!important}\n")
        return sb.toString()
    }

    private fun cacheSignature(ctx: Context): String {
        val sb = StringBuilder()
        for (u in Prefs.filterUrls) {
            val f = listFile(ctx, u)
            sb.append(u).append('|').append(if (f.exists()) "${f.lastModified()}:${f.length()}" else "-").append('\n')
        }
        sb.append("---\n")
        for (r in SiteRules.list()) {
            if (SiteRules.isNetworkRule(r)) sb.append(r).append('\n')
        }
        return sb.toString()
    }

    private fun writeStr(out: DataOutputStream, s: String) {
        val b = s.toByteArray(Charsets.UTF_8)
        out.writeInt(b.size)
        out.write(b)
    }

    private fun readStr(inp: DataInputStream): String {
        val len = inp.readInt()
        if (len < 0 || len > 32 * 1024 * 1024) throw IOException("Corrupt cache")
        val b = ByteArray(len)
        inp.readFully(b)
        return String(b, Charsets.UTF_8)
    }

    private fun writeStrList(out: DataOutputStream, l: List<String>?) {
        if (l == null) {
            out.writeInt(-1)
            return
        }
        out.writeInt(l.size)
        for (s in l) writeStr(out, s)
    }

    private fun readStrList(inp: DataInputStream): List<String>? {
        val n = inp.readInt()
        if (n < 0) return null
        val out = ArrayList<String>(n)
        for (i in 0 until n) out.add(readStr(inp))
        return out
    }

    private fun writeRule(out: DataOutputStream, r: NetRule) {
        val flags = (if (r.exception) 1 else 0) or (if (r.important) 2 else 0) or (if (r.useAfterHost) 4 else 0)
        out.writeByte(flags)
        out.writeByte(r.party)
        out.writeInt(r.types)
        out.writeInt(r.notTypes)
        writeStrList(out, r.incDoms)
        writeStrList(out, r.excDoms)
        writeStr(out, r.pat)
    }

    private fun readRule(inp: DataInputStream): NetRule {
        val flags = inp.readUnsignedByte()
        val party = inp.readUnsignedByte()
        val types = inp.readInt()
        val notTypes = inp.readInt()
        val inc = readStrList(inp)
        val exc = readStrList(inp)
        val pat = readStr(inp)
        return NetRule(
            (flags and 1) != 0, (flags and 2) != 0, party, types, notTypes,
            inc, exc, (flags and 4) != 0, pat
        )
    }

    private fun saveCache(ctx: Context, sig: String, d: Db, net: Int, cos: Int) {
        val target = cacheFile(ctx)
        val tmp = File(target.path + ".tmp")
        try {
            DataOutputStream(BufferedOutputStream(tmp.outputStream(), 32768)).use { out ->
                out.writeInt(CACHE_MAGIC)
                out.writeInt(CACHE_VERSION)
                writeStr(out, sig)
                out.writeInt(net)
                out.writeInt(cos)

                out.writeInt(d.hosts.size)
                for (s in d.hosts) writeStr(out, s)
                out.writeInt(d.hostsTp.size)
                for (s in d.hostsTp) writeStr(out, s)
                out.writeInt(d.exceptions.size)
                for (s in d.exceptions) writeStr(out, s)

                out.writeInt(d.hostRules.size)
                for ((k, list) in d.hostRules) {
                    writeStr(out, k)
                    out.writeInt(list.size)
                    for (r in list) writeRule(out, r)
                }

                out.writeInt(d.tokenRules.size)
                for ((k, list) in d.tokenRules) {
                    out.writeInt(k)
                    out.writeInt(list.size)
                    for (r in list) writeRule(out, r)
                }

                out.writeInt(d.fallbackRules.size)
                for (r in d.fallbackRules) writeRule(out, r)

                out.writeInt(d.siteCss.size)
                for ((k, list) in d.siteCss) {
                    writeStr(out, k)
                    out.writeInt(list.size)
                    for ((neg, sel) in list) {
                        writeStrList(out, neg)
                        writeStr(out, sel)
                    }
                }

                out.writeInt(d.negCss.size)
                for (nc in d.negCss) {
                    writeStrList(out, nc.negDoms)
                    writeStr(out, nc.sel)
                }

                writeStr(out, d.genericStd)
            }
            target.delete()
            if (!tmp.renameTo(target)) tmp.delete()
        } catch (e: Exception) {
            tmp.delete()
        }
    }

    private fun loadCache(ctx: Context): Boolean {
        val f = cacheFile(ctx)
        if (!f.exists()) return false
        return try {
            DataInputStream(BufferedInputStream(f.inputStream(), 32768)).use { inp ->
                if (inp.readInt() != CACHE_MAGIC || inp.readInt() != CACHE_VERSION) return false
                val sig = readStr(inp)
                if (sig != cacheSignature(ctx)) return false
                val net = inp.readInt()
                val cos = inp.readInt()

                val hostsN = inp.readInt()
                val hosts = HashSet<String>(hostsN * 4 / 3 + 16)
                for (i in 0 until hostsN) hosts.add(readStr(inp))

                val tpN = inp.readInt()
                val hostsTp = HashSet<String>(tpN * 4 / 3 + 16)
                for (i in 0 until tpN) hostsTp.add(readStr(inp))

                val excN = inp.readInt()
                val exceptions = HashSet<String>(excN * 4 / 3 + 16)
                for (i in 0 until excN) exceptions.add(readStr(inp))

                val hrN = inp.readInt()
                val hostRules = HashMap<String, ArrayList<NetRule>>(hrN * 4 / 3 + 16)
                for (i in 0 until hrN) {
                    val k = readStr(inp)
                    val m = inp.readInt()
                    val list = ArrayList<NetRule>(m)
                    for (j in 0 until m) list.add(readRule(inp))
                    hostRules[k] = list
                }

                val trN = inp.readInt()
                val tokenBloom = LongArray(1024)
                val tokenRules = HashMap<Int, ArrayList<NetRule>>(trN * 4 / 3 + 16)
                for (i in 0 until trN) {
                    val k = inp.readInt()
                    val b = bloomHash(k)
                    tokenBloom[b ushr 6] = tokenBloom[b ushr 6] or (1L shl (b and 63))
                    val m = inp.readInt()
                    val list = ArrayList<NetRule>(m)
                    for (j in 0 until m) list.add(readRule(inp))
                    tokenRules[k] = list
                }

                val fbN = inp.readInt()
                val fallbackRules = ArrayList<NetRule>(fbN)
                for (i in 0 until fbN) fallbackRules.add(readRule(inp))

                val scN = inp.readInt()
                val siteCss = HashMap<String, ArrayList<Pair<List<String>?, String>>>(scN * 4 / 3 + 16)
                for (i in 0 until scN) {
                    val k = readStr(inp)
                    val m = inp.readInt()
                    val list = ArrayList<Pair<List<String>?, String>>(m)
                    for (j in 0 until m) list.add(readStrList(inp) to readStr(inp))
                    siteCss[k] = list
                }

                val ncN = inp.readInt()
                val negCss = ArrayList<NegCosmetic>(ncN)
                for (i in 0 until ncN) {
                    val neg = readStrList(inp) ?: emptyList()
                    negCss.add(NegCosmetic(neg, readStr(inp)))
                }

                val genericStd = readStr(inp)
                db = Db(
                    hosts, hostsTp, exceptions, hostRules, tokenBloom, tokenRules,
                    fallbackRules, siteCss, negCss, genericStd
                )
                Prefs.sp.edit().putInt("stat_net", net).putInt("stat_cos", cos).apply()
                true
            }
        } catch (e: Exception) {
            f.delete()
            false
        }
    }

    private fun rebuild(ctx: Context) {
        val sig = cacheSignature(ctx)
        val b = Builder()
        for (u in Prefs.filterUrls) {
            val f = listFile(ctx, u)
            if (!f.exists()) continue
            try {
                f.bufferedReader().useLines { seq -> seq.forEach { b.add(it) } }
            } catch (e: Exception) {
            }
        }
        for (r in SiteRules.list()) {
            if (SiteRules.isNetworkRule(r)) b.add(r)
        }
        val std = b.generic.take(STD_GENERIC_LIMIT)
        val built = Db(
            b.hosts, b.hostsTp, b.exceptions, b.hostRules, b.tokenBloom, b.tokenRules,
            b.fallbackRules, b.siteCss, b.negCss, batches(std)
        )
        db = built
        val net = b.hosts.size + b.hostsTp.size + b.exceptions.size + b.ruleCount
        val cos = b.generic.size + b.negCss.size + b.siteCss.values.sumOf { it.size }
        Prefs.sp.edit().putInt("stat_net", net).putInt("stat_cos", cos).apply()
        saveCache(ctx, sig, built, net, cos)
    }

    private inline fun walk(h: String, f: (String) -> Boolean): Boolean {
        var s = h
        while (true) {
            if (f(s)) return true
            val i = s.indexOf('.')
            if (i < 0) return false
            s = s.substring(i + 1)
            if (s.indexOf('.') < 0) return false
        }
    }

    private fun domainMatch(host: String, d: String): Boolean = host == d || host.endsWith(".$d")

    fun detectType(u: Uri, isMainFrame: Boolean, headers: Map<String, String>?): Int {
        if (isMainFrame) return T_DOC
        if (headers != null) {
            val dest = (headers["Sec-Fetch-Dest"] ?: headers["sec-fetch-dest"])?.lowercase()
            when (dest) {
                "script" -> return T_SCRIPT
                "image" -> return T_IMAGE
                "style" -> return T_STYLE
                "font" -> return T_FONT
                "video", "audio" -> return T_MEDIA
                "iframe", "frame", "embed", "object" -> return T_SUBDOC
                "document" -> return T_DOC
                "empty" -> return T_XHR or T_PING or T_OTHER
            }
            val accept = (headers["Accept"] ?: headers["accept"])?.lowercase()
            if (accept != null) {
                if (accept.startsWith("image/")) return T_IMAGE
                if (accept.startsWith("text/css")) return T_STYLE
            }
        }
        val path = (u.encodedPath ?: "").lowercase()
        return when {
            path.endsWith(".js") || path.endsWith(".mjs") -> T_SCRIPT
            path.endsWith(".css") -> T_STYLE
            path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                path.endsWith(".gif") || path.endsWith(".webp") || path.endsWith(".svg") ||
                path.endsWith(".ico") || path.endsWith(".avif") -> T_IMAGE
            path.endsWith(".woff") || path.endsWith(".woff2") || path.endsWith(".ttf") ||
                path.endsWith(".otf") || path.endsWith(".eot") -> T_FONT
            path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".m3u8") ||
                path.endsWith(".mpd") || path.endsWith(".mp3") || path.endsWith(".m4a") -> T_MEDIA
            else -> T_SUB_ANY
        }
    }

    private fun ruleApplies(
        r: NetRule, pageHost: String, third: Boolean, typeMask: Int, fullUrl: String, afterHost: String
    ): Boolean {
        if (r.party == 2 && !third) return false
        if (r.party == 1 && third) return false
        val allowed = if (r.types == 0) T_ALL else r.types
        if ((typeMask and allowed) == 0) return false
        if (r.notTypes != 0 && (typeMask and r.notTypes.inv()) == 0) return false
        if (r.excDoms != null && pageHost.isNotEmpty() && r.excDoms.any { domainMatch(pageHost, it) }) return false
        if (r.incDoms != null) {
            if (pageHost.isEmpty() || r.incDoms.none { domainMatch(pageHost, it) }) return false
        }
        return r.matches(fullUrl, afterHost)
    }

    fun levelFor(host: String): Int = SiteRules.levelOverride(SiteRules.site(host)) ?: Prefs.adLevel

    /** Apakah permintaan ini harus diblokir. */
    fun block(
        u: Uri, pageHost: String, level: Int, isMainFrame: Boolean = false, headers: Map<String, String>? = null
    ): Boolean {
        if (level <= 0) return false
        val d = db ?: return false
        val h = u.host?.lowercase() ?: return false
        val ph = pageHost.lowercase()
        val third = ph.isNotEmpty() && SiteRules.site(h) != SiteRules.site(ph)
        val typeMask = detectType(u, isMainFrame, headers)
        val fullUrl = u.toString().lowercase()
        val schemeEnd = fullUrl.indexOf("://")
        val afterHostIdx = if (schemeEnd >= 0) fullUrl.indexOf('/', schemeEnd + 3) else -1
        val afterHost = if (afterHostIdx >= 0) fullUrl.substring(afterHostIdx) else ""

        // 1. Cek aturan $important.
        var blockedImp = false
        var hasException = false
        var blockedNorm = false

        walk(h) { k ->
            d.hostRules[k]?.let { list ->
                for (r in list) {
                    if (r.important && !r.exception && ruleApplies(r, ph, third, typeMask, fullUrl, afterHost)) {
                        blockedImp = true
                        return@walk true
                    }
                }
            }
            false
        }
        if (blockedImp) return true

        // 2. Cek pengecualian host & aturan
        if (walk(h) { it in d.exceptions }) return false
        walk(h) { k ->
            d.hostRules[k]?.let { list ->
                for (r in list) {
                    if (r.exception && ruleApplies(r, ph, third, typeMask, fullUrl, afterHost)) {
                        hasException = true
                        return@walk true
                    }
                }
            }
            false
        }
        if (hasException) return false

        // Cek token rules untuk pengecualian & blokir sekaligus
        var tokenBlock = false
        var tokenImpBlock = false
        if (d.tokenRules.isNotEmpty() && fullUrl.length >= 4) {
            val bloom = d.tokenBloom
            for (i in 0..fullUrl.length - 4) {
                val k = pack4(fullUrl, i)
                val b = bloomHash(k)
                if ((bloom[b ushr 6] and (1L shl (b and 63))) == 0L) continue
                val list = d.tokenRules[k] ?: continue
                for (r in list) {
                    if (!ruleApplies(r, ph, third, typeMask, fullUrl, afterHost)) continue
                    if (r.exception) hasException = true
                    else if (r.important) tokenImpBlock = true
                    else tokenBlock = true
                }
            }
        }
        for (r in d.fallbackRules) {
            if (!ruleApplies(r, ph, third, typeMask, fullUrl, afterHost)) continue
            if (r.exception) hasException = true
            else if (r.important) tokenImpBlock = true
            else tokenBlock = true
        }
        if (tokenImpBlock) return true
        if (hasException) return false

        // 3. Cek blokir host & aturan host
        if (walk(h) { it in d.hosts }) return true
        if (third && walk(h) { it in d.hostsTp }) return true
        walk(h) { k ->
            d.hostRules[k]?.let { list ->
                for (r in list) {
                    if (!r.exception && ruleApplies(r, ph, third, typeMask, fullUrl, afterHost)) {
                        blockedNorm = true
                        return@walk true
                    }
                }
            }
            false
        }
        return blockedNorm || tokenBlock
    }

    /** Selektor umum dipecah: kelas atau id tunggal dipasang hanya bila ada di halaman. */
    private class Generic(val source: String, val simple: HashSet<String>, val rest: String)

    @Volatile
    private var genericCache: Generic? = null
    private val SIMPLE = Regex("[.#][A-Za-z0-9_-]+")
    private const val HIDE = "{display:none!important}"

    private fun splitSelectors(s: String): List<String> {
        val out = ArrayList<String>()
        var depth = 0
        var quote: Char? = null
        var start = 0
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '\\' -> i++
                quote != null -> if (c == quote) quote = null
                c == '"' || c == '\'' -> quote = c
                c == '(' || c == '[' -> depth++
                c == ')' || c == ']' -> depth--
                c == ',' && depth == 0 -> {
                    out.add(s.substring(start, i))
                    start = i + 1
                }
            }
            i++
        }
        out.add(s.substring(start))
        return out
    }

    @Synchronized
    private fun generic(source: String): Generic {
        genericCache?.let { if (it.source === source) return it }
        val simple = HashSet<String>()
        val rest = StringBuilder()
        for (line in source.lineSequence()) {
            val other = ArrayList<String>()
            for (p in splitSelectors(line.removeSuffix(HIDE))) {
                val sel = p.trim()
                if (SIMPLE.matches(sel)) simple.add(sel) else if (sel.isNotEmpty()) other.add(sel)
            }
            if (other.isNotEmpty()) rest.append(other.joinToString(",")).append(HIDE).append('\n')
        }
        return Generic(source, simple, rest.toString()).also { genericCache = it }
    }

    /** Nama objek jembatan, acak tiap aplikasi dibuka. */
    val bridgeName = "_" + java.util.UUID.randomUUID().toString().replace("-", "").take(10)

    /** Dari daftar kelas dan id di halaman, kembalikan yang termasuk selektor iklan. */
    fun matchGeneric(tokens: String): String {
        val d = db ?: return ""
        val set = generic(d.genericStd).simple
        return tokens.split('\n').filter { it in set }.joinToString(",")
    }

    private fun cosmeticCss(host: String, level: Int): String {
        val sb = StringBuilder()
        val d = db
        val h = host.lowercase()
        if (d != null && level >= 2) {
            sb.append(generic(d.genericStd).rest)
            for (nc in d.negCss) {
                if (nc.negDoms.none { domainMatch(h, it) }) {
                    sb.append(nc.sel).append("{display:none!important}\n")
                }
            }
            walk(h) { k ->
                d.siteCss[k]?.forEach { (neg, sel) ->
                    if (neg == null || neg.none { domainMatch(h, it) }) {
                        sb.append(sel).append("{display:none!important}\n")
                    }
                }
                false
            }
        }
        for (s in SiteRules.rules(host)) sb.append(s).append("{display:none!important}\n")
        return sb.toString()
    }

    /** Kumpulkan kelas dan id, lalu pasang hanya selektor yang relevan. Perubahan DOM diproses berkala. */
    private const val SURVEY = "var b=window['__SL__'];if(b&&b.pick){var seen=new Set(),todo=[],timer=0;" +
        "var g=document.createElement('style');g.id='__br_css2';(document.head||document.documentElement).appendChild(g);" +
        "var scan=function(){timer=0;var q=[],add=function(k){if(!seen.has(k)){seen.add(k);q.push(k)}};" +
        "todo.splice(0).forEach(function(x){var n=x[0],l=x[1]&&n.querySelectorAll?n.querySelectorAll('[id],[class]'):[];" +
        "var f=function(e){if(typeof e.id==='string'&&e.id)add('#'+e.id);if(e.classList)for(var i=0;i<e.classList.length;i++)add('.'+e.classList[i])};" +
        "f(n);for(var i=0;i<l.length;i++)f(l[i])});" +
        "if(q.length){var h=b.pick(q.join('\\n'));if(h){var r=h+'{display:none!important}';" +
        "if(g.sheet)g.sheet.insertRule(r,g.sheet.cssRules.length);else g.textContent+=r}}};" +
        "var later=function(n,d){todo.push([n,d]);if(!timer)timer=setTimeout(scan,250)};" +
        "later(document.documentElement,true);" +
        "new MutationObserver(function(ms){ms.forEach(function(m){if(m.type==='attributes')later(m.target,false);" +
        "else m.addedNodes.forEach(function(n){if(n.nodeType===1)later(n,true)})})})" +
        ".observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class','id']})}"

    fun cosmeticScript(host: String, level: Int): String? {
        if (level <= 0) return null
        val css = cosmeticCss(host, level)
        val survey = if (level >= 2) SURVEY.replace("__SL__", bridgeName) else ""
        if (css.isEmpty() && survey.isEmpty()) return null
        return "(function(){if(document.getElementById('__br_css'))return;" +
            "var s=document.createElement('style');s.id='__br_css';s.textContent=" +
            JSONObject.quote(css) +
            ";(document.head||document.documentElement).appendChild(s);" + survey + "})();"
    }
}

/** Nama dan keterangan pilihan blokir iklan. */
object AdLevels {
    /** Nilai tersimpan: 0 mati, 2 nyala. */
    val values = listOf(0, 2)
    val short = listOf("Mati", "Nyala")
    val desc = listOf(
        "Semua iklan dan pelacak dibiarkan.",
        "Iklan dan pelacak ditolak, lalu sisa kotak iklan disembunyikan."
    )

    fun name(level: Int) = if (level <= 0) short[0] else short[1]
}

/** Aturan buatan pengguna ("Aturan saya") dan pilihan blokir per situs. */
object SiteRules {
    fun site(host: String): String {
        val h = host.lowercase()
        val p = h.split('.')
        if (p.size <= 2) return h
        val sld = p[p.size - 2]
        val tld = p.last()
        val three = tld.length == 2 && (sld in setOf("co", "com", "net", "org", "gov", "edu", "ac", "or", "go", "ne") ||
            tld == "id" && sld in setOf("web", "my", "sch", "biz", "desa", "mil"))
        return p.takeLast(if (three) 3 else 2).joinToString(".")
    }

    private fun load(key: String): JSONObject = try {
        JSONObject(Prefs.sp.getString(key, "{}") ?: "{}")
    } catch (e: Exception) {
        JSONObject()
    }

    private fun save(key: String, o: JSONObject) {
        Prefs.sp.edit().putString(key, o.toString()).apply()
    }

    private fun loadRules(): MutableList<String> {
        val raw = Prefs.sp.getString("custom_rules", "") ?: ""
        val out = ArrayList<String>()
        try {
            if (raw.startsWith("{")) {
                val o = JSONObject(raw)
                val keys = o.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val a = o.optJSONArray(k) ?: continue
                    for (i in 0 until a.length()) out.add((if (k == "*") "" else k) + "##" + a.getString(i))
                }
                saveRules(out)
            } else if (raw.startsWith("[")) {
                val a = JSONArray(raw)
                for (i in 0 until a.length()) out.add(a.getString(i))
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun saveRules(l: List<String>) {
        Prefs.sp.edit().putString("custom_rules", JSONArray(l).toString()).apply()
    }

    /** Apakah aturan ini adalah aturan filter jaringan (bukan selektor kosmetik). */
    fun isNetworkRule(rule: String): Boolean {
        if (rule.contains("##")) return false
        val l = rule.trim()
        if (l.isEmpty() || l[0] == '!' || l[0] == '[') return false
        return l.startsWith("||") || l.startsWith("@@") || l.startsWith("|") ||
            l.startsWith("0.0.0.0 ") || l.startsWith("127.0.0.1 ") ||
            l.startsWith("/") || l.startsWith("*") || l.contains('$') ||
            AdBlocker.isHostLiteral(l.lowercase())
    }

    /** Rapikan teks aturan filter. */
    fun normalize(text: String): String? {
        val t = text.trim()
        if (t.isEmpty()) return null
        val i = t.indexOf("##")
        if (i < 0) return t
        val doms = t.substring(0, i).split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.joinToString(",")
        val sel = t.substring(i + 2).trim()
        if (sel.isEmpty()) return null
        return "$doms##$sel"
    }

    private fun domainsOf(rule: String): List<String> =
        if (!rule.contains("##")) emptyList()
        else rule.substringBefore("##").split(',').map { it.trim() }.filter { it.isNotEmpty() }

    private fun selectorOf(rule: String): String =
        if (rule.contains("##")) rule.substringAfter("##") else rule

    private fun hostMatch(host: String, d: String) = host == d || host.endsWith(".$d")

    fun appliesTo(rule: String, host: String): Boolean {
        if (isNetworkRule(rule)) return false
        val h = host.lowercase()
        val ds = domainsOf(rule)
        val pos = ds.filter { !it.startsWith("~") }
        val neg = ds.filter { it.startsWith("~") }.map { it.substring(1) }
        if (neg.any { hostMatch(h, it) }) return false
        return pos.isEmpty() || pos.any { hostMatch(h, it) }
    }

    /** Keterangan cakupan aturan untuk ditampilkan. */
    fun scope(rule: String): String {
        if (isNetworkRule(rule)) {
            return if (rule.trim().startsWith("@@")) "Pengecualian jaringan" else "Aturan jaringan"
        }
        val ds = domainsOf(rule)
        if (ds.isEmpty()) return "Semua situs"
        val pos = ds.filter { !it.startsWith("~") }
        val neg = ds.filter { it.startsWith("~") }.map { it.substring(1) }
        val a = if (pos.isEmpty()) "Semua situs" else pos.joinToString(", ")
        return if (neg.isEmpty()) a else a + ", kecuali " + neg.joinToString(", ")
    }

    @Synchronized
    fun rules(host: String): List<String> =
        loadRules().filter { appliesTo(it, host) }.map { selectorOf(it) }

    @Synchronized
    fun list(): List<String> = loadRules()

    @Synchronized
    fun add(rule: String): Boolean {
        val l = loadRules()
        if (rule in l) return false
        l.add(rule)
        saveRules(l)
        return true
    }

    @Synchronized
    fun remove(rule: String) {
        val l = loadRules()
        if (l.remove(rule)) saveRules(l)
    }

    @Synchronized
    fun replace(old: String, new: String) {
        val l = loadRules()
        val i = l.indexOf(old)
        if (i < 0) return
        if (new != old && new in l) l.removeAt(i) else l[i] = new
        saveRules(l)
    }

    @Synchronized
    private fun storedLevel(siteKey: String): Int? {
        val o = load("site_levels")
        return if (o.has(siteKey)) o.optInt(siteKey, -1).takeIf { it in 0..3 }?.coerceAtMost(2) else null
    }

    fun levelOverride(siteKey: String): Int? = storedLevel(siteKey)?.let { if (it <= 0) 0 else 2 }

    @Synchronized
    fun levelSites(): List<String> = load("site_levels").keys().asSequence().toList()

    @Synchronized
    fun setLevel(siteKey: String, level: Int) {
        val o = load("site_levels")
        if (level < 0) o.remove(siteKey) else o.put(siteKey, level)
        save("site_levels", o)
    }
}
