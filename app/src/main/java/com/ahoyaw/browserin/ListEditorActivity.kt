package com.ahoyaw.browserin

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.view.Menu
import android.view.MenuItem
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.DateFormat
import java.util.Date

/** Editor daftar filter (mode "filters"), aturan pengguna (mode "rules"), dan daftar putih (mode "white"). */
class ListEditorActivity : AppCompatActivity() {
    private class Row(val title: String, val sub: String, val key: String, val value: String)

    private class VH(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.edTitle)
        val sub: TextView = v.findViewById(R.id.edSub)
        val del: ImageButton = v.findViewById(R.id.edDelete)
        val edit: ImageButton = v.findViewById(R.id.edEdit)
        val stateBox: View = v.findViewById(R.id.edStateBox)
        val spin: View = v.findViewById(R.id.edSpin)
        val state: ImageView = v.findViewById(R.id.edState)
        val status: TextView = v.findViewById(R.id.edStatus)
    }

    private val rows = ArrayList<Row>()
    private lateinit var adapter: RecyclerView.Adapter<VH>
    private lateinit var empty: TextView
    private var filters = true
    private var white = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Prefs.blockScreenshots) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val mode = intent.getStringExtra("mode")
        white = mode == "white"
        filters = mode != "rules" && !white
        setContentView(R.layout.activity_list_editor)
        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = if (white) "Daftar putih" else if (filters) "Daftar filter" else "Aturan saya"

        empty = findViewById(R.id.tvEditorEmpty)
        empty.text = if (white) "Belum ada situs" else if (filters) "Belum ada daftar filter" else "Belum ada aturan"
        if (white) findViewById<View>(R.id.addBar).visibility = View.GONE
        val et = findViewById<EditText>(R.id.etAdd)
        et.hint = if (filters) "Tambah URL daftar filter (https)" else "situs##selektor, selektor, atau ||domain^"
        if (!filters) et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

        adapter = object : RecyclerView.Adapter<VH>() {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                VH(LayoutInflater.from(p.context).inflate(R.layout.item_editor, p, false))

            override fun getItemCount() = rows.size

            override fun onBindViewHolder(h: VH, i: Int) {
                val r = rows[i]
                h.title.text = r.title
                h.sub.text = r.sub
                bindState(h, r.value)
                h.del.setOnClickListener { confirmDelete(r) }
                h.edit.setOnClickListener { askEdit(r) }
            }
        }
        val rv = findViewById<RecyclerView>(R.id.rvEditor)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        val doAdd = {
            val t = et.text.toString().trim()
            if (t.isNotEmpty() && add(t)) et.setText("")
        }
        findViewById<View>(R.id.btnAdd).setOnClickListener { doAdd() }
        et.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_DONE) {
                doAdd()
                true
            } else false
        }
        if (filters) AdBlocker.onStatus = {
            reload()
            invalidateOptionsMenu()
        }
        reload()
    }

    override fun onDestroy() {
        if (filters) AdBlocker.onStatus = null
        super.onDestroy()
    }

    private fun bindState(h: VH, url: String) {
        h.stateBox.visibility = if (filters) View.VISIBLE else View.GONE
        h.status.visibility = h.stateBox.visibility
        if (!filters) return
        val busy = AdBlocker.isLoading(url)
        val err = AdBlocker.errorOf(url)
        val time = AdBlocker.fileTime(this, url)
        h.spin.visibility = if (busy) View.VISIBLE else View.GONE
        h.state.visibility = if (busy) View.GONE else View.VISIBLE
        val date = if (time > 0) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(time)) else ""
        val (icon, color, text) = when {
            busy -> Triple(0, 0, "Mengunduh...")
            err != null -> Triple(
                R.drawable.ic_close, 0xFFE5484D.toInt(),
                "Gagal: $err" + if (time > 0) ". Memakai data $date." else ""
            )
            time > 0 -> Triple(R.drawable.ic_check, 0xFF2E9E5B.toInt(), "Diperbarui $date")
            else -> Triple(R.drawable.ic_download, 0xFF8A8F99.toInt(), "Belum diunduh")
        }
        if (icon != 0) {
            h.state.setImageResource(icon)
            h.state.setColorFilter(color)
            h.state.contentDescription = text
        }
        h.status.text = text
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        if (white) {
            menu.add(0, 3, 0, "Tambah domain")
            return true
        }
        if (!filters) return false
        menu.add(0, 1, 0, "Hapus data filter").setIcon(R.drawable.ic_trash)
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        menu.add(0, 2, 1, "Perbarui sekarang").setIcon(R.drawable.ic_refresh)
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        if (filters) {
            menu.findItem(2)?.let { item ->
                val updating = AdBlocker.isUpdating()
                item.setIcon(if (updating) R.drawable.ic_close else R.drawable.ic_refresh)
                item.title = if (updating) "Batalkan pembaruan" else "Perbarui sekarang"
            }
        }
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val app = applicationContext
        when (item.itemId) {
            1 -> MaterialAlertDialogBuilder(this).setTitle("Hapus semua data filter?")
                .setMessage("URL tetap tersimpan. Data diunduh lagi saat diperbarui atau aplikasi dibuka ulang.")
                .setPositiveButton("Hapus") { _, _ ->
                    if (!AdBlocker.clearData(app)) toast("Tunggu pembaruan selesai")
                }
                .setNegativeButton("Batal", null).show()
            2 -> {
                if (AdBlocker.isUpdating()) {
                    AdBlocker.cancelUpdate()
                    toast("Pembaruan dibatalkan")
                } else {
                    Net.io.execute { AdBlocker.update(app) }
                }
            }
            3 -> askWhite(null)
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun reload() {
        rows.clear()
        if (white) {
            for (e in Whitelist.list()) {
                rows.add(Row(e, if (e.startsWith("*.")) "Domain dan semua subdomain" else "Domain ini saja", "", e))
            }
        } else if (filters) {
            for (u in Prefs.filterUrls) {
                val name = AdBlocker.listTitle(this, u) ?: fallbackName(u)
                rows.add(Row(name, u, u, u))
            }
            rows.sortWith(compareBy<Row> { it.title.lowercase() }.thenBy { it.value })
        } else {
            for (r in SiteRules.list()) rows.add(Row(r, SiteRules.scope(r), "", r))
        }
        adapter.notifyDataSetChanged()
        empty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun fallbackName(u: String): String {
        val host = u.removePrefix("https://").substringBefore('/')
        val file = u.substringAfterLast('/').substringBefore('?')
        return if (file.isNotBlank() && file != host) "$host / $file" else host
    }

    // ------------------------------------------------------------ tambah

    private fun normUrl(raw: String): String? {
        var u = Privacy.https(raw.trim())
        if (!u.startsWith("https://")) u = "https://$u"
        return if (u.length > 12 && !u.contains(' ') && u.contains('.')) u else null
    }

    private fun add(text: String): Boolean {
        if (filters) {
            val u = normUrl(text)
            if (u == null) {
                toast("URL tidak valid")
                return false
            }
            val cur = Prefs.filterUrls
            if (u in cur) {
                toast("Daftar sudah ada")
                return false
            }
            saveFilters(cur + u)
            refreshLists()
        } else {
            val rule = SiteRules.normalize(text)
            if (rule == null) {
                toast("Aturan kosong")
                return false
            }
            if (!SiteRules.add(rule)) {
                toast("Aturan sudah ada")
                return false
            }
            if (SiteRules.isNetworkRule(rule)) AdBlocker.reload(this)
            reload()
        }
        return true
    }

    // ------------------------------------------------------------ ubah dan hapus

    private fun askWhite(old: String?) {
        val et = EditText(this)
        et.hint = "google.com"
        et.setText(old?.removePrefix("*."))
        et.setSingleLine()
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        val group = RadioGroup(this)
        val (all, one) = listOf("Domain dan semua subdomain", "Domain ini saja").map { label ->
            RadioButton(this).also {
                it.id = View.generateViewId()
                it.text = label
                group.addView(it)
            }
        }
        group.check(if (old == null || old.startsWith("*.")) all.id else one.id)
        val box = Ui.fields(this, null, et)
        box.addView(group)
        MaterialAlertDialogBuilder(this)
            .setTitle(if (old == null) "Tambah domain" else "Ubah domain")
            .setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                val d = Whitelist.normalize(et.text.toString())
                if (d == null) toast("Domain tidak valid")
                else {
                    val rest = Whitelist.list().filter { it != old && it.removePrefix("*.") != d }
                    Whitelist.save(rest + if (group.checkedRadioButtonId == all.id) "*.$d" else d)
                    reload()
                }
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun askEdit(r: Row) {
        if (white) return askWhite(r.value)
        val et = EditText(this)
        et.setText(r.value)
        et.setSingleLine(false)
        et.maxLines = 4
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        MaterialAlertDialogBuilder(this)
            .setTitle(if (filters) "Ubah URL" else "Ubah aturan")
            .setView(Ui.fields(this, if (filters) r.title else r.sub, et))
            .setPositiveButton("Simpan") { _, _ ->
                val t = et.text.toString().trim()
                if (t == r.value) return@setPositiveButton
                if (filters) {
                    val u = normUrl(t)
                    val cur = Prefs.filterUrls
                    if (u == null) toast("URL tidak valid")
                    else if (u in cur) toast("Daftar sudah ada")
                    else {
                        saveFilters(cur.map { if (it == r.value) u else it })
                        AdBlocker.forget(this, r.value)
                        refreshLists()
                    }
                } else {
                    val rule = SiteRules.normalize(t)
                    if (rule == null) {
                        toast("Aturan kosong")
                    } else {
                        SiteRules.replace(r.value, rule)
                        if (SiteRules.isNetworkRule(r.value) || SiteRules.isNetworkRule(rule)) {
                            AdBlocker.reload(this)
                        }
                        reload()
                    }
                }
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun confirmDelete(r: Row) {
        MaterialAlertDialogBuilder(this)
            .setTitle(if (white) "Hapus dari daftar putih?" else if (filters) "Hapus daftar ini?" else "Hapus aturan ini?")
            .setMessage(r.title + "\n" + r.sub)
            .setPositiveButton("Hapus") { _, _ ->
                if (white) {
                    Whitelist.save(Whitelist.list() - r.value)
                    reload()
                } else if (filters) {
                    saveFilters(Prefs.filterUrls.filter { it != r.value })
                    AdBlocker.forget(this, r.value)
                    AdBlocker.reload(this)
                    reload()
                } else {
                    SiteRules.remove(r.value)
                    if (SiteRules.isNetworkRule(r.value)) AdBlocker.reload(this)
                    reload()
                }
            }
            .setNegativeButton("Batal", null).show()
    }

    // ------------------------------------------------------------ daftar filter

    private fun saveFilters(list: List<String>) {
        Prefs.sp.edit().putString("filter_urls", list.joinToString("\n")).apply()
    }

    /** Unduh daftar yang belum ada, bangun ulang filter, lalu segarkan nama. */
    private fun refreshLists() {
        reload()
        val app = applicationContext
        Net.io.execute { AdBlocker.update(app, true) }
    }
}
