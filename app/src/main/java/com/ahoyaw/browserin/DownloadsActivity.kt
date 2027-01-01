package com.ahoyaw.browserin

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator

/** Daftar unduhan. Baris atas nama dan ukuran, baris bawah bar proses. */
class DownloadsActivity : AppCompatActivity() {
    private class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.dlName)
        val size: TextView = v.findViewById(R.id.dlSize)
        val bar: LinearProgressIndicator = v.findViewById(R.id.dlBar)
        val status: TextView = v.findViewById(R.id.dlStatus)
        val action: ImageButton = v.findViewById(R.id.dlAction)
        val remove: ImageButton = v.findViewById(R.id.dlRemove)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var shown: List<DlItem> = emptyList()
    private lateinit var adapter: RecyclerView.Adapter<VH>
    private lateinit var empty: View

    private val tick = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Prefs.blockScreenshots) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_downloads)
        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = "Unduhan"
        empty = findViewById(R.id.tvDlEmpty)

        adapter = object : RecyclerView.Adapter<VH>() {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                VH(LayoutInflater.from(p.context).inflate(R.layout.item_download, p, false))

            override fun getItemCount() = shown.size

            override fun onBindViewHolder(h: VH, i: Int) = bind(h, shown[i])
        }
        val rv = findViewById<RecyclerView>(R.id.rvDownloads)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter
        (rv.itemAnimator as? androidx.recyclerview.widget.SimpleItemAnimator)?.supportsChangeAnimations = false
    }

    private val dlListener: (DlItem, Int) -> Unit = { it, ev ->
        val s = if (ev == 0) "Unduhan dimulai" else "Unduhan selesai: ${it.name}"
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        Dl.addListener(dlListener)
        handler.post(tick)
    }

    override fun onPause() {
        Dl.removeListener(dlListener)
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, 1, 0, "Hapus riwayat").setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_NEVER)
        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        if (item.itemId == 1) {
            MaterialAlertDialogBuilder(this).setTitle("Hapus riwayat unduhan?")
                .setMessage("Hanya daftar yang dihapus. Berkas hasil unduhan tetap ada.")
                .setPositiveButton("Hapus") { _, _ ->
                    Dl.clearHistory(this)
                    refresh()
                }
                .setNegativeButton("Batal", null).show()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun refresh() {
        val list = Dl.items.sortedByDescending { it.created }
        val same = list.size == shown.size && list.indices.all { list[it] === shown[it] }
        shown = list
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        if (same) adapter.notifyItemRangeChanged(0, list.size) else adapter.notifyDataSetChanged()
    }

    private fun bind(h: VH, d: DlItem) {
        h.name.text = d.name.ifBlank { Uri.decode(d.url.substringBefore('?').substringAfterLast('/')).ifBlank { "Unduhan" } }
        h.size.text = if (d.total > 0) "${Fmt.size(d.done)} / ${Fmt.size(d.total)}" else Fmt.size(d.done)

        val st = d.state
        if (st == Dl.DONE) {
            h.bar.isIndeterminate = false
            h.bar.max = 1000
            h.bar.progress = 1000
        } else if (d.total > 0) {
            h.bar.isIndeterminate = false
            h.bar.max = 1000
            h.bar.progress = (d.done * 1000 / d.total).toInt().coerceIn(0, 1000)
        } else if (st == Dl.RUNNING) {
            if (!h.bar.isIndeterminate) {
                h.bar.visibility = View.INVISIBLE
                h.bar.isIndeterminate = true
                h.bar.visibility = View.VISIBLE
            }
        } else {
            h.bar.isIndeterminate = false
            h.bar.max = 1000
            h.bar.progress = 0
        }

        when (st) {
            Dl.PAUSED -> {
                h.status.visibility = View.VISIBLE
                h.status.text = "Dijeda"
            }
            Dl.FAILED -> {
                h.status.visibility = View.VISIBLE
                h.status.text = "Gagal: " + (d.error ?: "tidak diketahui")
            }
            else -> {
                val wait = st == Dl.RUNNING && d.waiting
                h.status.visibility = if (wait) View.VISIBLE else View.GONE
                if (wait) h.status.text = "Menunggu giliran"
            }
        }

        when (st) {
            Dl.RUNNING -> {
                h.action.visibility = View.VISIBLE
                h.action.setImageResource(R.drawable.ic_pause)
                h.action.contentDescription = "Jeda"
                h.action.setOnClickListener { Downloads.pause(this, d.id) }
            }
            Dl.PAUSED, Dl.FAILED -> {
                h.action.visibility = View.VISIBLE
                h.action.setImageResource(R.drawable.ic_play)
                h.action.contentDescription = if (st == Dl.FAILED) "Coba lagi" else "Lanjutkan"
                h.action.setOnClickListener { Downloads.resume(this, d.id) }
            }
            else -> h.action.visibility = View.GONE
        }

        if (d.url == Dl.LOCAL) h.action.visibility = View.GONE
        h.remove.setOnClickListener { askRemove(d) }
        h.itemView.setOnClickListener { if (st == Dl.DONE) open(d) }
    }

    private fun askRemove(d: DlItem) {
        if (d.state == Dl.DONE) {
            Dl.remove(this, d.id)
            refresh()
            Toast.makeText(this, "Dihapus dari riwayat. Berkas tetap ada.", Toast.LENGTH_SHORT).show()
            return
        }
        MaterialAlertDialogBuilder(this).setTitle("Batalkan unduhan?")
            .setMessage(d.name.ifBlank { "Unduhan" })
            .setPositiveButton("Batalkan") { _, _ ->
                if (d.state == Dl.RUNNING && d.url != Dl.LOCAL) Downloads.cancel(this, d.id) else Dl.remove(this, d.id)
                handler.postDelayed({ refresh() }, 300)
            }
            .setNegativeButton("Kembali", null).show()
    }

    private fun open(d: DlItem) {
        val u = d.uri ?: return
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(Uri.parse(u), d.mime ?: "*/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Tidak ada aplikasi untuk membuka berkas ini", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Berkas tidak ditemukan", Toast.LENGTH_SHORT).show()
        }
    }
}
