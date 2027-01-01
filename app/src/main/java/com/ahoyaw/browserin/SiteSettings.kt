package com.ahoyaw.browserin

import org.json.JSONObject

/**
 * Pengaturan per situs. Nilai kosong berarti mengikuti pengaturan umum.
 * cam, mic, geo: ask, allow, block.
 * autoplay: allow, block.  desktop: on, off.  js: on, off.  popup: allow, block.
 */
object SiteSettings {
    private const val KEY = "site_settings"

    private fun load(): JSONObject = try {
        JSONObject(Prefs.sp.getString(KEY, "{}") ?: "{}")
    } catch (e: Exception) {
        JSONObject()
    }

    fun default(name: String): String = when (name) {
        "cam" -> if (Prefs.hwCam) "ask" else "block"
        "mic" -> if (Prefs.hwMic) "ask" else "block"
        "geo" -> if (Prefs.hwGeo) "ask" else "block"
        "autoplay" -> if (Prefs.autoplay) "allow" else "block"
        "desktop" -> if (Prefs.desktopMode) "on" else "off"
        "js" -> if (Prefs.js) "on" else "off"
        "popup" -> if (Prefs.blockPopups) "block" else "allow"
        else -> ""
    }

    @Synchronized
    fun overrideOf(host: String, name: String): String? {
        val v = load().optJSONObject(SiteRules.site(host))?.optString(name, "") ?: ""
        return v.ifEmpty { null }
    }

    fun get(host: String, name: String): String = overrideOf(host, name) ?: default(name)

    @Synchronized
    fun set(host: String, name: String, value: String?) {
        val key = SiteRules.site(host)
        if (key.isEmpty()) return
        val o = load()
        val site = o.optJSONObject(key) ?: JSONObject()
        if (value == null) site.remove(name) else site.put(name, value)
        if (site.length() == 0) o.remove(key) else o.put(key, site)
        Prefs.sp.edit().putString(KEY, o.toString()).apply()
    }

    @Synchronized
    fun sites(): List<String> {
        val out = ArrayList<String>()
        val it = load().keys()
        while (it.hasNext()) out.add(it.next())
        return out.sorted()
    }

    @Synchronized
    fun reset(siteKey: String) {
        val o = load()
        o.remove(siteKey)
        Prefs.sp.edit().putString(KEY, o.toString()).apply()
    }

    @Synchronized
    fun autoplayOverridesJson(): String {
        val o = load()
        val out = JSONObject()
        val it = o.keys()
        while (it.hasNext()) {
            val k = it.next()
            val v = o.optJSONObject(k)?.optString("autoplay", "") ?: ""
            if (v == "allow") out.put(k, true)
            else if (v == "block") out.put(k, false)
        }
        return out.toString()
    }
}
