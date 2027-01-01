package com.ahoyaw.browserin

import android.net.Uri

object Search {
    class Engine(val key: String, val name: String, val url: String, val suggest: String)

    val engines = listOf(
        Engine(
            "google", "Google",
            "https://www.google.com/search?q=%s&safe=off",
            "https://www.google.com/complete/search?client=chrome&q=%s"
        ),
        Engine(
            "bing", "Bing",
            "https://www.bing.com/search?q=%s&adlt=off",
            "https://www.bing.com/osjson.aspx?query=%s"
        ),
        Engine(
            "duckduckgo", "DuckDuckGo",
            "https://duckduckgo.com/?q=%s&kp=-2",
            "https://duckduckgo.com/ac/?q=%s&type=list"
        ),
        Engine(
            "brave", "Brave Search",
            "https://search.brave.com/search?q=%s&safesearch=off",
            "https://search.brave.com/api/suggest?q=%s"
        )
    )

    fun current(priv: Boolean = false): Engine {
        val own = Prefs.searchEnginePrivate
        val key = if (priv && own != "same") own else Prefs.searchEngine
        return engines.firstOrNull { it.key == key } ?: engines[0]
    }

    fun searchUrl(q: String, priv: Boolean = false): String = Privacy.https(current(priv).url.replace("%s", Uri.encode(q)))

    fun suggestUrl(q: String): String = Privacy.https(current().suggest.replace("%s", Uri.encode(q)))

    private val redirectors = setOf("/url", "/aclk", "/ck/a", "/l/")

    private fun bare(host: String?) = host.orEmpty().lowercase().removePrefix("www.")

    /** Cek apakah dest adalah situs yang dibuka dari halaman hasil pencarian page. */
    fun isResult(page: String?, dest: Uri): Boolean {
        if (page?.startsWith("https://") != true) return false
        val p = Uri.parse(page)
        if (p.getQueryParameter("q") == null) return false
        val home = bare(p.host)
        if (!home.startsWith("google.") && engines.none { bare(Uri.parse(it.url).host) == home }) return false
        return SiteRules.site(dest.host.orEmpty()) != SiteRules.site(home) || dest.path in redirectors
    }
}
