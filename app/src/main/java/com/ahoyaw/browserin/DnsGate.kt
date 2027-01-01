package com.ahoyaw.browserin

import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.UnknownHostException
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** Resolver DNS kustom melalui DoH atau UDP/TCP. */
object DnsGate : Dns {
    private class Entry(val addrs: List<InetAddress>, val expires: Long)

    private val cache = ConcurrentHashMap<String, Entry>()
    private val rng = SecureRandom()

    private val dohClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    literal(hostname)?.let { return listOf(it) }
                    val ips = bootstrap[hostname] ?: throw UnknownHostException(hostname)
                    return ips.mapNotNull { literal(it) }
                }
            })
            .build()
    }

    /** Alamat IP bawaan untuk host DoH preset. */
    private val bootstrap = mapOf(
        "unfiltered.adguard-dns.com" to listOf(
            "94.140.14.140", "94.140.14.141", "2a10:50c0::1:ff", "2a10:50c0::2:ff"
        )
    )

    fun clearCache() = cache.clear()

    fun serverSpec(): String = when (Prefs.dnsPreset) {
        "off" -> "DNS sistem"
        "adguard" -> "https://unfiltered.adguard-dns.com/dns-query"
        "cloudflare" -> "https://1.1.1.1/dns-query"
        "google" -> "https://8.8.8.8/dns-query"
        "quad9" -> "https://9.9.9.9/dns-query"
        else -> Prefs.dnsCustom.trim()
    }

    override fun lookup(hostname: String): List<InetAddress> =
        if (Prefs.dnsEnabled) resolveStrict(hostname) else Dns.SYSTEM.lookup(hostname)

    fun literal(h: String): InetAddress? {
        val v4 = h.split('.')
        val isV4 = v4.size == 4 && v4.all { p -> p.isNotEmpty() && p.length <= 3 && p.all { it.isDigit() } && p.toInt() <= 255 }
        if (!isV4 && !h.contains(':')) return null
        return try {
            InetAddress.getByName(h)
        } catch (e: Exception) {
            null
        }
    }

    @Throws(UnknownHostException::class)
    fun resolveStrict(host0: String): List<InetAddress> {
        val host = host0.trim('.').lowercase()
        literal(host)?.let { return listOf(it) }
        val now = System.currentTimeMillis()
        cache[host]?.let { if (it.expires > now) return it.addrs }

        val spec = serverSpec()
        val out = ArrayList<InetAddress>()
        var ttl = Long.MAX_VALUE
        var lastError: Exception? = null
        for (type in intArrayOf(1, 28)) {
            try {
                val q = DnsWire.build(host, type)
                val resp = if (spec.startsWith("https://")) doh(spec, q) else udp(spec, q)
                if (resp.size < 12 || resp[0] != q[0] || resp[1] != q[1]) throw IOException("Respons DNS tidak cocok")
                val (addrs, t) = DnsWire.parse(resp, type)
                out.addAll(addrs)
                if (addrs.isNotEmpty()) ttl = minOf(ttl, t)
            } catch (e: Exception) {
                lastError = e
            }
        }
        if (out.isEmpty()) {
            throw UnknownHostException("DNS gagal untuk $host: ${lastError?.message ?: "tidak ada jawaban"}")
        }
        val sec = if (ttl == Long.MAX_VALUE) 60L else ttl.coerceIn(30L, 3600L)
        cache[host] = Entry(out, now + sec * 1000)
        return out
    }

    private fun doh(url: String, q: ByteArray): ByteArray {
        val u = url.toHttpUrlOrNull() ?: throw IOException("URL DoH tidak valid")
        if (literal(u.host) == null && bootstrap[u.host] == null) throw IOException("URL DoH harus memakai alamat IP")
        val req = Request.Builder().url(u)
            .header("Accept", "application/dns-message")
            .post(q.toRequestBody("application/dns-message".toMediaType()))
            .build()
        dohClient.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("DoH ${r.code}")
            val body = r.body ?: throw IOException("DoH kosong")
            return body.bytes()
        }
    }

    private fun udp(server: String, q: ByteArray): ByteArray {
        val addr = literal(server) ?: throw IOException("Server DNS harus berupa alamat IP")
        DatagramSocket().use { s ->
            s.soTimeout = 3000
            s.send(DatagramPacket(q, q.size, addr, 53))
            val buf = ByteArray(4096)
            val p = DatagramPacket(buf, buf.size)
            s.receive(p)
            val r = p.data.copyOf(p.length)
            val truncated = r.size >= 4 && (r[2].toInt() and 0x02) != 0
            return if (truncated) tcp(addr, q) else r
        }
    }

    private fun tcp(addr: InetAddress, q: ByteArray): ByteArray {
        Socket().use { s ->
            s.connect(InetSocketAddress(addr, 53), 3000)
            s.soTimeout = 3000
            val o = s.getOutputStream()
            o.write(byteArrayOf((q.size shr 8).toByte(), q.size.toByte()))
            o.write(q)
            o.flush()
            val i = DataInputStream(s.getInputStream())
            val len = i.readUnsignedShort()
            val r = ByteArray(len)
            i.readFully(r)
            return r
        }
    }

    internal fun newId(): Int = rng.nextInt(65536)
}

object DnsWire {
    fun build(host: String, type: Int): ByteArray {
        val o = ByteArrayOutputStream()
        val id = DnsGate.newId()
        o.write(id shr 8); o.write(id and 255)
        o.write(0x01); o.write(0x00)
        o.write(0); o.write(1)
        for (i in 0 until 6) o.write(0)
        for (label in java.net.IDN.toASCII(host).split('.')) {
            val b = label.toByteArray(Charsets.US_ASCII)
            if (b.isEmpty() || b.size > 63) throw IOException("Nama host tidak valid")
            o.write(b.size)
            o.write(b)
        }
        o.write(0)
        o.write(type shr 8); o.write(type and 255)
        o.write(0); o.write(1)
        return o.toByteArray()
    }

    private fun u16(r: ByteArray, p: Int): Int {
        if (p + 2 > r.size) throw IOException("DNS rusak")
        return ((r[p].toInt() and 255) shl 8) or (r[p + 1].toInt() and 255)
    }

    private fun skipName(r: ByteArray, s: Int): Int {
        var p = s
        while (true) {
            if (p >= r.size) throw IOException("DNS rusak")
            val l = r[p].toInt() and 255
            if (l == 0) return p + 1
            if ((l and 0xC0) == 0xC0) return p + 2
            p += 1 + l
        }
    }

    fun parse(r: ByteArray, want: Int): Pair<List<InetAddress>, Long> {
        if (r.size < 12) throw IOException("DNS terlalu pendek")
        val rcode = r[3].toInt() and 15
        if (rcode != 0) throw IOException("DNS rcode $rcode")
        val qd = u16(r, 4)
        val an = u16(r, 6)
        var p = 12
        for (i in 0 until qd) p = skipName(r, p) + 4
        val out = ArrayList<InetAddress>()
        var ttl = Long.MAX_VALUE
        for (i in 0 until an) {
            p = skipName(r, p)
            val t = u16(r, p)
            val tl = (u16(r, p + 4).toLong() shl 16) or u16(r, p + 6).toLong()
            val len = u16(r, p + 8)
            p += 10
            if (p + len > r.size) throw IOException("DNS rusak")
            if (t == want && ((t == 1 && len == 4) || (t == 28 && len == 16))) {
                out.add(InetAddress.getByAddress(r.copyOfRange(p, p + len)))
                ttl = minOf(ttl, tl)
            }
            p += len
        }
        return Pair(out, if (ttl == Long.MAX_VALUE) 60L else ttl)
    }
}
