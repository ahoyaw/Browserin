package com.ahoyaw.browserin

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.view.WindowManager
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsActivity : AppCompatActivity(), PreferenceFragmentCompat.OnPreferenceStartScreenCallback {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Prefs.blockScreenshots) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_settings)
        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(R.id.container, SettingsFragment()).commit()
        }
    }

    private fun openScreen(key: String) {
        val f = SettingsFragment()
        val args = Bundle()
        args.putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, key)
        f.arguments = args
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, f)
            .addToBackStack(key)
            .commit()
    }

    override fun onPreferenceStartScreen(caller: PreferenceFragmentCompat, pref: PreferenceScreen): Boolean {
        openScreen(pref.key)
        return true
    }

    override fun onSupportNavigateUp(): Boolean {
        if (!supportFragmentManager.popBackStackImmediate()) finish()
        return true
    }
}

class SettingsFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.prefs, rootKey)
        noIcons(preferenceScreen)

        findPreference<Preference>("about")?.title = requireContext().run {
            "${getString(R.string.app_name)} v${packageManager.getPackageInfo(packageName, 0).versionName} • ahoyaw"
        }

        findPreference<ListPreference>("adblock_level")?.summaryProvider =
            Preference.SummaryProvider<ListPreference> { lp ->
                AdLevels.name(lp.value?.toIntOrNull() ?: 2)
            }

        findPreference<ListPreference>("dns_preset")?.summaryProvider =
            Preference.SummaryProvider<ListPreference> { lp ->
                if (lp.value == "custom") "Kustom: " + Prefs.dnsCustom.ifBlank { "belum diisi" } else lp.entry
            }

        findPreference<Preference>("ext_download")?.setOnPreferenceChangeListener { _, v ->
            if (v == true) ExtDl.pick(requireContext()) {}
            true
        }

        findPreference<Preference>("filter_lists")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), ListEditorActivity::class.java).putExtra("mode", "filters"))
            true
        }

        findPreference<Preference>("my_rules")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), ListEditorActivity::class.java).putExtra("mode", "rules"))
            true
        }

        findPreference<Preference>("whitelist")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), ListEditorActivity::class.java).putExtra("mode", "white"))
            true
        }

        findPreference<Preference>("site_exceptions")?.setOnPreferenceClickListener {
            askReset(SiteSettings.sites(), { it }) { SiteSettings.reset(it) }
            true
        }

        findPreference<Preference>("adblock_sites")?.setOnPreferenceClickListener {
            askReset(SiteRules.levelSites().sorted(), { "$it: blokir ${AdLevels.name(SiteRules.levelOverride(it) ?: 2)}" }) {
                SiteRules.setLevel(it, -1)
            }
            true
        }

        findPreference<Preference>("site_data")?.setOnPreferenceClickListener {
            SiteData.showDialog(requireContext())
            true
        }

        findPreference<Preference>("clear_items")?.setOnPreferenceClickListener {
            Cleaner.askExit(requireContext()) {
                findPreference<Preference>("clear_items")?.summary = Cleaner.summary(Prefs.clearItems)
            }
            true
        }

        findPreference<Preference>("clear_now")?.setOnPreferenceClickListener {
            val ctx = requireContext()
            Cleaner.ask(ctx) { items ->
                Cleaner.run(ctx.applicationContext, items)
                Prefs.sp.edit().putStringSet("stat_pending_clear", items).apply()
                toast("Data dihapus")
            }
            true
        }

        findPreference<Preference>("dns_test")?.setOnPreferenceClickListener {
            toast("Menguji ${DnsGate.serverSpec()}")
            DnsGate.clearCache()
            Net.io.execute {
                val res = try {
                    "Berhasil: " + DnsGate.lookup("example.com").first().hostAddress
                } catch (e: Exception) {
                    "Gagal: " + (e.message ?: "tidak diketahui")
                }
                activity?.runOnUiThread { toast(res) }
            }
            true
        }
    }

    /** Dialog pilih situs untuk dikembalikan ke pengaturan umum. */
    private fun askReset(sites: List<String>, label: (String) -> String, reset: (String) -> Unit) {
        if (sites.isEmpty()) return toast("Belum ada pengecualian")
        val checked = BooleanArray(sites.size)
        MaterialAlertDialogBuilder(requireContext()).setTitle("Pilih untuk direset")
            .setMultiChoiceItems(sites.map(label).toTypedArray(), checked) { _, i, c -> checked[i] = c }
            .setPositiveButton("Reset") { _, _ -> sites.filterIndexed { i, _ -> checked[i] }.forEach(reset) }
            .setNegativeButton("Batal", null).show()
    }

    override fun onDisplayPreferenceDialog(preference: Preference) {
        when (preference.key) {
            "adblock_level" -> {
                val p = preference as ListPreference
                val now = if (p.value == "0") 0 else 2
                LevelDialog.show(requireContext(), "Blokir iklan", "Berlaku untuk semua situs", false, now) { v ->
                    p.value = v.toString()
                }
            }
            "dns_preset" -> showDnsDialog(preference as ListPreference)
            else -> super.onDisplayPreferenceDialog(preference)
        }
    }

    private fun showDnsDialog(p: ListPreference) {
        val ctx = requireContext()
        val vals = p.entryValues
        val now = vals.indexOfFirst { it.toString() == p.value }.coerceAtLeast(0)
        MaterialAlertDialogBuilder(ctx).setTitle("Server DNS")
            .setSingleChoiceItems(p.entries, now) { d, i ->
                d.dismiss()
                val v = vals[i].toString()
                if (v == "custom") askCustomDns(p) else p.value = v
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun askCustomDns(p: ListPreference) {
        val ctx = requireContext()
        val et = EditText(ctx)
        et.hint = "IP server DNS atau URL DoH berbasis IP"
        et.setText(Prefs.dnsCustom)
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        et.setSingleLine(true)
        MaterialAlertDialogBuilder(ctx).setTitle("Server DNS kustom")
            .setView(Ui.fields(ctx, "Contoh: 9.9.9.9 atau https://1.1.1.1/dns-query", et))
            .setPositiveButton("Simpan") { _, _ ->
                val t = et.text.toString().trim()
                if (t.isNotEmpty()) {
                    Prefs.sp.edit().putString("dns_custom", t).apply()
                    p.value = "custom"
                    p.summaryProvider = p.summaryProvider
                }
            }
            .setNegativeButton("Batal", null).show()
    }

    override fun onViewCreated(view: android.view.View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setDivider(ColorDrawable(Color.TRANSPARENT))
        setDividerHeight(0)
        if (findPreference<Preference>("about") == null) return
        // Taruh watermark di dasar layar bila daftar tidak penuh.
        listView.itemAnimator = null
        listView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            listView.findViewHolderForAdapterPosition((listView.adapter?.itemCount ?: 0) - 1)?.itemView?.let {
                it.translationY = maxOf(0, listView.height - listView.paddingBottom - it.bottom).toFloat()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        activity?.title = preferenceScreen?.title ?: "Pengaturan"
        val (net, cos) = AdBlocker.counts()
        val nf = java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID"))
        findPreference<Preference>("filter_lists")?.summary =
            "${Prefs.filterUrls.size} ditetapkan: ${nf.format(net)} filter jaringan + ${nf.format(cos)} filter kosmetik"
        findPreference<Preference>("my_rules")?.summary = "${SiteRules.list().size} aturan"
        findPreference<Preference>("clear_items")?.summary = Cleaner.summary(Prefs.clearItems)
    }

    private fun toast(s: String) {
        val c = context ?: return
        Toast.makeText(c, s, Toast.LENGTH_LONG).show()
    }

    private fun noIcons(g: PreferenceGroup) {
        for (i in 0 until g.preferenceCount) {
            val p = g.getPreference(i)
            p.isIconSpaceReserved = false
            if (p is PreferenceGroup) noIcons(p)
        }
    }
}
