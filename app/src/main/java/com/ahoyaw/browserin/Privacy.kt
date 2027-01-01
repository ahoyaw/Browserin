package com.ahoyaw.browserin

import android.content.Context
import android.net.Uri
import android.webkit.WebSettings

object Privacy {
    private val tracking = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "yclid", "twclid",
        "mc_eid", "mc_cid", "igshid", "_hsenc", "_hsmi", "vero_id", "ref_src"
    )

    fun cleanUrl(url: String): String {
        if (!Prefs.stripParams) return url
        val u = Uri.parse(url)
        val q = u.encodedQuery ?: return url
        val parts = q.split('&')
        val kept = parts.filter { p ->
            val k = Uri.decode(p.substringBefore('=')).lowercase()
            !(k.startsWith("utm_") || k in tracking)
        }
        if (kept.size == parts.size) return url
        return u.buildUpon()
            .encodedQuery(if (kept.isEmpty()) null else kept.joinToString("&"))
            .build().toString()
    }

    fun https(url: String) = if (url.startsWith("http://")) "https://" + url.substring(7) else url

    fun headers(): Map<String, String> =
        if (Prefs.dnt) mapOf("DNT" to "1", "Sec-GPC" to "1") else emptyMap()

    /** Referer yang dikirim saat mengunduh. */
    fun referer(page: String?): String? {
        if (page.isNullOrBlank() || !page.startsWith("https://")) return null
        if (!Prefs.stripHeaders) return page
        if (Prefs.referrer == "no-referrer") return null
        return "https://" + Uri.parse(page).authority + "/"
    }

    fun userAgent(ctx: Context): String {
        val d = WebSettings.getDefaultUserAgent(ctx)
        if (!Prefs.spoofUa) return d
        return d.replace(Regex("""\(Linux; Android [^)]*\)"""), "(Linux; Android 10; K)")
            .replace(Regex("""Version/\d+\.\d+ """), "")
            .replace(Regex("""Chrome/(\d+)\.[\d.]+"""), "Chrome/\$1.0.0.0")
    }

    fun desktopUserAgent(ctx: Context): String =
        userAgent(ctx).replace(Regex("""\(Linux; Android [^)]*\)"""), "(X11; Linux x86_64)")
            .replace(" Mobile Safari/", " Safari/")
            .replace(Regex("""\bMobile\b\s*"""), "")
            .replace(Regex("""Version/\d+\.\d+ """), "")

    /** Sisi pendek layar perangkat dalam piksel fisik. */
    private fun nativeShortSide(ctx: Context): Int {
        val m = ctx.resources.displayMetrics
        return minOf(m.widthPixels, m.heightPixels)
    }

    fun script(ctx: Context): String {
        val raw = ctx.assets.open("privacy.js").bufferedReader().use { it.readText() }
        return raw
            .replace("__FP__", Prefs.spoofFp.toString())
            .replace("__WEBGL__", (!Prefs.blockWebgl).toString())
            .replace("__HW_MOTION__", Prefs.hwMotion.toString())
            .replace("__HW_LIGHT__", Prefs.hwLight.toString())
            .replace("__HW_USB__", Prefs.hwUsb.toString())
            .replace("__HW_SERIAL__", Prefs.hwSerial.toString())
            .replace("__HW_HID__", Prefs.hwHid.toString())
            .replace("__HW_NFC__", Prefs.hwNfc.toString())
            .replace("__RTC__", (Prefs.blockWebrtc || Prefs.hideIp).toString())
            .replace("__HIDE_IP__", Prefs.hideIp.toString())
            .replace("__TZ__", Prefs.spoofTz.toString())
            .replace("__HDR__", Prefs.stripHeaders.toString())
            .replace("__DNT__", Prefs.dnt.toString())
            .replace("__BG__", Prefs.bgMedia.toString())
            .replace("__AUTOPLAY__", Prefs.autoplay.toString())
            .replace("__AP_OV__", SiteSettings.autoplayOverridesJson())
            .replace("__PX__", nativeShortSide(ctx).toString())
            .replace("__BRIDGE__", AdBlocker.bridgeName)
            .replace("__REF__", Prefs.referrer)
            .replace("__SEED__", java.util.Random().nextInt().toString())
    }
}
