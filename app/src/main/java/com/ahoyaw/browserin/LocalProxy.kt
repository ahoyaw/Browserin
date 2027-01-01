package com.ahoyaw.browserin

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

/** Proxy HTTP CONNECT lokal untuk menyalurkan lalu lintas WebView melalui DnsGate. */
object LocalProxy {
    private val pool = Executors.newCachedThreadPool()

    @Volatile
    private var server: ServerSocket? = null

    @Synchronized
    fun start(): Int {
        server?.let { if (!it.isClosed) return it.localPort }
        val s = ServerSocket(0, 64, InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)))
        server = s
        pool.execute {
            while (!s.isClosed) {
                try {
                    val c = s.accept()
                    pool.execute { handle(c) }
                } catch (e: IOException) {
                    break
                }
            }
        }
        return s.localPort
    }

    private fun handle(client: Socket) {
        var up: Socket? = null
        var opened: String? = null
        try {
            client.soTimeout = 15000
            val cin = client.getInputStream()
            val cout = client.getOutputStream()
            val first = readLine(cin) ?: return
            while (true) {
                val h = readLine(cin) ?: return
                if (h.isEmpty()) break
            }
            val parts = first.split(' ')
            if (parts.size < 3 || parts[0] != "CONNECT") {
                reply(cout, 405, "Method Not Allowed")
                return
            }
            val auth = parts[1]
            val host: String
            val port: Int
            if (auth.startsWith("[")) {
                val e = auth.indexOf(']')
                host = auth.substring(1, e)
                port = auth.substring(e + 2).toIntOrNull() ?: 443
            } else {
                host = auth.substringBeforeLast(':')
                port = auth.substringAfterLast(':', "443").toIntOrNull() ?: 443
            }
            if (host.isEmpty() || port !in 1..65535) {
                reply(cout, 400, "Bad Request")
                return
            }
            val addrs = try {
                DnsGate.resolveStrict(host)
            } catch (e: Exception) {
                reply(cout, 502, "DNS Failed")
                return
            }
            for (a in addrs) {
                try {
                    val s = Socket()
                    s.connect(InetSocketAddress(a, port), 10000)
                    up = s
                    break
                } catch (e: IOException) {
                }
            }
            val target = up
            if (target == null) {
                reply(cout, 502, "Connect Failed")
                return
            }
            target.tcpNoDelay = true
            Stats.open(host)
            opened = host
            val tin = target.getInputStream()
            val tout = target.getOutputStream()
            cout.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
            cout.flush()
            client.soTimeout = 600000
            target.soTimeout = 600000
            val t = target
            pool.execute {
                try {
                    pump(tin, cout, host)
                } catch (e: Exception) {
                }
                closeQuiet(client)
                closeQuiet(t)
            }
            pump(cin, tout, host)
        } catch (e: Exception) {
        } finally {
            opened?.let { Stats.close(it) }
            closeQuiet(client)
            closeQuiet(up)
        }
    }

    private fun pump(i: InputStream, o: OutputStream, host: String) {
        val b = ByteArray(16384)
        try {
            while (true) {
                val n = i.read(b)
                if (n < 0) break
                o.write(b, 0, n)
                Stats.onBytes(host, n)
            }
        } catch (e: IOException) {
        }
    }

    private fun reply(o: OutputStream, code: Int, msg: String) {
        o.write("HTTP/1.1 $code $msg\r\nConnection: close\r\nContent-Length: 0\r\n\r\n".toByteArray())
        o.flush()
    }

    private fun readLine(i: InputStream): String? {
        val sb = StringBuilder()
        while (true) {
            val c = i.read()
            if (c < 0) return if (sb.isEmpty()) null else sb.toString()
            if (c == '\n'.code) return sb.toString().trimEnd('\r')
            sb.append(c.toChar())
            if (sb.length > 8192) return null
        }
    }

    private fun closeQuiet(s: Socket?) {
        try {
            s?.close()
        } catch (e: IOException) {
        }
    }
}
