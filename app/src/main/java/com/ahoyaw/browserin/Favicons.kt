package com.ahoyaw.browserin

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import androidx.core.widget.ImageViewCompat
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** Penyimpanan dan pemuatan ikon situs (favicon). */
object Favicons {
    private val cache = LruCache<String, Bitmap>(128)
    private val failed = ConcurrentHashMap.newKeySet<String>()
    private val main = Handler(Looper.getMainLooper())

    private fun dir(ctx: Context) = File(ctx.filesDir, "favicons").apply { mkdirs() }

    private fun safeHost(host: String): String =
        host.lowercase().trim().replace(Regex("[^a-z0-9._-]"), "_")

    private fun scale(bmp: Bitmap): Bitmap {
        val max = maxOf(bmp.width, bmp.height)
        if (max <= 64) return bmp
        val s = 64f / max
        return Bitmap.createScaledBitmap(bmp, maxOf(1, (bmp.width * s).toInt()), maxOf(1, (bmp.height * s).toInt()), true)
    }

    /** Simpan ikon situs ke memori dan disk. */
    fun save(ctx: Context, host: String, bmp: Bitmap) {
        val h = safeHost(host)
        if (h.isEmpty()) return
        val scaled = scale(bmp)
        cache.put(h, scaled)
        failed.remove(h)
        val app = ctx.applicationContext
        Net.io.execute {
            try {
                FileOutputStream(File(dir(app), "$h.png")).use { scaled.compress(Bitmap.CompressFormat.PNG, 90, it) }
            } catch (_: Exception) {
            }
        }
    }

    /** Tampilkan ikon situs pada ImageView dengan cadangan ikon bola dunia. */
    fun bind(ctx: Context, host: String, iv: ImageView, priv: Boolean = false, fallbackTint: Int? = null) {
        val h = safeHost(host)
        iv.tag = h
        if (h.isEmpty()) {
            setFallback(iv, fallbackTint)
            return
        }
        cache.get(h)?.let {
            ImageViewCompat.setImageTintList(iv, null)
            iv.setImageBitmap(it)
            return
        }
        setFallback(iv, fallbackTint)
        if (priv) return

        val app = ctx.applicationContext
        val ua = Privacy.userAgent(app)
        Net.io.execute {
            val f = File(dir(app), "$h.png")
            var bmp = if (f.exists()) try { BitmapFactory.decodeFile(f.path) } catch (_: Exception) { null } else null
            if (bmp == null && h !in failed) {
                bmp = fetch(app, h, ua)
            }
            if (bmp != null) {
                val scaled = scale(bmp)
                cache.put(h, scaled)
                main.post {
                    if (iv.tag == h) {
                        ImageViewCompat.setImageTintList(iv, null)
                        iv.setImageBitmap(scaled)
                    }
                }
            }
        }
    }

    private fun setFallback(iv: ImageView, tint: Int?) {
        iv.setImageResource(R.drawable.ic_globe)
        ImageViewCompat.setImageTintList(iv, tint?.let { ColorStateList.valueOf(it) })
    }

    private fun fetch(ctx: Context, host: String, ua: String): Bitmap? {
        return try {
            val c = Net.client.newBuilder().callTimeout(5, TimeUnit.SECONDS).build()
            val req = Request.Builder().url("https://$host/favicon.ico").header("User-Agent", ua).build()
            c.newCall(req).execute().use { r ->
                val body = r.body
                if (!r.isSuccessful || body == null || body.contentLength() > 512_000L) {
                    failed.add(host)
                    return null
                }
                val bytes = body.bytes()
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp == null) {
                    failed.add(host)
                    return null
                }
                val scaled = scale(bmp)
                try {
                    FileOutputStream(File(dir(ctx), "$host.png")).use { scaled.compress(Bitmap.CompressFormat.PNG, 90, it) }
                } catch (_: Exception) {
                }
                scaled
            }
        } catch (_: Exception) {
            failed.add(host)
            null
        }
    }

    /** Hapus ikon dari disk kecuali untuk host yang dipertahankan. */
    fun pruneExcept(ctx: Context, keepHosts: Set<String>) {
        val keep = keepHosts.map { safeHost(it) }.toSet()
        Net.io.execute {
            dir(ctx).listFiles()?.forEach { f ->
                val name = f.nameWithoutExtension
                if (name !in keep) {
                    f.delete()
                    cache.remove(name)
                }
            }
        }
    }
}
