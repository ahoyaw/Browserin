package com.ahoyaw.browserin

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Serahkan unduhan ke aplikasi pengunduh lain. */
object ExtDl {
    private const val TYPE = "application/octet-stream"

    /** Pasangan nama aplikasi dan komponennya. */
    fun apps(c: Context): List<Pair<String, String>> {
        val probe = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("https://example.com/berkas.bin"), TYPE)
        val pm = c.packageManager
        return pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
            .filter { it.activityInfo.exported && it.activityInfo.packageName != c.packageName }
            .map {
                it.loadLabel(pm).toString() to
                    ComponentName(it.activityInfo.packageName, it.activityInfo.name).flattenToString()
            }
    }

    /** Buka URL unduhan di aplikasi pengunduh eksternal. */
    fun open(c: Context, url: String, component: String): Boolean = try {
        c.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(Uri.parse(url), TYPE)
                .setComponent(ComponentName.unflattenFromString(component))
        )
        true
    } catch (e: Exception) {
        false
    }

    fun pick(c: Context, done: () -> Unit) {
        val apps = apps(c)
        if (apps.isEmpty()) {
            Toast.makeText(c, "Tidak ada aplikasi pengunduh", Toast.LENGTH_LONG).show()
            return
        }
        val names = (listOf("Tanya selalu") + apps.map { it.first }).toTypedArray()
        val now = apps.indexOfFirst { it.second == Prefs.extDownloadApp } + 1
        MaterialAlertDialogBuilder(c).setTitle("Unduh dengan")
            .setSingleChoiceItems(names, now) { d, i ->
                Prefs.sp.edit().putString("ext_download_app", if (i == 0) "" else apps[i - 1].second).apply()
                d.dismiss()
                done()
            }
            .show()
    }
}
