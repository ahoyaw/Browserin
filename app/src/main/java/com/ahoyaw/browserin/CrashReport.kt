package com.ahoyaw.browserin

import android.app.ActivityManager
import android.app.ActivityManager.RunningAppProcessInfo
import android.app.ApplicationExitInfo
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Menyimpan laporan crash sebagai file di Download/Browserin. */
object CrashReport {
    // Menyamarkan URL di laporan.
    private val urlPattern = Regex("""\b(?:https?|wss?|file|content)://\S+""", RegexOption.IGNORE_CASE)

    fun pending(ctx: Context) = File(ctx.filesDir, "crash.txt")

    private fun marker(ctx: Context) = File(ctx.filesDir, "crash.saved")

    fun savedName(ctx: Context): String? = try {
        marker(ctx).takeIf { it.exists() }?.readText()?.ifBlank { null }
    } catch (e: Exception) {
        null
    }

    fun clear(ctx: Context) {
        pending(ctx).delete()
        marker(ctx).delete()
    }

    fun save(ctx: Context, thread: Thread, error: Throwable) {
        write(ctx, "Thread: ${thread.name}\n\n" + error.stackTraceToString())
    }

    /** Catat crash native, ANR, dan penutupan oleh sistem pada Android 11 ke atas. */
    fun checkExit(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val prefs = ctx.getSharedPreferences("crash", Context.MODE_PRIVATE)
        val seen = prefs.getLong("seen", 0L)
        val manager = ctx.getSystemService(ActivityManager::class.java)
        val exits = manager.getHistoricalProcessExitReasons(ctx.packageName, 0, 10)
        val newest = exits.firstOrNull() ?: return
        prefs.edit().putLong("seen", newest.timestamp).apply()
        val exit = exits.firstOrNull { it.timestamp > seen && isFailure(it) } ?: return
        val trace = if (exit.reason == ApplicationExitInfo.REASON_ANR) {
            exit.traceInputStream?.bufferedReader()?.use { it.readText() } ?: ""
        } else ""
        write(
            ctx,
            "Penutupan paksa oleh sistem\n" +
                "Kejadian: ${Date(exit.timestamp)}\n" +
                "Alasan: ${reasonName(exit.reason)}\n" +
                "Status: ${exit.status}\n" +
                "Keterangan: ${exit.description}\n\n" + trace
        )
    }

    private fun isFailure(e: ApplicationExitInfo): Boolean = when (e.reason) {
        ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_ANR -> true
        ApplicationExitInfo.REASON_LOW_MEMORY, ApplicationExitInfo.REASON_SIGNALED ->
            e.importance <= RunningAppProcessInfo.IMPORTANCE_VISIBLE
        else -> false
    }

    private fun reasonName(reason: Int) = when (reason) {
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "crash native"
        ApplicationExitInfo.REASON_ANR -> "ANR"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "memori habis"
        else -> "dimatikan sinyal"
    }

    private fun write(ctx: Context, body: String) {
        val version = try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        } catch (e: Exception) {
            "?"
        }
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
        val text = "Waktu: $time\n" +
            "Versi: $version\n" +
            "Android: ${Build.VERSION.RELEASE} SDK ${Build.VERSION.SDK_INT}\n" +
            "Perangkat: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            urlPattern.replace(body, "[url]")
        marker(ctx).delete()
        pending(ctx).writeText(text)
        export(ctx, text)
    }

    /** Mengembalikan nama file jika berhasil, atau null jika gagal. */
    fun export(ctx: Context, text: String): String? {
        return try {
            val name = "crash_" + SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date()) + ".txt"
            val resolver = ctx.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Browserin")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            try {
                val out = resolver.openOutputStream(uri) ?: throw IOException("Gagal membuka file")
                out.use { it.write(text.toByteArray()) }
                val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(uri, ready, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                return null
            }
            marker(ctx).writeText(name)
            name
        } catch (e: Exception) {
            null
        }
    }
}
