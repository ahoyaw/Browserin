package com.ahoyaw.browserin

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager

/** Akses terpusat ke preferensi aplikasi. */
object Prefs {
    const val DEFAULT_LISTS =
        "https://easylist.to/easylist/easylist.txt\n" +
            "https://easylist.to/easylist/easyprivacy.txt\n" +
            "https://easylist-downloads.adblockplus.org/abp-filters-anti-cv.txt\n" +
            "https://secure.fanboy.co.nz/fanboy-cookiemonster.txt\n" +
            "https://filters.adtidy.org/extension/ublock/filters/2.txt\n" +
            "https://ublockorigin.pages.dev/filters/filters.min.txt\n" +
            "https://raw.githubusercontent.com/ABPindo/indonesianadblockrules/master/subscriptions/abpindo.txt"

    lateinit var sp: SharedPreferences
        private set

    fun init(c: Context) {
        PreferenceManager.setDefaultValues(c, R.xml.prefs, false)
        sp = PreferenceManager.getDefaultSharedPreferences(c)
    }

    private fun b(k: String, d: Boolean) = sp.getBoolean(k, d)
    private fun s(k: String, d: String) = sp.getString(k, d) ?: d

    val js: Boolean get() = b("js_enabled", true)
    val startHome: Boolean get() = b("start_home", true)
    val confirmDownload: Boolean get() = b("confirm_download", true)
    val hwCam: Boolean get() = b("hw_cam", false)
    val hwMic: Boolean get() = b("hw_mic", false)
    val hwGeo: Boolean get() = b("hw_geo", false)
    val hwMotion: Boolean get() = b("hw_motion", false)
    val hwLight: Boolean get() = b("hw_light", false)
    val hwUsb: Boolean get() = b("hw_usb", false)
    val hwSerial: Boolean get() = b("hw_serial", false)
    val hwHid: Boolean get() = b("hw_hid", false)
    val hwNfc: Boolean get() = b("hw_nfc", false)
    val openExternalIncognito: Boolean get() = b("open_external_incognito", false)
    val swipeTabs: Boolean get() = b("swipe_tabs", true)
    val hideToolbarScroll: Boolean get() = b("hide_toolbar_scroll", false)
    val allowIncognitoScreenshots: Boolean get() = b("allow_incognito_screenshots", false)
    val searchEnginePrivate: String get() = s("search_engine_private", "same")
    val searchNewTab: Boolean get() = b("search_new_tab", true)
    val searchSuggestions: Boolean get() = b("search_suggestions", true)
    val waitFilters: Boolean get() = b("wait_filters", true)
    val searchEngine: String get() = s("search_engine", "google")

    val adLevel: Int get() = if (s("adblock_level", "2") == "0") 0 else 2
    val blockPopups: Boolean get() = b("block_popups", true)
    val autoUpdate: Boolean get() = b("auto_update_lists", true)
    val filterUrls: List<String>
        get() = s("filter_urls", DEFAULT_LISTS).lines().map { it.trim() }
            .filter { it.startsWith("https://") }.distinct()

    val extDownload: Boolean get() = b("ext_download", false)
    val extDownloadApp: String get() = s("ext_download_app", "")
    val cpuCores: Int get() = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    val defaultDlSlots: Int get() = (cpuCores / 2).coerceAtLeast(1)
    val dlParts: Int get() = sp.getInt("dl_parts", defaultDlSlots).coerceIn(1, maxOf(2, cpuCores))
    val dlMax: Int get() = sp.getInt("dl_max", defaultDlSlots).coerceIn(1, maxOf(2, cpuCores))

    val openInApp: String get() = s("open_in_app", "ask")
    val bgMedia: Boolean get() = b("bg_media", true)

    val autoplay: Boolean get() = b("autoplay_allowed", true)
    val desktopMode: Boolean get() = b("desktop_mode", false)

    val dnt: Boolean get() = b("do_not_track", true)
    val spoofUa: Boolean get() = b("spoof_ua", true)
    val spoofFp: Boolean get() = b("spoof_fp", true)
    val blockWebgl: Boolean get() = b("block_webgl", true)
    val stripHeaders: Boolean get() = b("strip_headers", true)
    val referrer: String get() = s("referrer_policy", "strict-origin")
    val block3pCookies: Boolean get() = b("block_3p_cookies", true)
    val stripParams: Boolean get() = b("strip_params", true)
    val hideIp: Boolean get() = b("hide_ip", true)
    val blockWebrtc: Boolean get() = b("block_webrtc", true)
    val spoofTz: Boolean get() = b("spoof_tz", false)
    val blockScreenshots: Boolean get() = b("block_screenshots", false)

    val clearItems: Set<String>
        get() = sp.getStringSet("clear_items", Cleaner.defaultExit) ?: emptySet()
    val clearOnExit: Boolean get() = (clearItems - "bookmarked").isNotEmpty()

    val dnsEnabled: Boolean get() = dnsPreset != "off"
    val dnsPreset: String get() = s("dns_preset", "adguard")
    val dnsCustom: String get() = s("dns_custom", "")
}
