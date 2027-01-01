package com.ahoyaw.browserin

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.webkit.WebStorageCompat
import androidx.webkit.WebViewFeature
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File

/** Pengelolaan data situs (cookie dan penyimpanan web) per domain. */
object SiteData {
    class CookieKey(val hostKey: String, val name: String, val path: String, val secure: Boolean)

    class Entry(
        val host: String,
        val origins: MutableList<String> = ArrayList(),
        var bytes: Long = 0L,
        var hasCookies: Boolean = false,
        val cookieKeys: MutableList<CookieKey> = ArrayList()
    )

    private class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.urlIcon)
        val title: TextView = v.findViewById(R.id.urlTitle)
        val sub: TextView = v.findViewById(R.id.urlSub)
        val more: ImageButton = v.findViewById(R.id.urlMore)
        val check: CheckBox = v.findViewById(R.id.urlCheck)
    }

    private fun hostOf(urlOrOrigin: String): String = try {
        Uri.parse(urlOrOrigin).host?.lowercase() ?: ""
    } catch (_: Exception) {
        ""
    }

    private fun cookieDb(ctx: Context): File? {
        val d = ctx.dataDir
        return listOf(File(d, "app_webview/Default/Cookies"), File(d, "app_webview/Cookies"))
            .firstOrNull { it.exists() && it.canRead() }
    }

    private fun readCookieKeys(ctx: Context): List<CookieKey> {
        val f = cookieDb(ctx) ?: return emptyList()
        val out = ArrayList<CookieKey>()
        try {
            SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery("SELECT DISTINCT host_key, name, path, is_secure FROM cookies", null).use { c ->
                    while (c.moveToNext()) {
                        out.add(CookieKey(c.getString(0) ?: "", c.getString(1) ?: "", c.getString(2) ?: "/", c.getInt(3) != 0))
                    }
                }
            }
        } catch (_: Exception) {
        }
        return out
    }

    private fun hasLiveCookie(cm: CookieManager, url: String, name: String): Boolean {
        val raw = cm.getCookie(url) ?: return false
        return raw.split(';').any { it.substringBefore('=').trim() == name }
    }

    /** Muat daftar data situs yang tersimpan saat ini. */
    fun load(ctx: Context, onReady: (List<Entry>) -> Unit) {
        val app = ctx.applicationContext
        val main = Handler(Looper.getMainLooper())
        WebStorage.getInstance().getOrigins { originsMap ->
            Net.io.execute {
                val map = LinkedHashMap<String, Entry>()
                fun entry(host: String): Entry = SiteRules.site(host).let { map.getOrPut(it) { Entry(it) } }

                originsMap?.forEach { (originKey, obj) ->
                    val origin = originKey?.toString() ?: return@forEach
                    val h = hostOf(origin).ifEmpty { origin.lowercase() }
                    val o = obj as? WebStorage.Origin
                    val e = entry(h)
                    e.origins.add(origin)
                    e.bytes += (o?.usage ?: 0L)
                }

                val cm = CookieManager.getInstance()
                val keys = readCookieKeys(app)
                for (k in keys) {
                    val h = k.hostKey.trimStart('.').lowercase()
                    if (h.isEmpty()) continue
                    val path = k.path.ifEmpty { "/" }
                    val alive = hasLiveCookie(cm, "https://$h$path", k.name) ||
                        (!k.secure && hasLiveCookie(cm, "http://$h$path", k.name))
                    if (alive) {
                        val e = entry(h)
                        e.cookieKeys.add(k)
                        e.hasCookies = true
                    }
                }

                val candidates = HashSet<String>(map.keys)
                for (u in Store.bookmarks.all()) hostOf(u.url).takeIf { it.isNotEmpty() }?.let { candidates.add(it) }
                for (u in Store.history.all()) hostOf(u.url).takeIf { it.isNotEmpty() }?.let { candidates.add(it) }
                for (s in SiteSettings.sites()) if (s.isNotEmpty()) candidates.add(s)

                for (h in candidates) {
                    if (!cm.getCookie("https://$h").isNullOrEmpty() || !cm.getCookie("http://$h").isNullOrEmpty()) {
                        entry(h).hasCookies = true
                    }
                }

                val list = map.values.filter { it.bytes > 0 || it.hasCookies }
                    .sortedWith(compareByDescending<Entry> { it.bytes }.thenBy { it.host })
                main.post { onReady(list) }
            }
        }
    }

    private fun expireCookie(cm: CookieManager, url: String, name: String, path: String, domain: String?) {
        val dom = if (domain != null) "; Domain=$domain" else ""
        val base = "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=$path$dom"
        cm.setCookie(url, base)
        cm.setCookie(url, "$base; Secure")
        cm.setCookie(url, "$base; Secure; SameSite=None; Partitioned")
    }

    private fun expireHostCookies(
        cm: CookieManager, host: String, keys: List<CookieKey>, kept: (String) -> Boolean = { false }
    ) {
        for (k in keys) {
            val cleanHost = k.hostKey.trimStart('.')
            val path = k.path.ifEmpty { "/" }
            val dom = if (k.hostKey.startsWith(".")) k.hostKey else null
            expireCookie(cm, "https://$cleanHost$path", k.name, path, dom)
            if (!k.secure) expireCookie(cm, "http://$cleanHost$path", k.name, path, dom)
        }
        val parent = SiteRules.site(host).takeIf { it.isNotEmpty() && it != host && !kept(it) }
        for (base in listOf(host, "www.$host")) {
            for (scheme in listOf("https", "http")) {
                val raw = cm.getCookie("$scheme://$base") ?: continue
                for (part in raw.split(';')) {
                    val name = part.substringBefore('=').trim()
                    if (name.isEmpty()) continue
                    expireCookie(cm, "$scheme://$base/", name, "/", null)
                    expireCookie(cm, "$scheme://$base/", name, "/", ".$host")
                    expireCookie(cm, "$scheme://$base/", name, "/", host)
                    if (parent != null) {
                        expireCookie(cm, "$scheme://$base/", name, "/", ".$parent")
                        expireCookie(cm, "$scheme://$base/", name, "/", parent)
                    }
                }
            }
        }
    }

    private val fullDelete get() = WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA)

    /** Hapus cookie, cache, dan semua penyimpanan milik situs dari host. */
    private fun deleteSite(ws: WebStorage, host: String) {
        try {
            WebStorageCompat.deleteBrowsingDataForSite(ws, host) {}
        } catch (e: IllegalArgumentException) {
        }
    }

    /** Hapus data satu situs. */
    private fun delete(e: Entry) {
        val ws = WebStorage.getInstance()
        val cm = CookieManager.getInstance()
        if (fullDelete) {
            val hosts = e.origins.map { hostOf(it) } + e.cookieKeys.map { it.hostKey.trimStart('.') } + e.host
            for (h in hosts.distinct()) deleteSite(ws, h)
        } else {
            for (o in e.origins) ws.deleteOrigin(o)
            ws.deleteOrigin("https://${e.host}")
            expireHostCookies(cm, e.host, e.cookieKeys)
        }
        cm.flush()
    }

    /** Hapus cookie dan penyimpanan semua situs, kecuali situs di keepSites dan host di pengecualian hapus data. */
    fun clear(ctx: Context, keepSites: Set<String>, white: List<String>, cookies: Boolean, storage: Boolean) {
        val ws = WebStorage.getInstance()
        val cm = CookieManager.getInstance()
        val full = cookies && storage && fullDelete
        if (keepSites.isEmpty() && white.isEmpty()) {
            if (full) {
                WebStorageCompat.deleteBrowsingData(ws) {}
            } else {
                if (cookies) cm.removeAllCookies { cm.flush() }
                if (storage) ws.deleteAllData()
            }
            return
        }
        fun isProtected(host: String) =
            host.isNotEmpty() && (SiteRules.site(host) in keepSites || Whitelist.matches(host, white))
        // Situs yang memuat entri pengecualian hapus data dihapus per host.
        val partial = white.mapTo(HashSet()) { SiteRules.site(it.removePrefix("*.")) }
        cm.flush()
        val app = ctx.applicationContext
        val main = Handler(Looper.getMainLooper())
        val visited = Store.history.all().map { hostOf(it.url) } + SiteSettings.sites()
        ws.getOrigins { map ->
            val origins = map?.keys?.mapNotNull { it?.toString() }.orEmpty()
            Net.io.execute {
                val keys = if (cookies) readCookieKeys(app).groupBy { it.hostKey.trimStart('.').lowercase() } else emptyMap()
                main.post {
                    val hosts = (keys.keys + visited + origins.map { hostOf(it) })
                        .filter { it.isNotEmpty() && !isProtected(it) }.distinct()
                    val whole = if (full) hosts.filter { SiteRules.site(it) !in partial }.toSet() else emptySet()
                    for (h in whole) deleteSite(ws, h)
                    if (storage) for (o in origins) hostOf(o).let {
                        if (it !in whole && !isProtected(it)) ws.deleteOrigin(o)
                    }
                    if (cookies) for (h in hosts) if (h !in whole) expireHostCookies(cm, h, keys[h].orEmpty(), ::isProtected)
                    cm.flush()
                }
            }
        }
    }

    /** Tampilkan dialog kumpulan data situs untuk dipilih dan dihapus. */
    fun showDialog(ctx: Context) {
        val view = LayoutInflater.from(ctx).inflate(R.layout.dialog_list, null)
        val d = MaterialAlertDialogBuilder(ctx).setView(view).create()
        view.findViewById<TextView>(R.id.tvListTitle).text = "Data situs"
        val sub = view.findViewById<TextView>(R.id.tvListSub)
        val empty = view.findViewById<View>(R.id.tvListEmpty)
        val clearBtn = view.findViewById<MaterialButton>(R.id.btnListClear)
        val rv = view.findViewById<RecyclerView>(R.id.rvList)
        rv.layoutManager = LinearLayoutManager(ctx)

        val entries = ArrayList<Entry>()
        val selected = HashSet<String>()
        lateinit var ad: RecyclerView.Adapter<VH>

        fun refreshUi() {
            empty.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
            clearBtn.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
            clearBtn.text = if (selected.isEmpty()) "Hapus terpilih" else "Hapus terpilih (${selected.size})"
            val total = entries.sumOf { it.bytes }
            sub.text = if (total > 0) "${entries.size} situs (${Fmt.size(total)})" else "${entries.size} situs"
        }

        ad = object : RecyclerView.Adapter<VH>() {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                VH(LayoutInflater.from(p.context).inflate(R.layout.item_url, p, false))

            override fun getItemCount() = entries.size

            override fun onBindViewHolder(h: VH, i: Int) {
                val e = entries[i]
                h.title.text = e.host
                val parts = ArrayList<String>(2)
                if (e.hasCookies) parts.add("Cookie")
                if (e.bytes > 0) parts.add("Penyimpanan (${Fmt.size(e.bytes)})")
                h.sub.text = parts.joinToString(", ")
                Favicons.bind(ctx, e.host, h.icon)
                h.more.visibility = View.GONE
                h.check.visibility = View.VISIBLE
                h.check.isChecked = e.host in selected
                h.itemView.setOnClickListener {
                    if (!selected.add(e.host)) selected.remove(e.host)
                    h.check.isChecked = e.host in selected
                    refreshUi()
                }
            }
        }
        rv.adapter = ad
        sub.text = "Memuat..."
        view.findViewById<View>(R.id.btnListClose).setOnClickListener { d.dismiss() }
        clearBtn.setOnClickListener {
            if (selected.isEmpty()) {
                Toast.makeText(ctx, "Tidak ada situs yang dipilih", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            entries.filter { it.host in selected }.forEach { delete(it) }
            entries.removeAll { it.host in selected }
            selected.clear()
            ad.notifyDataSetChanged()
            refreshUi()
        }

        load(ctx) { list ->
            entries.clear()
            entries.addAll(list)
            ad.notifyDataSetChanged()
            refreshUi()
        }

        d.show()
        d.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (ctx.resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }
}
