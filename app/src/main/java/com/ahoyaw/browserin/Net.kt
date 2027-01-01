package com.ahoyaw.browserin

import android.net.Uri
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object Net {
    val io: ExecutorService = Executors.newCachedThreadPool()

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(DnsGate)
            .followRedirects(true)
            .followSslRedirects(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

/** CookieJar yang membaca cookie dari CookieManager. */
object WebCookieJar : ManagerCookieJar({ CookieManager.getInstance() })

open class ManagerCookieJar(private val manager: () -> CookieManager?) : CookieJar {
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {}

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val raw = manager()?.getCookie(url.toString()) ?: return emptyList()
        val out = ArrayList<Cookie>()
        for (p in raw.split(';')) {
            val i = p.indexOf('=')
            if (i <= 0) continue
            val n = p.substring(0, i).trim()
            val v = p.substring(i + 1).trim()
            try {
                out.add(Cookie.Builder().name(n).value(v).hostOnlyDomain(url.host).build())
            } catch (_: Exception) {
            }
        }
        return out
    }
}

/** Deteksi dan pemeriksaan berkas media serta aliran video dari URL dan jaringan. */
object Media {
    private val audioExt = setOf("mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac")
    private val directVideoExt = setOf("mp4", "webm", "mkv", "mov", "m4v", "3gp", "flv", "f4v", "avi", "wmv", "mpg", "mpeg")
    private val directExt = directVideoExt + audioExt
    private val mediaExt = directExt + setOf("ts", "m4s")
    private val streamExt = setOf("m3u8", "m3u", "mpd")
    private val junk = setOf(
        "js", "css", "html", "htm", "json", "png", "jpg", "jpeg", "gif", "webp", "svg", "ico",
        "woff", "woff2", "ttf", "otf", "map", "txt", "xml", "avif", "bmp", "wasm", "pdf"
    )
    val imgExt = setOf("jpg", "jpeg", "png", "gif", "webp", "avif", "bmp", "svg", "ico", "heic", "jfif", "apng")

    /** Informasi satu berkas media (kind: 'v' video, 'a' audio, 'i' gambar). */
    class Info(
        val url: String, val name: String, val mime: String, val size: Long,
        val stream: Boolean, val kind: Char
    ) {
        var visible = false
    }

    fun kindOfExt(url: String): Char {
        val e = extOf(url)
        return when {
            e in imgExt -> 'i'
            e in audioExt -> 'a'
            else -> 'v'
        }
    }

    fun sniffImage(url: String, accept: String?): Boolean =
        extOf(url) in imgExt || accept?.lowercase()?.startsWith("image/") == true

    fun extOf(url: String): String {
        val p = url.substringBefore('?').substringBefore('#')
        return if (p.endsWith("/")) "" else p.substringAfterLast('.', "").lowercase()
    }

    fun isMedia(url: String): Boolean = extOf(url) in directExt

    /** Periksa apakah permintaan jaringan merupakan kandidat media atau aliran video. */
    fun sniff(url: String, range: String?, dest: String?): Boolean {
        val e = extOf(url)
        if (e in mediaExt || e in streamExt) return true
        if (dest == "video" || dest == "audio") return true
        val l = url.lowercase()
        if ("videoplayback" in l || "mime=video" in l || "mime=audio" in l ||
            "mime%3dvideo" in l || "mime%3daudio" in l || ".m3u8" in l || ".mpd" in l
        ) return true
        return range != null && range.startsWith("bytes=") && e !in junk
    }

    /** Periksa satu URL melalui permintaan ringan untuk memastikan tipe, nama, dan ukurannya. */
    fun probe(url: String, referer: String?, ua: String, jar: CookieJar = WebCookieJar): Info? {
        try {
            val c = Net.client.newBuilder().cookieJar(jar)
                .callTimeout(10, TimeUnit.SECONDS).build()

            fun call(range: String?): Response {
                val b = Request.Builder().url(url)
                    .header("User-Agent", ua)
                    .header("Accept-Encoding", "identity")
                if (!referer.isNullOrBlank()) b.header("Referer", referer)
                if (range != null) b.header("Range", range)
                return c.newCall(b.build()).execute()
            }

            var resp = call("bytes=0-0")
            if (resp.code != 206 && resp.code != 200) {
                resp.close()
                resp = call(null)
            }
            resp.use { r ->
                if (r.code != 206 && r.code != 200) return null
                val ct = r.header("Content-Type")?.substringBefore(';')?.trim()?.lowercase() ?: ""
                val size = if (r.code == 206) {
                    r.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull() ?: -1L
                } else {
                    r.body?.contentLength() ?: -1L
                }
                val e = extOf(url)
                val lUrl = url.lowercase()
                val stream = ct.contains("mpegurl") || ct == "application/dash+xml" ||
                    e in streamExt || ".m3u8" in lUrl || ".mpd" in lUrl
                val genericCt = ct.isEmpty() || ct == "application/octet-stream" || ct == "binary/octet-stream"
                val kind = when {
                    ct.startsWith("image/") -> 'i'
                    ct.startsWith("audio/") -> 'a'
                    ct.startsWith("video/") || stream -> 'v'
                    genericCt && e in imgExt -> 'i'
                    genericCt && e in mediaExt -> kindOfExt(url)
                    genericCt && ("videoplayback" in lUrl || "mime=video" in lUrl || "mime%3dvideo" in lUrl) -> 'v'
                    else -> '?'
                }
                if (kind == '?') return null
                if (kind != 'i' && !stream && e != "ts" && size in 0..2048) return null
                var name: String? = null
                val cd = r.header("Content-Disposition")
                if (cd != null) {
                    val m = Regex("filename\\*?\\s*=\\s*(?:[^']*'')?\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(cd)
                    if (m != null) name = Uri.decode(m.groupValues[1].trim())
                }
                if (name.isNullOrBlank()) {
                    name = r.request.url.pathSegments.lastOrNull { it.isNotEmpty() }?.let { Uri.decode(it) }
                }
                var n = (name ?: "media").replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().take(120)
                if (n.isBlank()) n = "media"
                val finalMime = when {
                    stream && (e == "m3u8" || ct.contains("mpegurl")) -> "application/vnd.apple.mpegurl"
                    e == "ts" && genericCt -> "video/mp2t"
                    else -> ct.ifEmpty { "application/octet-stream" }
                }
                if (!n.contains('.')) {
                    val x = when {
                        finalMime == "application/vnd.apple.mpegurl" -> "m3u8"
                        finalMime == "video/mp2t" -> "ts"
                        else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(finalMime)
                    }
                    if (x != null) n = "$n.$x"
                }
                return Info(url, n, finalMime, size, stream, kind)
            }
        } catch (_: Exception) {
            return null
        }
    }
}
