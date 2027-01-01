package com.ahoyaw.browserin

import android.content.Context
import java.io.File

/** Daftar alamat tersimpan. newestLast menaruh entri baru di urutan terbawah. */
class UrlStore(private val file: File, private val max: Int, private val newestLast: Boolean = false) {
    data class Item(val title: String, val url: String, val folder: String = "")

    private val items = ArrayList<Item>()

    init {
        try {
            if (file.exists()) file.forEachLine { l ->
                val p = l.split('\t')
                if (p.size > 1 && p[0].isNotEmpty()) items.add(Item(p[0], p[1], p.getOrElse(2) { "" }))
            }
        } catch (e: Exception) {
        }
    }

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').take(120)

    @Synchronized
    fun all(): List<Item> = items.toList()

    @Synchronized
    fun has(url: String): Boolean = items.any { it.url == url }

    @Synchronized
    fun folders(): List<String> = items.map { it.folder }.filter { it.isNotEmpty() }.distinct().sorted()

    @Synchronized
    fun add(title: String, url: String) {
        items.removeAll { it.url == url }
        items.add(if (newestLast) items.size else 0, Item(clean(title), url))
        while (items.size > max) items.removeAt(if (newestLast) 0 else items.lastIndex)
        save()
    }

    @Synchronized
    fun remove(url: String) {
        items.removeAll { it.url == url }
        save()
    }

    @Synchronized
    fun update(oldUrl: String, title: String, newUrl: String, folder: String) {
        val i = items.indexOfFirst { it.url == oldUrl }
        if (i < 0) return
        val item = Item(clean(title), newUrl, clean(folder))
        items[i] = item
        items.removeAll { it !== item && it.url == newUrl }
        save()
    }

    /** Terapkan urutan baru pada entri di list, posisi entri lain tetap. */
    @Synchronized
    fun reorder(list: List<Item>) {
        val urls = list.mapTo(HashSet()) { it.url }
        val next = list.iterator()
        for (i in items.indices) if (items[i].url in urls && next.hasNext()) items[i] = next.next()
        save()
    }

    @Synchronized
    fun renameFolder(old: String, new: String) {
        for (i in items.indices) if (items[i].folder == old) items[i] = items[i].copy(folder = clean(new))
        save()
    }

    @Synchronized
    fun removeFolder(name: String) {
        items.removeAll { it.folder == name }
        save()
    }

    @Synchronized
    fun clear() {
        items.clear()
        file.delete()
    }

    private fun save() {
        try {
            file.writeText(items.joinToString("\n") { it.title + "\t" + it.url + "\t" + it.folder })
        } catch (e: Exception) {
        }
    }
}

object Store {
    lateinit var history: UrlStore
        private set
    lateinit var bookmarks: UrlStore
        private set

    fun init(c: Context) {
        history = UrlStore(File(c.filesDir, "history.tsv"), 500)
        bookmarks = UrlStore(File(c.filesDir, "bookmarks.tsv"), 1000, true)
    }
}
