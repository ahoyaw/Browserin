package com.ahoyaw.browserin

import android.webkit.CookieManager
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import okhttp3.CookieJar
import java.util.concurrent.ConcurrentHashMap

/** Pengelola profil WebView terpisah untuk mode samaran. */
object Incognito {
    private const val PREFIX = "samaran-"
    private val managers = ConcurrentHashMap<String, CookieManager>()

    var profile: String? = null
        private set

    val supported: Boolean get() = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    /** Pasang profil samaran ke WebView. */
    fun attach(w: WebView): String {
        val name = profile ?: (PREFIX + System.currentTimeMillis()).also { profile = it }
        WebViewCompat.setProfile(w, name)
        managers[name] = ProfileStore.getInstance().getOrCreateProfile(name).cookieManager
        return name
    }

    fun cookies(name: String): CookieManager? = managers[name]

    fun jar(name: String?): CookieJar =
        if (name == null) WebCookieJar else ManagerCookieJar { managers[name] }

    fun wipe() {
        val name = profile ?: return
        profile = null
        managers.remove(name)
        val p = ProfileStore.getInstance().getProfile(name) ?: return
        p.cookieManager.removeAllCookies(null)
        p.webStorage.deleteAllData()
        p.geolocationPermissions.clearAll()
    }

    /** Hapus sisa profil samaran dari sesi sebelumnya. */
    fun purge() {
        if (!supported) return
        try {
            val store = ProfileStore.getInstance()
            for (n in store.allProfileNames) {
                if (!n.startsWith(PREFIX) || n == profile) continue
                try {
                    store.deleteProfile(n)
                } catch (e: IllegalStateException) {
                }
            }
        } catch (e: Exception) {
        }
    }
}
