package com.ahoyaw.browserin

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.text.InputType
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.util.TypedValue
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.widget.ListPopupWindow
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebSettingsCompat
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.snackbar.Snackbar
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Handshake
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.text.DateFormat
import java.util.Collections
import java.util.Date
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

private class SOpt(val label: String, val name: String, val opts: List<Pair<String, String>>)

private class UrlVH(v: View) : RecyclerView.ViewHolder(v) {
    val icon: ImageView = v.findViewById(R.id.urlIcon)
    val title: TextView = v.findViewById(R.id.urlTitle)
    val sub: TextView = v.findViewById(R.id.urlSub)
    val more: ImageButton = v.findViewById(R.id.urlMore)
}

private val PAGE_SCHEMES = setOf("blob", "data", "filesystem")

private const val PLAY_JS =
    "(function(){try{if(window.__brPlaying)return!!window.__brPlaying()}catch(e){}" +
        "var m=document.querySelectorAll('video,audio');" +
        "for(var i=0;i<m.length;i++){if(!m[i].paused&&!m[i].ended&&m[i].readyState>2)return true}return false})()"

private const val ASSET_JS = """(function(){var out={},n=0,vh=innerHeight,vw=innerWidth;
var IMG=/\.(jpe?g|png|gif|webp|avif|bmp|svg|ico|heic|jfif|apng)(\?|#|$)/i,VID=/\.(mp4|webm|mkv|mov|m4v|3gp|ts|m4s|flv|avi|m3u8|m3u|mpd)(\?|#|$)/i,AUD=/\.(mp3|m4a|aac|ogg|oga|opus|wav|flac)(\?|#|$)/i;
var kindOf=function(u){return IMG.test(u)?'i':AUD.test(u)?'a':VID.test(u)?'v':'?'};
var add=function(u,k,vis){if(!u||typeof u!=='string')return;u=u.trim();if(!u)return;
if(u.indexOf('data:')===0){if(u.length>3000000)return}else if(u.indexOf('blob:')!==0){try{u=new URL(u,location.href).href}catch(e){return}if(u.indexOf('http')!==0)return}
var o=out[u];if(!o){if(++n>700)return;out[u]=[k,vis?1:0]}else{if(vis)o[1]=1;if(o[0]==='?')o[0]=k}};
var shown=function(e){try{var r=e.getBoundingClientRect();if(r.width<12||r.height<12)return false;var c=getComputedStyle(e);if(c.display==='none'||c.visibility==='hidden'||+c.opacity===0)return false;return r.bottom>0&&r.right>0&&r.top<vh&&r.left<vw}catch(x){return false}};
var best=function(ss){if(!ss)return'';var b='',bw=-1;ss.split(',').forEach(function(p){var a=p.trim().split(/\s+/);if(!a[0])return;var w=parseFloat(a[1])||1;if(/x$/.test(a[1]||''))w=w*1000;if(w>bw){bw=w;b=a[0]}});return b};
var bgOf=function(e,vis,ps){try{var s=getComputedStyle(e,ps).backgroundImage;if(s&&s!=='none'){var re=/url\((['"]?)(.*?)\1\)/g,m;while((m=re.exec(s)))add(m[2],'i',vis)}}catch(x){}};
var lazy=['data-src','data-original','data-lazy-src','data-lazy','data-url','data-hi-res-src','data-full','data-image','data-img','data-bg','data-background'];
var walk=function(root,depth){var els;try{els=root.querySelectorAll('*')}catch(x){return}var lim=Math.min(els.length,12000);
for(var i=0;i<lim;i++){var e=els[i],t=e.tagName,vis=false;
if(e.shadowRoot&&depth<4)walk(e.shadowRoot,depth+1);
if(t==='IMG'||t==='VIDEO'||t==='AUDIO'||t==='CANVAS'||t==='PICTURE'||t==='IFRAME'||t==='svg'||t==='SVG')vis=shown(e);
if(t==='IMG'){add(e.currentSrc||e.src,'i',vis);add(best(e.srcset),'i',vis);for(var j=0;j<lazy.length;j++){var v=e.getAttribute(lazy[j]);if(v&&v.indexOf(' ')<0)add(v,kindOf(v)==='?'?'i':kindOf(v),vis)}add(best(e.getAttribute('data-srcset')),'i',vis)}
else if(t==='SOURCE'){var p=e.parentNode,pt=p&&p.tagName,pv=p&&(pt==='PICTURE'||pt==='VIDEO'||pt==='AUDIO')?shown(p):false,k=pt==='VIDEO'?'v':pt==='AUDIO'?'a':'i';add(e.src,k,pv);add(best(e.srcset),'i',pv);add(best(e.getAttribute('data-srcset')),'i',pv)}
else if(t==='VIDEO'){add(e.currentSrc||e.src,'v',vis);if(e.poster)add(e.poster,'i',vis);var dv=e.getAttribute('data-src');if(dv)add(dv,'v',vis)}
else if(t==='AUDIO'){add(e.currentSrc||e.src,'a',vis)}
else if(t==='image'){add(e.getAttribute('href')||e.getAttribute('xlink:href'),'i',shown(e))}
else if(t==='IFRAME'){try{var d=e.contentDocument;if(d&&depth<4)walk(d,depth+1)}catch(x){}}
else if(t==='CANVAS'){if(vis&&e.width*e.height<4000000){try{add(e.toDataURL('image/png'),'i',true)}catch(x){}}}
else if(t==='OBJECT'||t==='EMBED'){var ou=e.data||e.src;if(ou)add(ou,kindOf(ou)==='?'?'i':kindOf(ou),shown(e))}
else if(t==='A'){var h=e.href;if(h&&kindOf(h)!=='?')add(h,kindOf(h),shown(e))}
if(t!=='HEAD'&&t!=='SCRIPT'&&t!=='STYLE'&&t!=='META'&&t!=='LINK'){var r;try{r=e.getBoundingClientRect()}catch(x){continue}
if(r.width>24&&r.height>24&&r.bottom>-vh&&r.top<vh*2){var inv=r.bottom>0&&r.right>0&&r.top<vh&&r.left<vw;bgOf(e,inv,null);bgOf(e,inv,'::before');bgOf(e,inv,'::after')}}}};
walk(document,0);
document.querySelectorAll('meta[property^="og:image"],meta[name="twitter:image"],link[rel="image_src"]').forEach(function(m){add(m.content||m.href,'i',false)});
document.querySelectorAll('meta[property^="og:video"],meta[property^="og:audio"],meta[name="twitter:player:stream"]').forEach(function(m){add(m.content,'?',false)});
document.querySelectorAll('link[rel=preload][as=video],link[rel=preload][as=audio],link[rel=preload][as=image]').forEach(function(l){add(l.href,l.as==='video'?'v':l.as==='audio'?'a':'i',false)});
try{performance.getEntriesByType('resource').forEach(function(e){var t=e.initiatorType,k=kindOf(e.name);if(t==='video')add(e.name,'v',false);else if(t==='audio')add(e.name,'a',false);else if(k!=='?')add(e.name,k,false);else if(/videoplayback|mime=(video|audio)/i.test(e.name))add(e.name,'v',false)})}catch(e){}
window.__brB=window.__brB||{};
Object.keys(out).filter(function(u){return u.indexOf('blob:')===0}).slice(0,30).forEach(function(u){if(window.__brB[u])return;try{fetch(u).then(function(r){return r.blob()}).then(function(b){window.__brB[u]={t:b.type,s:b.size}}).catch(function(){window.__brB[u]={t:'',s:-1}})}catch(x){window.__brB[u]={t:'',s:-1}}});
return JSON.stringify(Object.keys(out).map(function(u){return[u,out[u][0],out[u][1]]}))})()"""

/** Hitung elemen baru yang disembunyikan filter kosmetik. */
private const val COUNT_JS =
    "(function(){var seen=window.__brHid||(window.__brHid=new WeakSet()),n=0;" +
        "['__br_css','__br_css2'].forEach(function(id){var s=document.getElementById(id);if(!s||!s.sheet)return;" +
        "var r=s.sheet.cssRules;for(var i=0;i<r.length;i++){try{var e=document.querySelectorAll(r[i].selectorText);" +
        "for(var j=0;j<e.length;j++)if(!seen.has(e[j])){seen.add(e[j]);n++}}catch(x){}}});return n})()"

private const val META_JS = """(function(){var r={t:'',a:'',i:''};
try{var m=navigator.mediaSession&&navigator.mediaSession.metadata;if(m){r.t=m.title||'';r.a=m.artist||m.album||'';var aw=m.artwork||[],b=null,bs=-1;
for(var i=0;i<aw.length;i++){var z=parseInt((aw[i].sizes||'0').split('x')[0])||0;if(z>=bs){b=aw[i];bs=z}}if(b)r.i=b.src}}catch(e){}
if(!r.i){var els=[].slice.call(document.querySelectorAll('video,audio')),p=els.filter(function(e){return !e.paused})[0]||els[0];if(p&&p.poster)r.i=p.poster}
if(!r.i){var o=document.querySelector('meta[property="og:image:secure_url"],meta[property="og:image"],meta[name="twitter:image"]');if(o)r.i=o.content}
try{if(r.i)r.i=new URL(r.i,location.href).href}catch(e){r.i=''}
return JSON.stringify(r)})()"""

/** WebView yang tetap dianggap terlihat saat jendela aplikasi disembunyikan. */
class AppWebView(ctx: Context) : WebView(ctx) {
    @Volatile
    var keepVisible = false

    override fun destroy() {
        PageGrab.abort(this)
        super.destroy()
    }

    /** Status blokir halaman yang sedang dibuka, dibaca jembatan kosmetik. */
    @Volatile
    var adLevel = 0

    /** Nama profil samaran, null untuk tab biasa. */
    var profile: String? = null

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val c = super.onCreateInputConnection(outAttrs)
        if (profile != null) outAttrs.imeOptions = outAttrs.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        return c
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (keepVisible && visibility != View.VISIBLE) super.onWindowVisibilityChanged(View.VISIBLE)
        else super.onWindowVisibilityChanged(visibility)
    }
}

class MainActivity : AppCompatActivity() {

    private class HostStat {
        val n = AtomicInteger(0)
        val blocked = AtomicInteger(0)
    }

    private class Tab(web0: WebView?, val priv: Boolean = false, private val factory: (() -> WebView)? = null) {
        /** Mode desktop yang menempel di tab saat berpindah situs. */
        var desk: Boolean? = null
        private var _web: WebView? = web0
        var web: WebView
            get() {
                var w = _web
                if (w == null) {
                    w = factory!!.invoke()
                    _web = w
                }
                return w
            }
            set(v) {
                _web = v
            }
        val webOrNull: WebView? get() = _web
        val hasWeb: Boolean get() = _web != null
        val hosts = java.util.concurrent.ConcurrentHashMap<String, HostStat>()
        @Volatile var url = ""
        var atStart = false
        var fromStart = false
        /** Halaman di balik halaman awal setelah tombol kembali, untuk tombol maju. */
        var behind: String? = null
        var behindTitle = ""
        @Volatile var host = ""
        @Volatile var level = 0
        /** Host yang dibuka lewat tombol "Buka". Berlaku sampai tab ditutup. */
        val allowed: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
        @Volatile var playing = false
        val blocked = AtomicInteger(0)
        val hidden = AtomicInteger(0)
        var opener: Tab? = null
        var favicon: Bitmap? = null
        var title = ""
        var localName: String? = null
        var pending: String? = null
        var fromPopup = false
        val media: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet<String>())
        val images: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet<String>())
    }

    private val tabs = CopyOnWriteArrayList<Tab>()
    private lateinit var cur: Tab
    private val handler = Handler(Looper.getMainLooper())

    private fun isCur(t: Tab?): Boolean = ::cur.isInitialized && t === cur
    private fun dlgCtx(): Context =
        if (::cur.isInitialized && cur.priv) android.view.ContextThemeWrapper(this, R.style.Theme_Browserin_Incognito) else this

    private lateinit var root: View
    private lateinit var topBar: SwipeBar
    private lateinit var container: FrameLayout
    private lateinit var etUrl: EditText
    private lateinit var progress: LinearProgressIndicator
    private lateinit var findBar: View
    private lateinit var etFind: EditText
    private lateinit var tvFindCount: TextView
    private lateinit var ivSecurity: ImageView
    private lateinit var tvTabCount: TextView
    private lateinit var tvBlocked: TextView
    private lateinit var urlPill: View
    private lateinit var btnMenu: ImageButton
    private lateinit var pickBar: View
    private lateinit var tvSel: TextView

    private var topBarHidden = false
    private var topBarAnim: android.animation.ValueAnimator? = null
    private var scrollAccum = 0

    @Volatile
    private var proxyReady = true
    @Volatile
    private var blockedPosted = false
    private var dirty = false
    private var listsChanged = false
    private var privacyJs: String? = null
    private var uaMobile: String? = null
    private var uaDesktop: String? = null

    private var picking = false
    private var pickSel = ""
    private var previewOn = false
    private lateinit var btnPreview: MaterialButton

    private var bgService = false
    private var idleSince = 0L
    private var baseIme = 0
    private var baseHint: CharSequence? = null
    private var resumed = false

    // Bar proses pemuatan halaman.
    private var barOn = false
    private var barDone = false
    private var barReal = 0f
    private var barCreep = 0f
    private var barShown = 0f
    private val barTick = object : Runnable {
        override fun run() {
            if (!barOn) return
            if (!barDone) barCreep += (88f - barCreep) * 0.018f
            val target = if (barDone) 100f else minOf(95f, maxOf(barReal, barCreep))
            if (barShown < target) {
                barShown = minOf(target, barShown + maxOf(if (barDone) 3f else 0.35f, (target - barShown) * 0.2f))
                progress.setProgressCompat(barShown.toInt(), false)
            }
            if (barDone && barShown >= 100f) {
                handler.postDelayed({ if (barDone) barReset() }, 160)
            } else {
                handler.postDelayed(this, 40)
            }
        }
    }

    private var customView: View? = null
    private var customCb: WebChromeClient.CustomViewCallback? = null
    private var fileCb: ValueCallback<Array<Uri>>? = null
    private var permCb: ((Map<String, Boolean>) -> Unit)? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "filter_urls") listsChanged = true
        if (key != "lists_updated" && key != "custom_rules" && key != "site_levels" && key != "site_settings" && key?.startsWith("stat_") != true) {
            dirty = true
        }
    }

    private val fileLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data))
            fileCb = null
        }


    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { m ->
            val cb = permCb
            permCb = null
            cb?.invoke(m)
        }

    private val docStart: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)

    // ---------------------------------------------------------------- lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyScreenFlag()
        setContentView(R.layout.activity_main)
        root = findViewById(R.id.root)
        fixInsets()
        topBar = findViewById(R.id.topBar)
        container = findViewById(R.id.webContainer)
        startView = findViewById(R.id.startView)
        etUrl = findViewById(R.id.etUrl)
        progress = findViewById(R.id.progress)
        ivSecurity = findViewById(R.id.ivSecurity)
        tvTabCount = findViewById(R.id.tvTabCount)
        tvBlocked = findViewById(R.id.tvBlocked)
        urlPill = findViewById(R.id.urlPill)
        btnMenu = findViewById(R.id.btnMenu)
        pickBar = findViewById(R.id.pickBar)
        tvSel = findViewById(R.id.tvSel)
        etUrl.isSaveEnabled = false

        topBar.canSwipe = { Prefs.swipeTabs && ::cur.isInitialized && !etUrl.hasFocus() && !picking && findBar.visibility != View.VISIBLE }
        topBar.onDrag = { dx -> dragTab(dx) }
        topBar.onRelease = { go -> releaseTab(go) }

        // Alihkan fokus awal dari kolom alamat.
        root.isFocusableInTouchMode = true
        root.requestFocus()

        baseIme = etUrl.imeOptions
        baseHint = etUrl.hint
        Incognito.purge()
        Prefs.sp.edit().remove("stat_pending_clear").apply()

        etUrl.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                go(v.text.toString())
                true
            } else false
        }
        etUrl.setOnFocusChangeListener { _, focus ->
            if (!::cur.isInitialized) return@setOnFocusChangeListener
            if (focus) {
                setTopBarHidden(false)
                etUrl.setText(cur.url)
                etUrl.selectAll()
                warmSearchHost()
            } else {
                hideSuggestions()
                updateUi()
            }
        }
        etUrl.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                handler.removeCallbacks(sugTask)
                if (Prefs.searchSuggestions && etUrl.hasFocus()) {
                    handler.postDelayed(sugTask, 200)
                } else {
                    hideSuggestions()
                }
            }
        })
        ivSecurity.setOnClickListener { if (::cur.isInitialized) showSecurity() }
        tvBlocked.setOnClickListener { if (::cur.isInitialized) showSiteLevel() }
        findViewById<View>(R.id.btnTabs).setOnClickListener { showTabs() }
        findViewById<View>(R.id.btnMenu).setOnClickListener { showMenu() }
        findViewById<View>(R.id.btnPickUp).setOnClickListener { pickJs("up()") }
        findViewById<View>(R.id.btnPickDown).setOnClickListener { pickJs("down()") }
        findViewById<View>(R.id.btnPickBlock).setOnClickListener { pickBlock() }
        findViewById<View>(R.id.btnPickCancel).setOnClickListener { stopPick() }
        findBar = findViewById(R.id.findBar)
        etFind = findViewById(R.id.etFind)
        etFind.isSaveEnabled = false
        tvFindCount = findViewById(R.id.tvFindCount)
        etFind.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!::cur.isInitialized) return
                val q = s?.toString().orEmpty()
                if (q.isEmpty()) {
                    cur.web.clearMatches()
                    tvFindCount.text = ""
                } else {
                    cur.web.findAllAsync(q)
                }
            }
        })
        etFind.setOnEditorActionListener { _, _, _ ->
            if (::cur.isInitialized) cur.web.findNext(true)
            true
        }
        findViewById<View>(R.id.btnFindNext).setOnClickListener { if (::cur.isInitialized) cur.web.findNext(true) }
        findViewById<View>(R.id.btnFindPrev).setOnClickListener { if (::cur.isInitialized) cur.web.findNext(false) }
        findViewById<View>(R.id.btnFindClose).setOnClickListener { stopFind() }
        MediaBridge.onToggle = { play -> mediaCtl(play) }
        MediaBridge.onStop = {
            for (t in tabs) {
                t.playing = false
                t.webOrNull?.evaluateJavascript("window.__brCtl&&window.__brCtl('pause')", null)
            }
            stopBg()
        }
        MediaBridge.onTaskRemoved = {
            bgService = false
            for (t in tabs) {
                t.playing = false
                t.webOrNull?.let { w ->
                    w.evaluateJavascript("window.__brCtl&&window.__brCtl('pause')", null)
                    w.onPause()
                }
            }
        }
        btnPreview = findViewById(R.id.btnPickPreview)
        btnPreview.setOnClickListener {
            previewOn = btnPreview.isChecked
            applyPreview()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    !::cur.isInitialized -> finish()
                    sugPopup?.isShowing == true -> {
                        hideSuggestions()
                        etUrl.clearFocus()
                    }
                    customView != null -> chrome.onHideCustomView()
                    picking -> stopPick()
                    canBack(cur) -> pageBack()
                    tabs.size > 1 -> closeTab(cur)
                    else -> finish()
                }
            }
        })

        Prefs.sp.registerOnSharedPreferenceChangeListener(prefListener)
        showCrashIfAny()
        handler.postDelayed(mediaPoll, 1000)
        (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).registerAudioPlaybackCallback(playback, handler)
        ContextCompat.registerReceiver(
            this, noisy, android.content.IntentFilter(android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        syncProxy { openFromIntent(intent) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (tabs.isNotEmpty()) openFromIntent(intent)
    }

    private val dlListener: (DlItem, Int) -> Unit = { it, ev ->
        msg(if (ev == 0) "Unduhan dimulai" else "Unduhan selesai: ${it.name}")
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        Dl.addListener(dlListener)
        if (tabs.isNotEmpty() && ::cur.isInitialized) cur.web.onResume()
        applyPendingClear()
        if (!Prefs.hideToolbarScroll) setTopBarHidden(false)
        if (dirty) {
            dirty = false
            privacyJs = null
            uaMobile = null
            uaDesktop = null
            applyScreenFlag()
            syncProxy { applyLive() }
            if (listsChanged) {
                listsChanged = false
                Net.io.execute { AdBlocker.updateIfStale(applicationContext) }
            }
        }
        syncExitService()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) syncExitService()
    }

    /** Jalankan atau hentikan layanan hapus saat keluar. Penolakan sistem dicoba lagi saat jendela fokus. */
    private fun syncExitService() {
        val i = Intent(this, ClearDataService::class.java)
        if (!Prefs.clearOnExit) stopService(i)
        else try {
            startService(i)
        } catch (e: IllegalStateException) {
        }
    }

    /** Selesaikan penghapusan yang dipilih di layar Pengaturan. */
    private fun applyPendingClear() {
        val items = Prefs.sp.getStringSet("stat_pending_clear", null) ?: return
        if (tabs.isEmpty()) return
        Prefs.sp.edit().remove("stat_pending_clear").apply()
        for (t in tabs) {
            if (t.priv) continue
            val w = t.webOrNull ?: continue
            if ("history" in items) w.clearHistory()
            if ("cache" in items) w.clearCache(true)
        }
        if ("tabs" in items) resetTabs()
    }

    private fun normalWeb(): WebView? = tabs.firstOrNull { !it.priv && it.hasWeb }?.web

    private fun profileOf(t: Tab?): String? = if (t?.priv == true) (t.webOrNull as? AppWebView)?.profile else null

    /** Buang semua data mode samaran setelah tab samaran terakhir ditutup. */
    private fun endIncognito() {
        Incognito.wipe()
        Dl.dropPrivate(this)
        thumbCache.evictAll()
        Stats.hostBytes.clear()
        DnsGate.clearCache()
    }

    override fun onPause() {
        resumed = false
        Dl.removeListener(dlListener)
        pausedAt = System.currentTimeMillis()
        stopSlide()
        saveSession()
        Stats.save()
        val keep = Prefs.bgMedia
        val c = if (::cur.isInitialized) cur else null
        for (t in tabs) if (t.hasWeb && !(keep && (t.playing || t === c))) t.web.onPause()
        if (keep && tabs.any { it.playing }) startBg()
        if (keep && c != null && !c.playing) {
            // Cek status putar, lalu jeda halaman yang tidak memutar setelah 5 detik.
            c.web.evaluateJavascript(PLAY_JS) { r -> if (r == "true" && tabs.contains(c)) markPlaying(c, true) }
            handler.postDelayed({ if (!resumed && !c.playing && tabs.contains(c)) c.webOrNull?.onPause() }, 5000)
        }
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onDestroy() {
        Prefs.sp.unregisterOnSharedPreferenceChangeListener(prefListener)
        try {
            unregisterReceiver(noisy)
            (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).unregisterAudioPlaybackCallback(playback)
        } catch (e: Exception) {
        }
        MediaBridge.onToggle = null
        MediaBridge.onStop = null
        MediaBridge.onTaskRemoved = null
        handler.removeCallbacksAndMessages(null)
        sugCall?.cancel()
        stopBg()
        if (isFinishing && Prefs.clearOnExit) {
            Cleaner.run(applicationContext, Prefs.clearItems, normalWeb())
        }
        for (t in tabs) {
            t.webOrNull?.let { w ->
                (w.parent as? ViewGroup)?.removeView(w)
                w.onPause()
                if (t.priv) w.clearCache(true)
                w.destroy()
            }
        }
        tabs.clear()
        endIncognito()
        super.onDestroy()
    }

    private fun applyScreenFlag() {
        if (Prefs.blockScreenshots || (::cur.isInitialized && cur.priv && !Prefs.allowIncognitoScreenshots)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun openFromIntent(i: Intent?) {
        val d = i?.data
        val hasHttp = i?.action == Intent.ACTION_VIEW && d != null && (d.scheme == "https" || d.scheme == "http")
        val hasLocal = i?.action == Intent.ACTION_VIEW && d != null && (d.scheme == "file" || d.scheme == "content")
        if (tabs.isEmpty()) restoreSession(selectLast = !hasHttp && !hasLocal && !Prefs.startHome)
        when {
            hasHttp -> {
                val u = toUrl(d.toString())
                if (Prefs.openExternalIncognito && Incognito.supported) addPrivateTab(u) else addTab(u)
            }
            hasLocal -> openLocal(d!!)
            tabs.isEmpty() || Prefs.startHome -> addTab(null)
        }
    }

    /** Buka berkas HTML dan sejenisnya dari aplikasi lain. */
    private fun openLocal(uri: Uri) {
        val name = Uri.decode(uri.lastPathSegment ?: "berkas").substringAfterLast('/')
        Net.io.execute {
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw java.io.IOException("Kosong")
                if (bytes.size > 15 * 1024 * 1024) throw java.io.IOException("Berkas terlalu besar")
                var mime = contentResolver.getType(uri)?.substringBefore(';')?.lowercase() ?: ""
                val ext = name.substringAfterLast('.', "").lowercase()
                if (mime.isEmpty() || mime == "application/octet-stream" || mime == "*/*") {
                    mime = when (ext) {
                        "svg" -> "image/svg+xml"
                        "xml" -> "text/xml"
                        "xhtml", "xht" -> "application/xhtml+xml"
                        else -> "text/html"
                    }
                }
                val head = String(bytes, 0, minOf(bytes.size, 2048), Charsets.ISO_8859_1)
                val cs = Regex("charset\\s*=\\s*[\"']?([A-Za-z0-9_\\-]+)", RegexOption.IGNORE_CASE)
                    .find(head)?.groupValues?.get(1)
                val charset = try {
                    if (cs != null) java.nio.charset.Charset.forName(cs) else Charsets.UTF_8
                } catch (e: Exception) {
                    Charsets.UTF_8
                }
                val text = String(bytes, charset)
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    val t = addTab(null, false, Prefs.openExternalIncognito && Incognito.supported)
                    t.localName = name
                    t.title = name
                    t.web.loadDataWithBaseURL(null, text, mime, "utf-8", null)
                    updateUi()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    msg("Tidak bisa membuka berkas: " + (e.message ?: "gagal"))
                    if (tabs.isEmpty()) addTab(null)
                }
            }
        }
    }

    // ---------------------------------------------------------------- sesi tab

    private fun saveSession() {
        if (tabs.isEmpty()) return
        try {
            val arr = JSONArray()
            var idx = 0
            for (t in tabs) {
                val u = t.pending ?: t.url
                if (t.priv || !u.startsWith("https://")) continue
                if (t === cur) idx = arr.length()
                arr.put(JSONObject().put("u", u).put("t", t.title).put("d", t.desk == true))
            }
            val o = JSONObject().put("cur", idx).put("tabs", arr)
            File(filesDir, "session.json").writeText(o.toString())
        } catch (e: Exception) {
        }
    }

    private fun restoreSession(selectLast: Boolean = true) {
        try {
            val f = File(filesDir, "session.json")
            if (!f.exists()) return
            val o = JSONObject(f.readText())
            val a = o.getJSONArray("tabs")
            if (a.length() == 0) return
            for (i in 0 until a.length()) {
                val e = a.getJSONObject(i)
                val u = e.getString("u")
                if (!u.startsWith("https://")) continue
                val t = Tab(null) { newWebView() }
                t.url = u
                t.host = hostOf(u)
                t.title = e.optString("t")
                t.pending = u
                if (e.optBoolean("d")) t.desk = true
                tabs.add(t)
            }
            if (selectLast && tabs.isNotEmpty()) select(tabs[o.optInt("cur", 0).coerceIn(0, tabs.size - 1)])
        } catch (e: Exception) {
        }
    }

    private fun showCrashIfAny() {
        val pending = CrashReport.pending(this)
        if (!pending.exists()) return
        val text = try {
            pending.readText()
        } catch (e: Exception) {
            ""
        }
        if (text.isBlank()) {
            CrashReport.clear(this)
            return
        }
        val saved = CrashReport.savedName(this) ?: CrashReport.export(this, text)
        val where = if (saved != null) "Tersimpan di Download/$saved"
        else "Gagal menyimpan ke Download. Dicoba lagi nanti."
        val shown = if (text.length > 6000) text.take(2000) + "\n...\n" + text.takeLast(4000) else text
        // Lepas penanda laporan crash internal setelah file berhasil diekspor.
        val done: () -> Unit = { if (saved != null) CrashReport.clear(this) }
        MaterialAlertDialogBuilder(this).setTitle("Laporan crash terakhir")
            .setMessage("$where\n\n$shown")
            .setPositiveButton("Salin") { _, _ ->
                val cb = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("crash", text))
                done()
            }
            .setNegativeButton("Tutup") { _, _ -> done() }
            .show()
    }

    // ---------------------------------------------------------------- media latar belakang

    private var mediaTab: Tab? = null

    private fun markPlaying(t: Tab, now: Boolean) {
        if (now) mediaTab = t
        if (t.playing == now) return
        t.playing = now
        try {
            t.webOrNull?.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, !now)
        } catch (e: Exception) {
        }
        if (!now && ::cur.isInitialized && t !== cur) {
            t.webOrNull?.let { w ->
                if (w.parent === container) {
                    container.removeView(w)
                    w.onPause()
                }
            }
        }
        if (now && Prefs.bgMedia) {
            startBg()
        }
    }

    /** Cek status panggilan suara. */
    private fun inCall(): Boolean =
        (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).mode != android.media.AudioManager.MODE_NORMAL

    /** Telepon berlangsung, atau ada suara media dari aplikasi lain atau tab lain. */
    private fun interrupted(): Boolean =
        inCall() || (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).isMusicActive

    private fun resumeMedia() {
        if (!Prefs.bgMedia || interrupted()) return
        for (t in tabs) if (t.url.startsWith("https://") && (isCur(t) || t.playing || t === mediaTab)) {
            t.webOrNull?.evaluateJavascript("window.__brResume&&window.__brResume()", null)
        }
    }

    /** Dipanggil sistem begitu ada pemutar lain mulai atau berhenti. */
    private val playback = object : android.media.AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<android.media.AudioPlaybackConfiguration>?) {
            handler.post { resumeMedia() }
            handler.postDelayed({ resumeMedia() }, 600)
        }
    }

    /** Jeda media saat headset dicabut. */
    private val noisy = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            mediaCtl(false)
        }
    }

    private var pausedAt = 0L

    private val mediaPoll = object : Runnable {
        override fun run() {
            if (++pollCount % 15 == 0) Stats.save()
            val busy = interrupted()
            val asleep = !resumed && !bgService && tabs.none { it.playing } &&
                System.currentTimeMillis() - pausedAt > 10000L
            if (!asleep) for (t in tabs) {
                if (Prefs.bgMedia && t.url.startsWith("https://") && (isCur(t) || t.playing || t === mediaTab)) {
                    if (!busy) t.web.evaluateJavascript("window.__brResume&&window.__brResume()", null)
                    t.web.evaluateJavascript(PLAY_JS) { r -> markPlaying(t, r == "true") }
                } else markPlaying(t, false)
            }
            if (bgService) {
                val any = tabs.any { it.playing }
                val mt = tabs.firstOrNull { it.playing } ?: mediaTab
                if (mt != null) {
                    if (metaTab !== mt) {
                        metaTab = mt
                        metaTitle = ""
                        metaArtist = ""
                        artUrl = ""
                        MediaBridge.art = null
                        metaAt = 0L
                    }
                    MediaBridge.title = if (mt.priv) "Media samaran" else metaTitle.ifBlank { mt.title }
                    MediaBridge.artist = if (mt.priv) "" else metaArtist
                    MediaBridge.host = if (mt.priv) "" else hostOf(mt.url)
                    val nowMs = System.currentTimeMillis()
                    if (!mt.priv && nowMs - metaAt > (if (artUrl.isEmpty()) 3000L else 8000L)) {
                        metaAt = nowMs
                        loadMeta(mt)
                    }
                }
                MediaBridge.playing = any
                BgMediaService.instance?.refresh()
                if (any || inCall()) idleSince = 0L
                else {
                    val now = System.currentTimeMillis()
                    if (idleSince == 0L) idleSince = now
                    else if (now - idleSince > 180_000L) {
                        stopBg()
                        if (!resumed) for (t in tabs) {
                            // Batalkan lanjut otomatis setelah terhenti lama.
                            t.webOrNull?.evaluateJavascript("window.__brCtl&&window.__brCtl('pause')", null)
                            t.webOrNull?.onPause()
                        }
                    }
                }
            }
            handler.postDelayed(this, 1000)
        }
    }

    private var metaTab: Tab? = null
    private var metaTitle = ""
    private var metaArtist = ""
    private var metaAt = 0L
    private var artUrl = ""
    private var pollCount = 0

    /** Ambil judul, artis, dan sampul dari media session halaman. Cadangannya poster video atau og:image. */
    private fun loadMeta(t: Tab) {
        t.web.evaluateJavascript(META_JS) { r ->
            if (metaTab !== t) return@evaluateJavascript
            try {
                val raw = JSONTokener(r).nextValue() as? String ?: return@evaluateJavascript
                val o = JSONObject(raw)
                metaTitle = o.optString("t")
                metaArtist = o.optString("a")
                val img = o.optString("i")
                if (img.startsWith("https://") && img != artUrl) {
                    artUrl = img
                    fetchArt(img, t.url)
                }
            } catch (e: Exception) {
            }
        }
    }

    private fun fetchArt(url: String, page: String) {
        val ua = Privacy.userAgent(this)
        val referer = Privacy.referer(page)
        Net.io.execute {
            try {
                val c = Net.client.newBuilder().cookieJar(WebCookieJar)
                    .callTimeout(10, java.util.concurrent.TimeUnit.SECONDS).build()
                val b = Request.Builder().url(url).header("User-Agent", ua)
                if (!referer.isNullOrBlank()) b.header("Referer", referer)
                c.newCall(b.build()).execute().use { r ->
                    val body = r.body
                    if (r.isSuccessful && body != null && body.contentLength() < 6_000_000L) {
                        val bytes = body.bytes()
                        val bounds = BitmapFactory.Options()
                        bounds.inJustDecodeBounds = true
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        var sample = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 700) sample *= 2
                        val opt = BitmapFactory.Options()
                        opt.inSampleSize = sample
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opt)
                        if (bmp != null) {
                            runOnUiThread {
                                if (artUrl == url) {
                                    MediaBridge.art = bmp
                                    BgMediaService.instance?.refresh(true)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
            }
        }
    }

    /** Putar atau jeda media dari tombol notifikasi. */
    private fun mediaCtl(play: Boolean) {
        val t = tabs.firstOrNull { it.playing } ?: mediaTab ?: return
        if (!tabs.contains(t)) return
        t.web.onResume()
        t.web.evaluateJavascript("window.__brCtl&&window.__brCtl('${if (play) "play" else "pause"}')", null)
        MediaBridge.playing = play
        BgMediaService.instance?.refresh()
        idleSince = if (play) 0L else System.currentTimeMillis()
    }

    private fun startBg() {
        if (bgService) return
        val mt = tabs.firstOrNull { it.playing } ?: mediaTab
        MediaBridge.title = if (mt?.priv == true) "Media samaran" else mt?.title.orEmpty()
        MediaBridge.host = if (mt != null && !mt.priv) hostOf(mt.url) else ""
        MediaBridge.playing = true
        try {
            ContextCompat.startForegroundService(this, Intent(this, BgMediaService::class.java))
            bgService = true
            idleSince = 0L
        } catch (e: Exception) {
        }
    }

    private fun stopBg() {
        if (!bgService) return
        bgService = false
        MediaBridge.art = null
        artUrl = ""
        stopService(Intent(this, BgMediaService::class.java))
    }

    // ---------------------------------------------------------------- proxy dan DNS

    private fun syncProxy(done: () -> Unit) {
        DnsGate.clearCache()
        val ex = ContextCompat.getMainExecutor(this)
        val supported = WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
        if (Prefs.dnsEnabled) {
            if (!supported) {
                proxyReady = false
                msg("WebView tidak mendukung proxy. Semua koneksi diblokir karena DNS kustom aktif.")
                done()
                return
            }
            proxyReady = false
            val port = LocalProxy.start()
            val cfg = ProxyConfig.Builder().addProxyRule("127.0.0.1:$port").build()
            ProxyController.getInstance().setProxyOverride(cfg, ex) {
                proxyReady = true
                done()
            }
        } else {
            proxyReady = true
            if (supported) ProxyController.getInstance().clearProxyOverride(ex) { done() } else done()
        }
    }

    // ---------------------------------------------------------------- tab

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun color(id: Int) = ContextCompat.getColor(this, id)

    private fun color(priv: Boolean, id: Int, privId: Int) = color(if (priv) privId else id)

    private fun msg(s: String) = Snackbar.make(root, s, Snackbar.LENGTH_SHORT).show()

    private fun tabOf(v: WebView?): Tab? = tabs.firstOrNull { it.webOrNull === v }

    private fun hostOf(url: String): String = try {
        Uri.parse(url).host ?: ""
    } catch (e: Exception) {
        ""
    }

    private fun ua(desk: Boolean): String =
        if (desk) uaDesktop ?: Privacy.desktopUserAgent(this).also { uaDesktop = it }
        else uaMobile ?: Privacy.userAgent(this).also { uaMobile = it }

    private fun uaFor(v: WebView, host: String): String =
        ua(tabOf(v)?.desk ?: (SiteSettings.get(host, "desktop") == "on"))

    /** Terapkan pengaturan situs ke WebView sebelum memuat halaman milik host ini. */
    private fun applySite(v: WebView, host: String) {
        val u = uaFor(v, host)
        if (v.settings.userAgentString != u) {
            // Hentikan muatan sebelum mengganti user agent.
            v.stopLoading()
            v.settings.userAgentString = u
        }
        applyRules(v, host)
    }

    /** Terapkan aturan situs tanpa mengganti user agent. */
    private fun applyRules(v: WebView, host: String) {
        val t = tabOf(v)
        if (t != null && t.desk == null && SiteSettings.overrideOf(host, "desktop") == "on") t.desk = true
        val s = v.settings
        s.mediaPlaybackRequiresUserGesture = SiteSettings.get(host, "autoplay") != "allow"
        val js = SiteSettings.get(host, "js") == "on"
        if (s.javaScriptEnabled != js) s.javaScriptEnabled = js
    }

    private fun barStart() {
        if (barOn && !barDone) return
        handler.removeCallbacks(barTick)
        barOn = true
        barDone = false
        barReal = 0f
        barCreep = 6f
        barShown = 0f
        progress.visibility = View.VISIBLE
        progress.setProgressCompat(0, false)
        handler.post(barTick)
    }

    private fun barProgress(p: Int) {
        if (!barOn || barDone) barStart()
        if (p > barReal) barReal = p.toFloat()
    }

    private fun barFinish() {
        if (barOn) barDone = true
    }

    private fun barReset() {
        handler.removeCallbacks(barTick)
        barOn = false
        barDone = false
        barShown = 0f
        progress.visibility = View.INVISIBLE
    }

    /** Resolve host mesin pencari lebih awal. */
    private fun warmSearchHost() {
        val h = hostOf(Search.current(::cur.isInitialized && cur.priv).url)
        if (h.isEmpty()) return
        Net.io.execute {
            try {
                DnsGate.lookup(h)
            } catch (e: Exception) {
            }
        }
    }

    private fun loadIn(t: Tab, url: String, extra: Map<String, String> = emptyMap()) {
        if (t.atStart) {
            t.atStart = false
            t.behind = null
            if (t.hasWeb && t.web.copyBackForwardList().size > 0) freshWeb(t)
        }
        t.url = url
        if (::cur.isInitialized && isCur(t)) renderStart()
        applySite(t.web, hostOf(url))
        if (isCur(t)) barStart()
        t.web.loadUrl(url, Privacy.headers() + extra)
    }

    /** Muat setelah callback WebView selesai. */
    private fun loadLater(v: WebView, url: String) {
        handler.post {
            val t = tabOf(v) ?: return@post
            loadIn(t, url)
        }
    }

    /** Mundur atau maju dengan user agent milik halaman tujuan. */
    private fun step(w: WebView, n: Int) {
        val list = w.copyBackForwardList()
        val url = list.getItemAtIndex(list.currentIndex + n)?.url
        if (url != null && url.startsWith("https://")) applySite(w, hostOf(url))
        w.goBackOrForward(n)
    }

    // ---------------------------------------------------------------- geser antar tab

    private var peek: Tab? = null
    private var peekDir = 1
    private var dragX = 0f
    private var slide: android.animation.ValueAnimator? = null

    private fun neighbor(dir: Int): Tab? {
        val group = tabs.filter { it.priv == cur.priv }
        val idx = group.indexOf(cur)
        if (group.size <= 1 || idx < 0) return null
        return group[(idx + dir + group.size) % group.size]
    }

    /** Halaman aktif dan tetangganya bergerak bersambung mengikuti jari. */
    private fun dragTab(dx: Float) {
        if (!::cur.isInitialized || slide != null) return
        val dir = if (dx < 0) 1 else -1
        val t = neighbor(dir) ?: return
        peekDir = dir
        if (peek !== t) {
            dropPeek()
            peek = t
            val w = t.web
            w.translationX = dir * container.width.toFloat()
            if (w.parent !== container) {
                (w.parent as? ViewGroup)?.removeView(w)
                container.addView(w, FrameLayout.LayoutParams(-1, -1))
            }
            w.onResume()
        }
        place(dx)
    }

    private fun place(x: Float) {
        dragX = x
        cur.web.translationX = x
        peek?.web?.translationX = x + peekDir * container.width
        val p = peek
        if (cur.atStart) {
            startView.translationX = if (p?.atStart == true) 0f else x
        } else if (p?.atStart == true) {
            if (startView.visibility != View.VISIBLE) showStartFor(p)
            startView.translationX = x + peekDir * container.width
        } else {
            startView.visibility = View.GONE
        }
    }

    private fun releaseTab(go: Boolean) {
        val t = peek ?: return
        if (slide != null) return
        val end = if (go) -peekDir * container.width.toFloat() else 0f
        val anim = android.animation.ValueAnimator.ofFloat(dragX, end)
        slide = anim
        anim.duration = 180
        anim.addUpdateListener { place(it.animatedValue as Float) }
        anim.addListener(object : android.animation.AnimatorListenerAdapter() {
            private var cancelled = false
            override fun onAnimationCancel(animation: android.animation.Animator) {
                cancelled = true
            }
            override fun onAnimationEnd(animation: android.animation.Animator) {
                slide = null
                if (cancelled) return
                if (go) {
                    peek = null
                    select(t)
                } else {
                    stopSlide()
                }
            }
        })
        anim.start()
    }

    private fun dropPeek() {
        val t = peek ?: return
        peek = null
        val w = t.webOrNull ?: return
        if (Prefs.bgMedia && t.playing) {
            w.translationX = -(container.width.coerceAtLeast(1) * 3f)
        } else {
            container.removeView(w)
            w.onPause()
        }
    }

    private fun stopSlide() {
        slide?.cancel()
        slide = null
        if (::cur.isInitialized) cur.webOrNull?.translationX = 0f
        dropPeek()
        startView.translationX = 0f
        renderStart()
    }


    private fun setTopBarHidden(hide: Boolean) {
        if (!::topBar.isInitialized || topBarHidden == hide) return
        topBarHidden = hide
        topBarAnim?.cancel()
        val lp = topBar.layoutParams as? LinearLayout.LayoutParams ?: return
        val h = topBar.height
        if (hide && h <= 0) {
            topBarHidden = false
            return
        }
        val start = lp.topMargin
        val end = if (hide) -h else 0
        if (start == end) return
        topBarAnim = android.animation.ValueAnimator.ofInt(start, end).apply {
            duration = 180
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            addUpdateListener {
                lp.topMargin = it.animatedValue as Int
                topBar.requestLayout()
            }
            start()
        }
    }

    private fun addPrivateTab(url: String? = null) {
        if (!Incognito.supported) {
            msg("Mode samaran butuh Android System WebView yang lebih baru")
            return
        }
        addTab(url, priv = true)
    }

    private fun addTab(url: String?, startPage: Boolean = true, priv: Boolean = false, after: Tab? = null): Tab {
        val t = Tab(newWebView(priv), priv)
        val idx = if (after != null) tabs.indexOf(after) else -1
        if (idx >= 0) tabs.add(idx + 1, t) else tabs.add(t)
        select(t)
        if (url != null) loadIn(t, url) else if (startPage) showStart(t)
        return t
    }

    private fun select(t: Tab) {
        stopSlide()
        if (picking) stopPick()
        if (::findBar.isInitialized && findBar.visibility == View.VISIBLE) stopFind()
        cur = t
        val keep = Prefs.bgMedia
        val w = t.web
        // Tab yang memutar media digeser keluar layar, tab lain dilepas.
        // Dengan begitu halaman tetap dianggap terlihat dan media tidak berhenti saat pindah tab.
        for (i in container.childCount - 1 downTo 0) {
            val v = container.getChildAt(i)
            if (v === w) continue
            val owner = tabs.firstOrNull { it.webOrNull === v }
            if (keep && owner != null && owner.playing) {
                v.translationX = -(container.width.coerceAtLeast(1) * 3f)
            } else {
                container.removeViewAt(i)
            }
        }
        w.translationX = 0f
        if (w.parent !== container) {
            (w.parent as? ViewGroup)?.removeView(w)
            container.addView(w, FrameLayout.LayoutParams(-1, -1))
        }
        for (o in tabs) if (o !== t && !(keep && o.playing)) o.webOrNull?.onPause()
        w.onResume()
        val p = t.pending
        if (p != null) {
            t.pending = null
            loadIn(t, p)
        }
        barReset()
        setTopBarHidden(false)
        scrollAccum = 0
        applyScreenFlag()
        updateUi()
    }

    private fun destroyWeb(t: Tab, wipeCache: Boolean = false) {
        t.webOrNull?.let { w ->
            (w.parent as? ViewGroup)?.removeView(w)
            if (wipeCache) w.clearCache(true)
            w.destroy()
        }
        if (mediaTab === t) mediaTab = null
        if (metaTab === t) metaTab = null
    }

    private fun closeTab(t: Tab) = closeTabs(listOf(t))

    /** Tutup sekumpulan tab, lalu tampilkan tab pembuka, tetangga, atau tab baru. */
    private fun closeTabs(gone: List<Tab>) {
        val i = tabs.indexOf(gone.firstOrNull() ?: return)
        if (i < 0) return
        if (picking) stopPick()
        stopSlide()
        tabs.removeAll(gone.toSet())
        val lastPrivate = gone.any { it.priv } && tabs.none { it.priv }
        for (t in gone) destroyWeb(t, lastPrivate && t.priv)
        if (lastPrivate) endIncognito()
        when {
            tabs.isEmpty() -> addTab(null)
            cur in gone -> select(cur.opener?.takeIf { it in tabs } ?: tabs[minOf(i, tabs.size - 1)])
            else -> updateUi()
        }
    }

    private val scripts = java.util.WeakHashMap<WebView, ScriptHandler>()

    /** Terapkan pengaturan yang bisa berubah tanpa memuat ulang halaman. */
    private fun tuneWeb(w: WebView) {
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(
                    w.settings, if (Prefs.stripHeaders) emptySet() else setOf("*")
                )
            }
        } catch (e: Exception) {
        }
        val profile = (w as? AppWebView)?.profile
        val cm = profile?.let { Incognito.cookies(it) } ?: CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(w, !Prefs.block3pCookies)
        (w as? AppWebView)?.keepVisible = Prefs.bgMedia
        if (docStart) {
            try {
                scripts.remove(w)?.remove()
                scripts[w] = WebViewCompat.addDocumentStartJavaScript(w, privJs(), setOf("*"))
            } catch (e: Exception) {
            }
        }
    }

    /** Terapkan pengaturan baru ke semua tab tanpa memuat ulang. */
    private fun applyLive() {
        for (t in tabs) {
            val w = t.webOrNull ?: continue
            tuneWeb(w)
            applySite(w, hostOf(t.url))
        }
    }

    private fun roundRect(color: Int, radiusDp: Int) = android.graphics.drawable.GradientDrawable().apply {
        cornerRadius = dp(radiusDp).toFloat()
        setColor(color)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (customView == null) {
            restoreSystemBars()
            handler.postDelayed({ if (!isFinishing && customView == null) restoreSystemBars() }, 150)
        }
    }

    /** Hitung jarak ke bilah sistem, termasuk saat bilah disembunyikan. */
    private fun fixInsets() {
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        val frame = findViewById<View>(android.R.id.content).parent as? View
        frame?.fitsSystemWindows = false
        root.viewTreeObserver.addOnGlobalLayoutListener { applyInsets() }
    }

    /** Baca jarak bilah sistem dari jendela. */
    private fun applyInsets() {
        val ins = androidx.core.view.ViewCompat.getRootWindowInsets(window.decorView) ?: return
        val bars = ins.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.systemBars())
        val cut = ins.getInsets(WindowInsetsCompat.Type.displayCutout())
        val ime = ins.getInsets(WindowInsetsCompat.Type.ime())
        var status = maxOf(bars.top, cut.top)
        val portrait = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        if (status == 0 && portrait && !isInMultiWindowMode) {
            val id = resources.getIdentifier("status_bar_height", "dimen", "android")
            if (id != 0) status = resources.getDimensionPixelSize(id)
        }
        val at = IntArray(2)
        root.getLocationInWindow(at)
        val left = maxOf(bars.left, cut.left)
        val top = maxOf(0, status - at[1])
        val right = maxOf(bars.right, cut.right)
        val bottom = maxOf(bars.bottom, ime.bottom)
        if (root.paddingLeft != left || root.paddingTop != top || root.paddingRight != right || root.paddingBottom != bottom) {
            root.setPadding(left, top, right, bottom)
        }
    }

    @Suppress("DEPRECATION")
    private fun restoreSystemBars() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        val c = WindowInsetsControllerCompat(window, window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        c.show(WindowInsetsCompat.Type.systemBars())
        if (::root.isInitialized) {
            root.requestApplyInsets()
            root.post { applyInsets() }
        }
        if (::cur.isInitialized) applyIncognitoTheme(cur.priv)
    }

    private fun applyIncognitoTheme(priv: Boolean) {
        val dark = priv || night
        val surf = color(priv, R.color.surface, R.color.inc_surface)
        val cont = color(priv, R.color.container, R.color.inc_container)
        val onSurf = color(priv, R.color.on_surface, R.color.inc_on_surface)
        val prim = color(priv, R.color.primary, R.color.inc_primary)
        val chipBg = if (priv) 0xFF25304F.toInt() else color(R.color.primary_tint)
        val muted = if (priv) 0xFF9AA0AB.toInt() else if (night) 0xFF9AA0AB.toInt() else 0xFF5F6672.toInt()

        root.setBackgroundColor(surf)
        topBar.setBackgroundColor(surf)
        urlPill.background = roundRect(cont, 26)
        etUrl.setTextColor(onSurf)
        etUrl.setHintTextColor(muted)
        ImageViewCompat.setImageTintList(ivSecurity, ColorStateList.valueOf(onSurf))
        ImageViewCompat.setImageTintList(btnMenu, ColorStateList.valueOf(onSurf))
        tvBlocked.background = roundRect(chipBg, 14)
        tvBlocked.setTextColor(prim)
        tvTabCount.background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = dp(7).toFloat()
            setStroke(dp(2), onSurf)
        }
        tvTabCount.setTextColor(onSurf)
        findBar.setBackgroundColor(cont)
        etFind.setTextColor(onSurf)
        etFind.setHintTextColor(muted)
        tvFindCount.setTextColor(onSurf)
        val tintList = ColorStateList.valueOf(onSurf)
        ImageViewCompat.setImageTintList(findViewById(R.id.btnFindPrev), tintList)
        ImageViewCompat.setImageTintList(findViewById(R.id.btnFindNext), tintList)
        ImageViewCompat.setImageTintList(findViewById(R.id.btnFindClose), tintList)
        pickBar.setBackgroundColor(cont)
        tvSel.setTextColor(onSurf)

        window.statusBarColor = surf
        window.navigationBarColor = surf
        val c = WindowInsetsControllerCompat(window, window.decorView)
        c.isAppearanceLightStatusBars = !dark
        c.isAppearanceLightNavigationBars = !dark
    }

    private fun updateUi() {
        val t = cur
        if (!etUrl.hasFocus()) {
            val h = if (t.url.startsWith("https://")) hostOf(t.url) else (t.localName ?: "")
            etUrl.setText(h)
        }
        tvTabCount.text = tabs.count { it.priv == t.priv }.toString()
        etUrl.hint = if (t.priv) "Cari atau ketik alamat (samaran)" else baseHint
        etUrl.imeOptions = if (t.priv) baseIme or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING else baseIme
        val mask = if (t.priv) ContextCompat.getDrawable(this, R.drawable.ic_incognito)?.mutate() else null
        mask?.setTint(color(R.color.inc_on_surface))
        etUrl.setCompoundDrawablesRelativeWithIntrinsicBounds(mask, null, null, null)
        etUrl.compoundDrawablePadding = dp(8)
        ivSecurity.setImageResource(if (t.url.startsWith("https://")) R.drawable.ic_lock else R.drawable.ic_shield)
        applyIncognitoTheme(t.priv)
        updateBlocked()
        renderStart()
    }

    private fun updateBlocked() {
        if (!::cur.isInitialized) return
        val n = cur.blocked.get()
        tvBlocked.text = if (n > 999) "999+" else n.toString()
        tvBlocked.alpha = if (n == 0) 0.55f else 1f
    }

    private fun reload() {
        if (cur.atStart) return
        val w = cur.web
        if (w.url?.startsWith("https://") == true) w.reload()
        else if (cur.url.startsWith("https://")) loadIn(cur, cur.url)
    }

    // ---------------------------------------------------------------- navigasi

    private fun toUrl(q: String): String {
        if (q.startsWith("https://") || q.startsWith("http://")) return Privacy.cleanUrl(Privacy.https(q))
        val special = Regex("^(javascript|file|content|data|intent|about|view-source|blob):", RegexOption.IGNORE_CASE)
        if (!special.containsMatchIn(q) && !q.contains(' ') && (q.contains('.') || q.startsWith("localhost"))) {
            return Privacy.cleanUrl("https://$q")
        }
        return Search.searchUrl(q, ::cur.isInitialized && cur.priv)
    }

    private fun go(text: String) {
        val q = text.trim()
        if (q.isEmpty()) return
        hideSuggestions()
        etUrl.clearFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(etUrl.windowToken, 0)
        loadIn(cur, toUrl(q))
    }

    private val night: Boolean
        get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun pageHtml(body: String, dark: Boolean = night): String {
        val bg = if (dark) "#111318" else "#FFFFFF"
        val fg = if (dark) "#E7E9EE" else "#14171C"
        val muted = if (dark) "#9AA0AB" else "#5F6672"
        val accent = if (dark) "#9DB4FF" else "#3B6BFF"
        return "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'><style>" +
            "body{margin:0;min-height:100vh;display:flex;flex-direction:column;align-items:center;" +
            "justify-content:center;font-family:sans-serif;background:$bg;color:$fg;text-align:center;padding:24px;box-sizing:border-box}" +
            "h1{font-size:28px;font-weight:600;margin:20px 0 6px}p{margin:0 0 20px;color:$muted;font-size:15px;word-break:break-all}" +
            "a{display:inline-block;margin-top:8px;background:$accent;color:$bg;border-radius:24px;padding:12px 28px;text-decoration:none;font-weight:600}" +
            "svg{stroke:$accent;fill:none;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round}" +
            "</style></head><body>$body</body></html>"
    }

    private lateinit var startView: StartView

    private fun startChips() = listOf(
        if (Prefs.dnsEnabled) "DNS aman aktif" else "DNS sistem",
        "Blokir iklan: ${AdLevels.name(Prefs.adLevel)}",
        if (Prefs.block3pCookies) "Cookie pihak ketiga diblokir" else "Cookie pihak ketiga diizinkan",
        if (Prefs.dnt) "Do Not Track aktif" else "Do Not Track mati"
    )

    private fun showStartFor(t: Tab) {
        startView.bind(t.priv, night || t.priv, startChips())
        startView.visibility = View.VISIBLE
    }

    private fun renderStart() {
        if (!::cur.isInitialized) return
        if (cur.atStart) showStartFor(cur) else startView.visibility = View.GONE
    }

    private fun showStart(t: Tab) {
        val live = t.hasWeb && t.url.startsWith("https://")
        t.behind = if (live) t.url else null
        t.behindTitle = t.title
        if (live) {
            t.web.evaluateJavascript("window.__brCtl&&window.__brCtl('pause')", null)
            t.playing = false
        }
        t.atStart = true
        t.fromStart = true
        t.url = ""
        t.host = ""
        t.title = ""
        t.localName = null
        if (::cur.isInitialized && isCur(t)) {
            barReset()
            updateUi()
        }
    }

    private fun canBack(t: Tab) = !t.atStart && (t.web.canGoBack() || t.fromStart)

    private fun canForward(t: Tab) = if (t.atStart) t.behind != null else t.web.canGoForward()

    private fun pageBack() {
        if (cur.web.canGoBack()) step(cur.web, -1) else if (cur.fromStart) showStart(cur)
    }

    private fun pageForward() {
        if (!cur.atStart) {
            step(cur.web, 1)
            return
        }
        val u = cur.behind ?: return
        cur.atStart = false
        cur.behind = null
        cur.url = u
        cur.host = hostOf(u)
        cur.title = cur.behindTitle
        updateUi()
    }

    /** Ganti WebView tab dengan yang baru tanpa riwayat. */
    private fun freshWeb(t: Tab) {
        val old = t.web
        (old.parent as? ViewGroup)?.removeView(old)
        old.destroy()
        t.web = newWebView(t.priv)
        if (isCur(t)) select(t)
    }

    private fun showError(v: WebView, url: String, desc: String) {
        val retry = if (url.startsWith("https://")) "<a href='${TextUtils.htmlEncode(url)}'>Coba lagi</a>" else ""
        val body = "<svg width='72' height='72' viewBox='0 0 24 24'><circle cx='12' cy='12' r='10'/>" +
            "<path d='M12 8v5M12 16.5v.5'/></svg><h1>Gagal memuat halaman</h1>" +
            "<p>${TextUtils.htmlEncode(desc)}</p><p>${TextUtils.htmlEncode(url)}</p>$retry"
        v.loadDataWithBaseURL(null, pageHtml(body, night || tabOf(v)?.priv == true), "text/html", "UTF-8", null)
    }

    private fun openExternal(u: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (e: ActivityNotFoundException) {
        }
    }

    // ---------------------------------------------------------------- buka di aplikasi

    private fun appHandler(u: Uri): ResolveInfo? = try {
        val pm = packageManager
        val flags = PackageManager.MATCH_DEFAULT_ONLY
        val browsers = pm.queryIntentActivities(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE),
            flags
        ).map { it.activityInfo.packageName }.toSet()
        val i = Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE)
        pm.queryIntentActivities(i, flags).firstOrNull {
            it.activityInfo.packageName != packageName && it.activityInfo.packageName !in browsers
        }
    } catch (e: Exception) {
        null
    }

    private fun askOpenApp(u: Uri, h: ResolveInfo, stay: () -> Unit) {
        val label = h.loadLabel(packageManager).toString()
        MaterialAlertDialogBuilder(dlgCtx()).setTitle("Buka di aplikasi?")
            .setMessage("Tautan ini bisa dibuka di $label.")
            .setPositiveButton("Buka") { _, _ ->
                try {
                    startActivity(
                        Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE)
                            .setPackage(h.activityInfo.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    stay()
                }
            }
            .setNegativeButton("Tetap di sini") { _, _ -> stay() }
            .show()
    }

    private fun intentFallback(t: Tab?, fb: String?) {
        if (t != null && fb != null && fb.startsWith("https://")) loadIn(t, fb)
        else msg("Aplikasi tidak ditemukan")
    }

    private fun handleIntentUri(t: Tab?, s: String) {
        val i = try {
            Intent.parseUri(s, Intent.URI_INTENT_SCHEME)
        } catch (e: Exception) {
            return
        }
        val fb = i.getStringExtra("browser_fallback_url")
        if (i.action == null) i.action = Intent.ACTION_VIEW
        i.addCategory(Intent.CATEGORY_BROWSABLE)
        i.component = null
        i.selector = null
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Prefs.openInApp != "ask") {
            if (fb != null && fb.startsWith("https://") && t != null) loadIn(t, fb)
            return
        }
        val what = i.`package` ?: i.scheme ?: "aplikasi lain"
        MaterialAlertDialogBuilder(dlgCtx()).setTitle("Buka di aplikasi?")
            .setMessage("Situs ingin membuka $what.")
            .setPositiveButton("Buka") { _, _ ->
                try {
                    startActivity(i)
                } catch (e: Exception) {
                    intentFallback(t, fb)
                }
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun handleCustomScheme(u: Uri) {
        if (Prefs.openInApp != "ask") return
        val sc = u.scheme?.lowercase() ?: return
        if (sc in setOf("file", "content", "javascript", "data", "about", "blob", "view-source", "ftp")) return
        MaterialAlertDialogBuilder(dlgCtx()).setTitle("Buka di aplikasi?")
            .setMessage("Situs ingin membuka aplikasi untuk $sc://")
            .setPositiveButton("Buka") { _, _ ->
                try {
                    startActivity(
                        Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    msg("Aplikasi tidak ditemukan")
                }
            }
            .setNegativeButton("Batal", null).show()
    }

    // ---------------------------------------------------------------- WebView

    @SuppressLint("SetJavaScriptEnabled")
    private fun newWebView(priv: Boolean = false): WebView {
        val w = AppWebView(this)
        if (priv) {
            w.profile = Incognito.attach(w)
            w.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        w.keepVisible = Prefs.bgMedia
        w.addJavascriptInterface(PageBridge(w), AdBlocker.bridgeName)
        val s = w.settings
        s.javaScriptEnabled = SiteSettings.get("", "js") == "on"
        s.domStorageEnabled = true
        s.allowFileAccess = false
        s.allowContentAccess = false
        s.setGeolocationEnabled(true)
        s.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        s.javaScriptCanOpenWindowsAutomatically = false
        s.setSupportMultipleWindows(true)
        s.userAgentString = ua(SiteSettings.get("", "desktop") == "on")
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
        s.setSupportZoom(true)
        s.builtInZoomControls = true
        s.displayZoomControls = false
        s.mediaPlaybackRequiresUserGesture = SiteSettings.get("", "autoplay") != "allow"
        tuneWeb(w)
        w.webViewClient = client
        w.webChromeClient = chrome
        w.setFindListener { active, total, done ->
            if (done && isCur(tabOf(w))) {
                tvFindCount.text = if (total == 0) "0/0" else "${active + 1}/$total"
                if (total > 0) centerFindMatch(w, etFind.text.toString(), active, total)
            }
        }
        w.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
            if (!Prefs.hideToolbarScroll || !isCur(tabOf(w)) || etUrl.hasFocus() || picking || findBar.visibility == View.VISIBLE) {
                return@setOnScrollChangeListener
            }
            if (scrollY <= 0) {
                scrollAccum = 0
                setTopBarHidden(false)
                return@setOnScrollChangeListener
            }
            val dy = scrollY - oldScrollY
            if ((dy > 0 && scrollAccum < 0) || (dy < 0 && scrollAccum > 0)) scrollAccum = 0
            scrollAccum += dy
            if (scrollAccum > dp(28) && scrollY > topBar.height) {
                scrollAccum = 0
                setTopBarHidden(true)
            } else if (scrollAccum < -dp(20)) {
                scrollAccum = 0
                setTopBarHidden(false)
            }
        }
        w.setDownloadListener { url, _, cd, mime, _ ->
            if (url.substringBefore(':') in PAGE_SCHEMES) grabDownload(w, url, mime)
            else startDownload(url, tabOf(w)?.url, android.webkit.URLUtil.guessFileName(url, cd, mime), mime, profileOf(tabOf(w)))
        }
        w.setOnLongClickListener { v ->
            val r = (v as WebView).hitTestResult
            val extra = r.extra
            val kind = r.type
            if (kind == WebView.HitTestResult.SRC_ANCHOR_TYPE || kind == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                val reply = Handler(Looper.getMainLooper()) { message ->
                    val href = message.data.getString("url")
                    val title = message.data.getString("title")?.trim()?.ifEmpty { null }
                    if (href != null && (href.startsWith("https://") || href.startsWith("http://"))) {
                        if (title != null || SiteSettings.get(hostOf(v.url.orEmpty()), "js") != "on") {
                            showLinkMenu(href, title)
                        } else {
                            v.evaluateJavascript("window.__brLT||''") { res ->
                                showLinkMenu(href, jsString(res)?.trim()?.ifEmpty { null })
                            }
                        }
                    }
                    true
                }
                v.requestFocusNodeHref(reply.obtainMessage())
                true
            } else if (extra != null && extra.startsWith("https://") && kind == WebView.HitTestResult.IMAGE_TYPE) {
                showLinkMenu(extra, null)
                true
            } else false
        }
        return w
    }

    private fun privJs(): String = privacyJs ?: Privacy.script(this).also { privacyJs = it }

    private fun blocked() = WebResourceResponse(
        "text/plain", "utf-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0))
    )

    private fun injectCosmetic(v: WebView) {
        val t = tabOf(v) ?: return
        if (t.level <= 0 || t.host.isEmpty()) return
        v.evaluateJavascript("!!document.getElementById('__br_css')") { r ->
            if (r != "true") {
                val js = AdBlocker.cosmeticScript(t.host, t.level)
                if (js != null) v.evaluateJavascript(js, null)
            }
        }
    }

    private fun countCosmetic(v: WebView, done: () -> Unit = {}) {
        val t = tabOf(v)
        if (t == null || t.level <= 0) {
            done()
            return
        }
        v.evaluateJavascript(COUNT_JS) { r ->
            val n = r?.toIntOrNull() ?: 0
            if (n > 0) {
                t.hidden.addAndGet(n)
                if (!t.priv) Stats.onCosmetic(n)
            }
            done()
        }
    }

    private fun passed(t: Tab?, u: Uri): Boolean =
        t != null && u.host?.lowercase()?.let { it in t.allowed } == true

    /** Izinkan host di tab ini saja lalu buka. */
    private fun openBlocked(t: Tab?, u: Uri) {
        val host = u.host?.lowercase() ?: return
        val target = if (t != null && tabs.contains(t)) t.also { select(it) } else addTab(null, false, t?.priv == true)
        target.allowed.add(host)
        loadIn(target, u.toString())
    }

    private fun blockMainFrame(v: WebView, t: Tab?, u: Uri, fromIntercept: Boolean) {
        val host = u.host ?: u.toString()
        t?.blocked?.incrementAndGet()
        if (t?.priv != true) Stats.onBlocked()
        if (isCur(t)) updateBlocked()
        Snackbar.make(root, "Diblokir: $host", Snackbar.LENGTH_LONG)
            .setAction("Buka") { openBlocked(t, u) }
            .show()
        if (t != null && t.fromPopup && !v.canGoBack() && tabs.size > 1) {
            closeTab(t)
        } else if (fromIntercept) {
            if (v.canGoBack()) {
                step(v, -1)
            } else if (t != null && t.fromStart) {
                t.url = ""
                showStart(t)
            } else if (t == null || t.url.isEmpty() || hostOf(t.url) == u.host) {
                showError(v, u.toString(), "Situs ini diblokir oleh filter.")
            }
        }
    }

    /** Buka tautan hasil pencarian di tab baru bila pengaturannya aktif. */
    private fun openResult(v: WebView, r: WebResourceRequest, url: String): Boolean {
        val t = tabOf(v) ?: return false
        if (!Prefs.searchNewTab || !r.hasGesture() || r.isRedirect || !Search.isResult(v.url, Uri.parse(url))) return false
        handler.post {
            val n = addTab(null, false, t.priv, t)
            n.opener = t
            n.desk = t.desk
            loadIn(n, url)
        }
        return true
    }

    private val client = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
            val u = r.url
            val main = r.isForMainFrame
            val t = tabOf(v)
            when (u.scheme?.lowercase()) {
                "https" -> {
                    if (main) {
                        val h = u.host ?: ""
                        if (!passed(t, u) && AdBlocker.block(u, t?.host ?: "", AdBlocker.levelFor(h), isMainFrame = true, headers = r.requestHeaders)) {
                            blockMainFrame(v, t, u, false)
                            return true
                        }
                        val s = u.toString()
                        if (r.hasGesture() && Media.isMedia(s)) {
                            startDownload(s, t?.url, null, null, profileOf(t))
                            return true
                        }
                        val c = Privacy.cleanUrl(s)
                        if (r.hasGesture() && Prefs.openInApp == "ask") {
                            val app = appHandler(u)
                            if (app != null) {
                                askOpenApp(Uri.parse(c), app) {
                                    if (!openResult(v, r, c) && t != null) loadIn(t, c)
                                }
                                return true
                            }
                        }
                        if (openResult(v, r, c)) return true
                        if (c != s) {
                            loadLater(v, c)
                            return true
                        }
                        if (v.settings.userAgentString != uaFor(v, h)) {
                            loadLater(v, s)
                            return true
                        }
                        applyRules(v, h)
                    }
                    return false
                }
                "http" -> {
                    if (main) {
                        val uHttps = u.buildUpon().scheme("https").build()
                        val h = uHttps.host ?: ""
                        if (!passed(t, uHttps) && AdBlocker.block(uHttps, t?.host ?: "", AdBlocker.levelFor(h), isMainFrame = true, headers = r.requestHeaders)) {
                            blockMainFrame(v, t, uHttps, false)
                            return true
                        }
                        val s = uHttps.toString()
                        if (!openResult(v, r, s)) loadLater(v, s)
                    }
                    return true
                }
                "mailto", "tel" -> {
                    if (main && r.hasGesture()) openExternal(u)
                    return true
                }
                "intent" -> {
                    if (main) handleIntentUri(t, u.toString())
                    return true
                }
                else -> {
                    if (main && r.hasGesture()) handleCustomScheme(u)
                    return true
                }
            }
        }

        override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? {
            if (Prefs.waitFilters) AdBlocker.awaitReady(25_000L)
            if (Prefs.dnsEnabled && !proxyReady) return blocked()
            val u = r.url
            if (u.scheme != "https" && u.scheme != "http") return null
            val t = tabOf(v) ?: return null
            val h = r.requestHeaders
            if (Prefs.hideIp) {
                val secDest = h["Sec-Fetch-Dest"] ?: h["sec-fetch-dest"]
                val purpose = h["Purpose"] ?: h["purpose"] ?: h["Sec-Purpose"] ?: h["sec-purpose"]
                if (secDest == "ping" || purpose?.contains("prefetch", true) == true) return blocked()
            }
            val uStr = u.toString()
            if (t.media.size < 400 || ((uStr.contains(".m3u8", true) || uStr.contains(".mpd", true)) && t.media.size < 450)) {
                val range = h["Range"] ?: h["range"]
                val dest = h["Sec-Fetch-Dest"] ?: h["sec-fetch-dest"]
                if (Media.sniff(uStr, range, dest)) t.media.add(uStr)
            }
            if (t.images.size < 300 && Media.sniffImage(u.toString(), r.requestHeaders["Accept"] ?: r.requestHeaders["accept"])) {
                t.images.add(u.toString())
            }
            val hs = if (t.hosts.size < 300 || t.hosts.containsKey(u.host ?: "")) {
                t.hosts.getOrPut(u.host ?: "") { HostStat() }
            } else null
            hs?.n?.incrementAndGet()
            val lvl = if (r.isForMainFrame) AdBlocker.levelFor(u.host ?: "") else t.level
            if (r.isForMainFrame) (v as? AppWebView)?.adLevel = lvl
            if (!passed(t, u) && AdBlocker.block(u, t.host, lvl, isMainFrame = r.isForMainFrame, headers = r.requestHeaders)) {
                t.blocked.incrementAndGet()
                hs?.blocked?.incrementAndGet()
                if (!t.priv) Stats.onBlocked()
                if (r.isForMainFrame) {
                    handler.post { blockMainFrame(v, t, u, true) }
                } else if (isCur(t) && !blockedPosted) {
                    blockedPosted = true
                    handler.postDelayed({
                        blockedPosted = false
                        updateBlocked()
                    }, 400)
                }
                return blocked()
            }
            return null
        }

        override fun onPageStarted(v: WebView, url: String, f: Bitmap?) {
            if (tabOf(v)?.atStart == true) return
            val t = tabOf(v) ?: return
            if (url.startsWith("https://")) {
                if (url != t.url) {
                    t.media.clear()
                    t.images.clear()
                }
                t.blocked.set(0); t.hidden.set(0)
                t.hosts.clear()
                t.url = url
                t.host = hostOf(url)
                t.level = if (t.host.isEmpty()) 0 else AdBlocker.levelFor(t.host)
                (v as? AppWebView)?.adLevel = t.level
                applyRules(v, t.host)
            }
            if (!docStart) v.evaluateJavascript(privJs(), null)
            if (isCur(t)) {
                if (picking) stopPick()
                setTopBarHidden(false)
                scrollAccum = 0
                barStart()
                updateUi()
            }
        }

        override fun onPageCommitVisible(v: WebView, url: String) {
            PageGrab.abort(v)
            injectCosmetic(v)
        }

        override fun onPageFinished(v: WebView, url: String) {
            if (tabOf(v)?.atStart == true) return
            val t = tabOf(v) ?: return
            injectCosmetic(v)
            if (url.startsWith("https://")) {
                t.fromPopup = false
                t.title = v.title ?: ""
                if (!t.priv) Store.history.add(t.title.ifBlank { url }, url)
                handler.postDelayed({ injectCosmetic(v) }, 1000L)
                for (wait in longArrayOf(600L, 3000L)) handler.postDelayed({ countCosmetic(v) }, wait)
            }
            if (isCur(t)) {
                barFinish()
                updateUi()
            }
        }

        override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) {
            if (r.isForMainFrame) showError(v, r.url.toString(), e.description.toString())
        }

        override fun onReceivedSslError(v: WebView, h: SslErrorHandler, e: SslError) {
            h.cancel()
        }

        override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean {
            val t = tabOf(v) ?: return true
            handler.post {
                val u = t.url
                stopSlide()
                val wasCur = isCur(t)
                (t.web.parent as? ViewGroup)?.removeView(t.web)
                t.web.destroy()
                t.web = newWebView(t.priv)
                if (wasCur) select(t)
                if (u.startsWith("https://")) loadIn(t, u) else showStart(t)
            }
            return true
        }
    }

    private val chrome = object : WebChromeClient() {
        override fun onProgressChanged(v: WebView, p: Int) {
            if (isCur(tabOf(v))) {
                if (p < 100) barProgress(p) else barFinish()
            }
        }

        override fun onReceivedTitle(v: WebView, title: String?) {
            tabOf(v)?.title = title ?: ""
        }

        override fun onReceivedIcon(view: WebView, icon: Bitmap) {
            val t = tabOf(view) ?: return
            t.favicon = icon
            if (!t.priv && t.host.isNotEmpty()) Favicons.save(this@MainActivity, t.host, icon)
        }

        override fun onCreateWindow(v: WebView, isDialog: Boolean, isUserGesture: Boolean, m: Message?): Boolean {
            if (m == null) return false
            val src = tabOf(v)
            val host = src?.host ?: ""
            if (SiteSettings.get(host, "popup") == "block" && !isUserGesture) return false
            val t = addTab(null, false, src?.priv == true, src)
            t.fromPopup = true
            t.opener = src
            t.desk = src?.desk
            applySite(t.web, "")
            val tr = m.obj as WebView.WebViewTransport
            tr.webView = t.web
            m.sendToTarget()
            return true
        }

        override fun onPermissionRequest(r: PermissionRequest) {
            val host = r.origin?.host ?: ""
            val cam = PermissionRequest.RESOURCE_VIDEO_CAPTURE in r.resources
            val mic = PermissionRequest.RESOURCE_AUDIO_CAPTURE in r.resources
            if (!cam && !mic) {
                r.deny()
                return
            }
            val priv = cur.priv || tabs.any { it.priv && it.host == host }
            // Mode samaran selalu meminta konfirmasi izin.
            fun state(name: String) = SiteSettings.get(host, name).let { if (priv && it == "allow") "ask" else it }
            val cs = if (cam) state("cam") else "allow"
            val ms = if (mic) state("mic") else "allow"
            when {
                cs == "block" || ms == "block" -> r.deny()
                cs == "allow" && ms == "allow" -> grantWeb(r, cam, mic)
                else -> {
                    val what = if (cam && mic) "kamera dan mikrofon" else if (cam) "kamera" else "mikrofon"
                    askPermission(host, what) { ok ->
                        if (cam && !priv) SiteSettings.set(host, "cam", if (ok) "allow" else "block")
                        if (mic && !priv) SiteSettings.set(host, "mic", if (ok) "allow" else "block")
                        if (ok) grantWeb(r, cam, mic) else r.deny()
                    }
                }
            }
        }

        override fun onGeolocationPermissionsShowPrompt(o: String, cb: GeolocationPermissions.Callback) {
            val host = hostOf(o)
            val priv = cur.priv || tabs.any { it.priv && it.host == host }
            val saved = SiteSettings.get(host, "geo")
            when (if (priv && saved == "allow") "ask" else saved) {
                "block" -> cb.invoke(o, false, false)
                "allow" -> grantGeo(o, cb)
                else -> askPermission(host, "lokasi Anda") { ok ->
                    if (!priv) SiteSettings.set(host, "geo", if (ok) "allow" else "block")
                    if (ok) grantGeo(o, cb) else cb.invoke(o, false, false)
                }
            }
        }

        override fun onShowFileChooser(
            v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams
        ): Boolean {
            fileCb?.onReceiveValue(null)
            fileCb = cb
            return try {
                fileLauncher.launch(p.createIntent())
                true
            } catch (e: Exception) {
                fileCb = null
                false
            }
        }

        override fun onJsAlert(v: WebView, url: String, message: String, r: JsResult): Boolean {
            MaterialAlertDialogBuilder(dlgCtx()).setMessage(message)
                .setPositiveButton(android.R.string.ok) { _, _ -> r.confirm() }
                .setOnCancelListener { r.cancel() }.show()
            return true
        }

        override fun onJsConfirm(v: WebView, url: String, message: String, r: JsResult): Boolean {
            MaterialAlertDialogBuilder(dlgCtx()).setMessage(message)
                .setPositiveButton(android.R.string.ok) { _, _ -> r.confirm() }
                .setNegativeButton(android.R.string.cancel) { _, _ -> r.cancel() }
                .setOnCancelListener { r.cancel() }.show()
            return true
        }

        override fun onShowCustomView(view: View, cb: CustomViewCallback) {
            if (customView != null) {
                cb.onCustomViewHidden()
                return
            }
            customView = view
            customCb = cb
            (window.decorView as FrameLayout).addView(view, FrameLayout.LayoutParams(-1, -1))
            val c = WindowInsetsControllerCompat(window, window.decorView)
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            c.hide(WindowInsetsCompat.Type.systemBars())
            fsOrientation()
        }

        override fun onHideCustomView() {
            val v = customView ?: return
            (window.decorView as FrameLayout).removeView(v)
            customView = null
            customCb?.onCustomViewHidden()
            customCb = null
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            restoreSystemBars()
            handler.postDelayed({ if (!isFinishing && customView == null) restoreSystemBars() }, 150)
            handler.postDelayed({ if (!isFinishing && customView == null) restoreSystemBars() }, 400)
        }
    }

    /** Video lebar memutar layar ke landscape. Video tegak tetap di orientasi sekarang. */
    private fun fsOrientation() {
        if (tabs.isEmpty()) return
        cur.web.evaluateJavascript("window.__brDims?window.__brDims():''") { r ->
            if (customView == null) return@evaluateJavascript
            val p = (r ?: "").trim('"').split(',')
            val w = p.getOrNull(0)?.toIntOrNull()
            val h = p.getOrNull(1)?.toIntOrNull()
            val portrait = w != null && h != null && h > w
            requestedOrientation = if (portrait) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    // ---------------------------------------------------------------- izin situs

    private fun has(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun askPermission(host: String, what: String, result: (Boolean) -> Unit) {
        MaterialAlertDialogBuilder(dlgCtx()).setTitle(host.ifEmpty { "Situs" })
            .setMessage("Situs ini ingin menggunakan $what.")
            .setCancelable(false)
            .setPositiveButton("Izinkan") { _, _ -> result(true) }
            .setNegativeButton("Blokir") { _, _ -> result(false) }
            .show()
    }

    private fun grantWeb(r: PermissionRequest, cam: Boolean, mic: Boolean) {
        val need = ArrayList<String>()
        if (cam && !has(Manifest.permission.CAMERA)) need.add(Manifest.permission.CAMERA)
        if (mic && !has(Manifest.permission.RECORD_AUDIO)) need.add(Manifest.permission.RECORD_AUDIO)
        val finish = {
            val g = ArrayList<String>()
            if (cam && has(Manifest.permission.CAMERA)) g.add(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
            if (mic && has(Manifest.permission.RECORD_AUDIO)) g.add(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
            if (g.isEmpty()) r.deny() else r.grant(g.toTypedArray())
        }
        if (need.isEmpty()) finish()
        else {
            permCb = { finish() }
            permLauncher.launch(need.toTypedArray())
        }
    }

    private fun grantGeo(o: String, cb: GeolocationPermissions.Callback) {
        if (has(Manifest.permission.ACCESS_FINE_LOCATION) || has(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            cb.invoke(o, true, false)
            return
        }
        permCb = { m -> cb.invoke(o, m.values.any { it }, false) }
        permLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    // ---------------------------------------------------------------- unduhan

    private fun startDownload(
        url: String, page: String?, hint: String?, mime: String?, priv: String? = profileOf(cur)
    ) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            msg("Tautan ini tidak bisa diunduh")
            return
        }
        val u = Privacy.https(url)
        if (Prefs.extDownload && priv == null && !cur.priv && externalDownload(u, page, hint, mime)) return
        builtinDownload(u, page, hint, mime, priv)
    }

    private fun builtinDownload(u: String, page: String?, hint: String?, mime: String?, priv: String?) {
        if (Prefs.confirmDownload) askDownload(u, page, hint, mime, priv) else startDownloadNow(u, page, hint, mime, null, priv)
    }

    private fun externalDownload(u: String, page: String?, hint: String?, mime: String?): Boolean {
        val apps = ExtDl.apps(this)
        if (apps.isEmpty()) return false
        val send = { component: String ->
            if (!ExtDl.open(this, u, component)) {
                msg("Aplikasi tidak bisa dibuka")
            }
        }
        val saved = apps.firstOrNull { it.second == Prefs.extDownloadApp }
        if (saved != null) {
            send(saved.second)
            return true
        }
        val names = (listOf("Browserin (bawaan)") + apps.map { it.first }).toTypedArray()
        MaterialAlertDialogBuilder(dlgCtx()).setTitle("Unduh dengan")
            .setItems(names) { _, i ->
                if (i == 0) builtinDownload(u, page, hint, mime, null) else send(apps[i - 1].second)
            }
            .show()
        return true
    }

    private fun startDownloadNow(u: String, page: String?, hint: String?, mime: String?, name: String?, priv: String?) {
        Downloads.start(this, u, page, hint, mime, name, priv)
    }

    private fun guessName(u: String, hint: String?): String =
        hint?.trim()?.takeIf { it.isNotEmpty() }
            ?: Uri.decode(u.substringBefore('?').substringBefore('#').substringAfterLast('/')).ifBlank { "unduhan" }

    private fun askDownload(u: String, page: String?, hint: String?, mime: String?, priv: String?) {
        val guess = guessName(u, hint)
        confirmName(guess, hostOf(u), {}) {
            startDownloadNow(u, page, hint, mime, it.takeIf { n -> n != guess }, priv)
        }
    }

    /** Jendela konfirmasi unduhan dengan nama berkas yang bisa diubah. */
    private fun confirmName(guess: String, from: String, cancel: () -> Unit, ok: (String) -> Unit) {
        val ctx = dlgCtx()
        val et = EditText(ctx)
        et.setText(guess)
        et.setSingleLine()
        et.setSelectAllOnFocus(true)
        MaterialAlertDialogBuilder(ctx).setTitle("Unduh berkas?")
            .setView(Ui.fields(ctx, from, et))
            .setPositiveButton("Unduh") { _, _ -> ok(et.text.toString().trim().ifEmpty { guess }) }
            .setNegativeButton("Batal") { _, _ -> cancel() }
            .setOnCancelListener { cancel() }
            .show()
    }

    /** Unduh berkas blob:, data:, atau filesystem: milik halaman. Nama fixed melewati konfirmasi. */
    private fun grabDownload(web: WebView, url: String, mime: String?, fixed: String? = null) {
        val tab = tabOf(web)
        val priv = profileOf(tab)
        val from = hostOf(tab?.url.orEmpty())

        fun offer(name: String, type: String, size: Long, cancel: () -> Unit, send: (PageFile) -> Unit) {
            val kind = type.ifEmpty { mime.orEmpty() }.ifEmpty { "application/octet-stream" }
            val guess = Downloads.cleanName(name.ifBlank {
                "unduhan." + (android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(kind) ?: "bin")
            })
            fun start(n: String) {
                try {
                    send(PageFile(this, Downloads.cleanName(n), kind, size, priv))
                } catch (e: Exception) {
                    cancel()
                    msg("Gagal membuat berkas")
                }
            }
            if (fixed != null || !Prefs.confirmDownload) start(guess) else confirmName(guess, from, cancel, ::start)
        }

        if (url.startsWith("data:")) {
            val type = url.substring(5, url.indexOf(',').coerceAtLeast(5)).substringBefore(';')
            web.evaluateJavascript("window.__brName?__brName(${JSONObject.quote(PageGrab.key(url))}):''") { r ->
                offer(fixed ?: jsString(r).orEmpty(), type, -1L, {}) { file ->
                    Net.io.execute { PageGrab.copyData(url, file) }
                }
            }
        } else {
            PageGrab.request(web, url, { if (!isDestroyed) msg("Gagal membaca berkas dari halaman") }) { id, name, type, size ->
                offer(fixed ?: name, type, size, { PageGrab.cancel(id) }) { PageGrab.send(id, it) }
            }
        }
    }

    private fun openBackground(url: String, priv: Boolean, desk: Boolean?, after: Tab? = null) {
        val t = Tab(newWebView(priv), priv)
        t.desk = desk
        val idx = if (after != null) tabs.indexOf(after) else -1
        if (idx >= 0) tabs.add(idx + 1, t) else tabs.add(t)
        loadIn(t, Privacy.cleanUrl(url))
        updateUi()
        msg("Dibuka di latar belakang")
    }

    private fun showLinkMenu(url: String, linkText: String? = null) {
        val items = ArrayList<Pair<String, () -> Unit>>()
        items.add("Buka di tab baru" to {
            val desk = cur.desk
            val t = addTab(null, false, cur.priv, cur)
            t.desk = desk
            loadIn(t, Privacy.cleanUrl(url))
        })
        items.add("Buka di latar belakang" to { openBackground(url, cur.priv, cur.desk, cur) })
        if (!cur.priv && Incognito.supported) items.add("Buka di tab samaran" to { addPrivateTab(Privacy.cleanUrl(url)) })
        items.add("Unduh" to { startDownload(url, cur.url, null, null) })
        items.add("Salin tautan" to {
            copyText("url", url)
            msg("Tautan disalin")
        })
        if (!linkText.isNullOrBlank()) {
            items.add("Salin teks tautan" to {
                copyText("text", linkText)
                msg("Teks tautan disalin")
            })
        }
        MaterialAlertDialogBuilder(dlgCtx()).setItems(items.map { it.first }.toTypedArray()) { _, i ->
            items[i].second()
        }.show()
    }

    private fun showMedia() {
        val t = cur
        if (!t.url.startsWith("https://")) {
            msg("Buka halaman web dulu")
            return
        }
        val panel = MediaPanel(t)
        panel.show()
        val collect = collect@{ r: String? ->
            if (panel.closed) return@collect
            val cand = LinkedHashMap<String, Pair<Char, Boolean>>()
            try {
                val raw = JSONTokener(r).nextValue() as? String
                if (raw != null) {
                    val a = JSONArray(raw)
                    for (i in 0 until a.length()) {
                        val e = a.getJSONArray(i)
                        cand[e.getString(0)] = (e.optString(1, "?").firstOrNull() ?: '?') to (e.optInt(2) == 1)
                    }
                }
            } catch (e: Exception) {
            }
            synchronized(t.media) { for (u in t.media) if (u !in cand) cand[u] = '?' to false }
            synchronized(t.images) { for (u in t.images) if (u !in cand) cand[u] = 'i' to false }
            if (cand.isEmpty()) {
                panel.done(emptyList(), 0)
                return@collect
            }
            if (cand.keys.any { it.startsWith("blob:") }) {
                handler.postDelayed({
                    if (!panel.closed && tabs.contains(t)) {
                        t.web.evaluateJavascript("JSON.stringify(window.__brB||{})") { rr ->
                            val info = try {
                                JSONObject(JSONTokener(rr).nextValue() as? String ?: "{}")
                            } catch (e: Exception) {
                                JSONObject()
                            }
                            scanMedia(t, cand, info, panel)
                        }
                    }
                }, 700)
            } else {
                scanMedia(t, cand, JSONObject(), panel)
            }
        }
        if (SiteSettings.get(t.host, "js") == "on") t.web.evaluateJavascript(ASSET_JS) { collect(it) }
        else collect(null)
    }

    private fun scanMedia(t: Tab, cand: Map<String, Pair<Char, Boolean>>, blobs: JSONObject, panel: MediaPanel) {
        val referer = Privacy.referer(t.url)
        val ua = Privacy.userAgent(this)
        val jar = Incognito.jar(profileOf(t))
        Net.io.execute {
            val found = ArrayList<Media.Info>()
            var blobStreams = 0

            // Proses media data: dan blob: dari memori halaman.
            var seq = 1
            for ((u, kv) in cand) {
                if (u.startsWith("data:")) {
                    val head = u.substringBefore(',')
                    val mime = head.removePrefix("data:").substringBefore(';').ifEmpty { "application/octet-stream" }
                    val ext = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
                    val size = ((u.length - head.length - 1) * 3L / 4L)
                    val k = when {
                        mime.startsWith("image/") -> 'i'
                        mime.startsWith("audio/") -> 'a'
                        mime.startsWith("video/") -> 'v'
                        else -> kv.first
                    }
                    if (k != '?' && size > 0) {
                        val m = Media.Info(u, "media-${seq++}.$ext", mime, size, false, k)
                        m.visible = kv.second
                        found.add(m)
                    }
                } else if (u.startsWith("blob:")) {
                    val bi = blobs.optJSONObject(u)
                    if (bi == null || bi.optLong("s", -1) <= 0) {
                        if (kv.first == 'v') blobStreams++
                        continue
                    }
                    val mime = bi.optString("t").ifEmpty { "application/octet-stream" }
                    val ext = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
                    val k = when {
                        mime.startsWith("image/") -> 'i'
                        mime.startsWith("audio/") -> 'a'
                        mime.startsWith("video/") -> 'v'
                        else -> kv.first
                    }
                    if (k != '?') {
                        val m = Media.Info(u, "media-${seq++}.$ext", mime, bi.optLong("s"), false, k)
                        m.visible = kv.second
                        found.add(m)
                    }
                }
            }

            val http = cand.entries.filter { it.key.startsWith("https://") }
                .sortedWith(
                    compareByDescending<Map.Entry<String, Pair<Char, Boolean>>> {
                        it.value.first == 'v' || it.value.first == 'a' || it.key in t.media
                    }.thenByDescending { it.value.second }
                ).take(200)
            val pool = java.util.concurrent.Executors.newFixedThreadPool(maxOf(2, Prefs.cpuCores))
            val futures = http.map { e ->
                pool.submit(java.util.concurrent.Callable {
                    Media.probe(e.key, referer, ua, jar)?.also { it.visible = e.value.second }
                })
            }
            val deadline = System.currentTimeMillis() + 22_000L
            for ((index, f) in futures.withIndex()) {
                if (panel.closed) break
                runOnUiThread { panel.progress(index, futures.size) }
                try {
                    val wait = maxOf(1L, deadline - System.currentTimeMillis())
                    f.get(wait, java.util.concurrent.TimeUnit.MILLISECONDS)?.let { m ->
                        // Lewati gambar kecil yang tidak terlihat.
                        if (!(m.kind == 'i' && !m.visible && m.size in 0..3000)) found.add(m)
                    }
                } catch (e: Exception) {
                }
            }
            pool.shutdownNow()
            runOnUiThread { if (!isFinishing) panel.done(found, blobStreams) }
        }
    }

    private class MediaVH(v: View) : RecyclerView.ViewHolder(v) {
        val thumb: ImageView = v.findViewById(R.id.mdThumb)
        val name: TextView = v.findViewById(R.id.mdName)
        val info: TextView = v.findViewById(R.id.mdInfo)
        val check: CheckBox = v.findViewById(R.id.mdCheck)
    }

    private val thumbCache = android.util.LruCache<String, Bitmap>(80)

    private fun loadThumb(m: Media.Info, iv: ImageView, page: String, profile: String?) {
        val cached = thumbCache.get(m.url)
        if (cached != null) {
            iv.setPadding(0, 0, 0, 0)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.setImageBitmap(cached)
            return
        }
        val ua = Privacy.userAgent(this)
        val referer = Privacy.referer(page)
        Net.io.execute {
            try {
                val bytes: ByteArray? = if (m.url.startsWith("data:")) {
                    android.util.Base64.decode(m.url.substringAfter(','), android.util.Base64.DEFAULT)
                } else if (m.url.startsWith("https://")) {
                    val c = Net.client.newBuilder().cookieJar(Incognito.jar(profile))
                        .callTimeout(10, java.util.concurrent.TimeUnit.SECONDS).build()
                    val b = Request.Builder().url(m.url).header("User-Agent", ua)
                    if (!referer.isNullOrBlank()) b.header("Referer", referer)
                    c.newCall(b.build()).execute().use { r ->
                        val body = r.body
                        if (!r.isSuccessful || body == null) null
                        else {
                            val out = java.io.ByteArrayOutputStream()
                            val buf = ByteArray(16384)
                            body.byteStream().use { input ->
                                while (out.size() < 4_000_000) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                }
                            }
                            out.toByteArray()
                        }
                    }
                } else null
                if (bytes != null) {
                    val bounds = BitmapFactory.Options()
                    bounds.inJustDecodeBounds = true
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 240) sample *= 2
                    val opt = BitmapFactory.Options()
                    opt.inSampleSize = sample
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opt)
                    if (bmp != null) {
                        thumbCache.put(m.url, bmp)
                        runOnUiThread {
                            if (iv.tag == m.url) {
                                iv.setPadding(0, 0, 0, 0)
                                iv.scaleType = ImageView.ScaleType.CENTER_CROP
                                iv.setImageBitmap(bmp)
                            }
                        }
                    }
                }
            } catch (e: Throwable) {
            }
        }
    }

    private fun formatOf(m: Media.Info): String {
        val sub = m.mime.substringAfter('/').substringBefore(';').substringBefore('+').removePrefix("x-").uppercase()
        return when {
            sub == "MPEGURL" || m.name.endsWith(".m3u8", true) -> "M3U8"
            sub == "MP2T" || m.name.endsWith(".ts", true) -> "TS"
            sub == "OCTET-STREAM" -> m.name.substringAfterLast('.', "lain").uppercase()
            sub == "JPEG" -> "JPG"
            sub == "MPEG" && m.kind == 'a' -> "MP3"
            else -> sub
        }
    }

    private fun kindName(k: Char) = when (k) {
        'v' -> "Video"
        'a' -> "Audio"
        else -> "Gambar"
    }

    /** Popup media: langsung tampil, menunjukkan proses, lalu hasil dengan filter dan urutan. */
    private inner class MediaPanel(private val t: Tab) {
        @Volatile
        var closed = false

        private val mCtx = dlgCtx()
        private val view = LayoutInflater.from(mCtx).inflate(R.layout.dialog_media, null)
        private val dialog = MaterialAlertDialogBuilder(mCtx).setView(view).create()
        private val sub = view.findViewById<TextView>(R.id.tvMediaSub)
        private val bar = view.findViewById<LinearProgressIndicator>(R.id.pbMedia)
        private val tools = view.findViewById<View>(R.id.rowMediaTools)
        private val btnFormat = view.findViewById<MaterialButton>(R.id.btnMediaFormat)
        private val btnSort = view.findViewById<MaterialButton>(R.id.btnMediaSort)
        private val cb = view.findViewById<CheckBox>(R.id.cbVisible)
        private val empty = view.findViewById<TextView>(R.id.tvMediaEmpty)
        private val btnAll = view.findViewById<View>(R.id.btnMediaAll)
        private val btnGo = view.findViewById<View>(R.id.btnMediaGo)

        private var files: List<Media.Info> = emptyList()
        private var shown: List<Media.Info> = emptyList()
        private val checked = HashSet<String>()
        private var kindFilter: Char? = null
        private var formatFilter: String? = null
        private var sort = 2
        private val sorts = listOf("Nama A-Z", "Nama Z-A", "Terbesar", "Terkecil")

        private val adapter: RecyclerView.Adapter<MediaVH> = object : RecyclerView.Adapter<MediaVH>() {
            override fun onCreateViewHolder(p: ViewGroup, vt: Int) =
                MediaVH(LayoutInflater.from(p.context).inflate(R.layout.item_media, p, false))

            override fun getItemCount() = shown.size

            override fun onBindViewHolder(h: MediaVH, i: Int) {
                val m = shown[i]
                h.name.text = m.name
                val info = StringBuilder(kindName(m.kind)).append(", ").append(formatOf(m))
                if (m.size >= 0) info.append(", ").append(Fmt.size(m.size))
                if (m.visible) info.append(", terlihat")
                h.info.text = info.toString()
                h.check.isChecked = m.url in checked
                h.itemView.setOnClickListener {
                    if (!checked.add(m.url)) checked.remove(m.url)
                    h.check.isChecked = m.url in checked
                    count()
                }
                h.thumb.tag = m.url
                h.thumb.setImageResource(R.drawable.ic_media)
                h.thumb.setPadding(dp(14), dp(14), dp(14), dp(14))
                h.thumb.scaleType = ImageView.ScaleType.CENTER_INSIDE
                h.thumb.contentDescription = "Buka di tab"
                h.thumb.setOnClickListener {
                    dialog.dismiss()
                    openMedia(t, m)
                }
                if (m.kind == 'i') loadThumb(m, h.thumb, t.url, profileOf(t))
            }
        }

        fun show() {
            val rv = view.findViewById<RecyclerView>(R.id.rvMedia)
            rv.layoutManager = LinearLayoutManager(this@MainActivity)
            rv.adapter = adapter
            sub.text = "Mencari media di halaman..."
            cb.visibility = View.GONE
            btnAll.isEnabled = false
            btnGo.isEnabled = false
            cb.setOnCheckedChangeListener { _, _ -> refresh() }
            btnAll.setOnClickListener {
                for (m in shown) checked.add(m.url)
                refresh()
            }
            btnFormat.setOnClickListener { pickFormat() }
            btnSort.setOnClickListener { pickSort() }
            view.findViewById<View>(R.id.btnMediaCancel).setOnClickListener { dialog.dismiss() }
            btnGo.setOnClickListener { download() }
            dialog.setOnDismissListener { closed = true }
            dialog.show()
            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.heightPixels * 0.82f).toInt()
            )
        }

        fun progress(n: Int, total: Int) {
            if (closed || total <= 0) return
            if (bar.isIndeterminate) {
                bar.visibility = View.INVISIBLE
                bar.isIndeterminate = false
                bar.visibility = View.VISIBLE
            }
            bar.setProgressCompat(n * 100 / total, true)
            sub.text = "Memeriksa ${n + 1} dari $total"
        }

        fun done(all: List<Media.Info>, blobStreams: Int) {
            if (closed) return
            val seen = HashSet<String>()
            files = all.filter {
                seen.add(if (it.url.startsWith("https://") && !it.stream && it.size > 0) it.name + "|" + it.size else it.url.take(300))
            }.sortedWith(
                compareBy<Media.Info> { it.kind == 'i' }
                    .thenByDescending { it.stream }
                    .thenByDescending { it.visible }
            )
            bar.visibility = View.GONE
            if (files.isEmpty()) {
                sub.text = "0 berkas"
                empty.text = if (blobStreams > 0) {
                    "Video di halaman ini memakai aliran terenkripsi dan tidak bisa diunduh langsung."
                } else {
                    "Media tidak ditemukan di halaman ini"
                }
                empty.visibility = View.VISIBLE
                return
            }
            tools.visibility = View.VISIBLE
            if (files.any { it.visible }) cb.visibility = View.VISIBLE
            btnAll.isEnabled = true
            btnGo.isEnabled = true
            refresh()
        }

        private fun count() {
            sub.text = "${shown.size} berkas, ${checked.size} dipilih"
        }

        private fun refresh() {
            var list = files.filter {
                (!cb.isChecked || it.visible) && (kindFilter == null || it.kind == kindFilter) &&
                    (formatFilter == null || formatOf(it) == formatFilter)
            }
            list = when (sort) {
                0 -> list.sortedBy { it.name.lowercase() }
                1 -> list.sortedByDescending { it.name.lowercase() }
                2 -> list.sortedByDescending { it.size }
                // ukuran yang tidak diketahui ditaruh paling bawah
                else -> list.sortedBy { if (it.size < 0) Long.MAX_VALUE else it.size }
            }
            shown = list
            val kind = kindFilter
            btnFormat.text = "Format: " + (formatFilter ?: if (kind != null) kindName(kind) else "Semua")
            btnSort.text = "Urut: " + sorts[sort]
            empty.text = "Tidak ada media yang cocok"
            empty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
            count()
            adapter.notifyDataSetChanged()
        }

        private fun pickFormat() {
            val choices = ArrayList<Triple<String, Char?, String?>>()
            choices.add(Triple("Semua", null, null))
            for ((kind, ofKind) in files.groupBy { it.kind }) {
                choices.add(Triple("${kindName(kind)} (${ofKind.size})", kind, null))
            }
            for ((format, list) in files.groupBy { formatOf(it) }.toSortedMap()) {
                choices.add(Triple("$format (${list.size})", null, format))
            }
            val pm = PopupMenu(mCtx, btnFormat)
            choices.forEachIndexed { i, c -> pm.menu.add(0, i, i, c.first) }
            pm.setOnMenuItemClickListener {
                kindFilter = choices[it.itemId].second
                formatFilter = choices[it.itemId].third
                refresh()
                true
            }
            pm.show()
        }

        private fun pickSort() {
            val pm = PopupMenu(mCtx, btnSort)
            sorts.forEachIndexed { i, s -> pm.menu.add(0, i, i, s) }
            pm.setOnMenuItemClickListener {
                sort = it.itemId
                refresh()
                true
            }
            pm.show()
        }

        private fun download() {
            val chosen = files.filter { it.url in checked }
            if (chosen.isEmpty()) {
                msg("Tidak ada yang dipilih")
                return
            }
            dialog.dismiss()
            val priv = profileOf(t)
            val web = chosen.filter { it.url.startsWith("https://") }
            val local = chosen.filter { !it.url.startsWith("https://") }
            if (web.size == 1 && local.isEmpty()) {
                startDownload(web[0].url, t.url, web[0].name, web[0].mime, priv)
            } else {
                for (m in web) startDownloadNow(m.url, t.url, m.name, m.mime, null, priv)
                for (m in local) grabDownload(t.web, m.url, m.mime, m.name)
            }
        }
    }

    /** Buka satu media di tab baru untuk dilihat atau diputar. */
    private fun openMedia(source: Tab, m: Media.Info) {
        fun newTab() = addTab(null, false, source.priv, source)
        if (m.url.startsWith("https://")) {
            val referer = Privacy.referer(source.url)
            loadIn(newTab(), m.url, if (referer == null) emptyMap() else mapOf("Referer" to referer))
            return
        }
        // data: dipakai langsung, blob: dibaca dari halaman asal.
        Net.io.execute {
            val data = if (m.url.startsWith("data:")) m.url else readBlob(source, m.url)
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                if (data == null) {
                    msg("Media tidak bisa dibuka")
                    return@runOnUiThread
                }
                val src = TextUtils.htmlEncode(data)
                val body = when (m.kind) {
                    'v' -> "<video controls style='max-width:100%' src='$src'></video>"
                    'a' -> "<audio controls style='width:100%' src='$src'></audio>"
                    else -> "<img style='max-width:100%' src='$src'>"
                }
                val tab = newTab()
                tab.localName = m.name
                tab.title = m.name
                tab.web.loadDataWithBaseURL(null, pageHtml(body), "text/html", "UTF-8", null)
                updateUi()
            }
        }
    }

    /** Ambil isi blob: dari halaman sebagai URL data:. */
    private fun readBlob(t: Tab, url: String): String? {
        val q = JSONObject.quote(url)
        val web = t.web
        evalSync(
            web,
            "window.__brD=window.__brD||{};(function(u){fetch(u).then(function(r){return r.blob()}).then(function(b){" +
                "if(b.size>26000000){window.__brD[u]='!big';return}var f=new FileReader();" +
                "f.onload=function(){window.__brD[u]=f.result};f.readAsDataURL(b)})" +
                ".catch(function(){window.__brD[u]='!err'})})($q)"
        )
        var len = 0
        for (i in 0 until 50) {
            len = evalSync(
                web,
                "(window.__brD&&window.__brD[$q])?(window.__brD[$q].charAt(0)==='!'?-1:window.__brD[$q].length):0"
            )?.toIntOrNull() ?: 0
            if (len != 0) break
            Thread.sleep(400)
        }
        if (len <= 0) return null
        val sb = StringBuilder()
        var i = 0
        while (i < len) {
            val part = jsString(evalSync(web, "window.__brD[$q].substr($i,1000000)", 15000)) ?: return null
            sb.append(part)
            i += 1000000
        }
        evalSync(web, "delete window.__brD[$q]")
        return sb.toString()
    }

    /** Evaluasi JavaScript dan tunggu hasilnya. */
    private fun evalSync(w: WebView, js: String, timeoutMs: Long = 8000): String? {
        val latch = java.util.concurrent.CountDownLatch(1)
        var res: String? = null
        runOnUiThread {
            w.evaluateJavascript(js) { r ->
                res = r
                latch.countDown()
            }
        }
        latch.await(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
        return res
    }

    private fun jsString(r: String?): String? {
        if (r == null) return null
        return try {
            JSONTokener(r).nextValue() as? String
        } catch (e: Exception) {
            null
        }
    }

    // ---------------------------------------------------------------- pemilih elemen

    private val pickPoll = object : Runnable {
        override fun run() {
            if (!picking) return
            cur.web.evaluateJavascript("window.__brPick?window.__brPick.get():''") { r ->
                try {
                    val s = JSONTokener(r).nextValue() as? String
                    if (!s.isNullOrEmpty()) {
                        val o = JSONObject(s)
                        val ns = o.getString("s")
                        tvSel.text = "${o.getInt("n")} cocok: $ns"
                        if (ns != pickSel) {
                            pickSel = ns
                            if (previewOn) applyPreview()
                        }
                    }
                } catch (e: Exception) {
                }
            }
            handler.postDelayed(this, 400)
        }
    }

    private fun startPick() {
        if (SiteSettings.get(cur.host, "js") != "on") {
            msg("Aktifkan JavaScript untuk memilih elemen")
            return
        }
        val js = assets.open("picker.js").bufferedReader().use { it.readText() }
        cur.web.evaluateJavascript(js, null)
        picking = true
        pickSel = ""
        previewOn = false
        btnPreview.isChecked = false
        tvSel.text = "Ketuk elemen yang ingin diblokir"
        pickBar.visibility = View.VISIBLE
        handler.postDelayed(pickPoll, 400)
    }

    private fun pickJs(call: String) {
        cur.web.evaluateJavascript("window.__brPick&&window.__brPick.$call", null)
    }

    private fun applyPreview() {
        val arg = if (previewOn && pickSel.isNotBlank()) JSONObject.quote(pickSel) else "null"
        cur.web.evaluateJavascript("window.__brPick&&window.__brPick.preview($arg)", null)
    }

    private fun stopPick() {
        picking = false
        previewOn = false
        btnPreview.isChecked = false
        handler.removeCallbacks(pickPoll)
        pickBar.visibility = View.GONE
        cur.web.evaluateJavascript("window.__brPick&&window.__brPick.stop()", null)
    }

    private fun pickBlock() {
        val sel = pickSel
        if (sel.isBlank()) {
            msg("Pilih elemen dulu")
            return
        }
        val rule = SiteRules.normalize(SiteRules.site(cur.host) + "##" + sel)
        if (rule == null) {
            msg("Pilih elemen dulu")
            return
        }
        MaterialAlertDialogBuilder(this).setTitle("Blokir elemen").setMessage(rule)
            .setPositiveButton("Blokir") { _, _ -> applyRule(rule) }
            .setNegativeButton("Batal", null).show()
    }

    private fun applyRule(rule: String) {
        SiteRules.add(rule)
        stopPick()
        cur.web.evaluateJavascript("var e=document.getElementById('__br_css');if(e)e.remove();", null)
        if (cur.level <= 0) msg("Aturan disimpan. Pemblokiran situs ini sedang mati.")
        else injectCosmetic(cur.web)
    }

    // ---------------------------------------------------------------- saran pencarian

    private var sugPopup: ListPopupWindow? = null
    private var sugCall: Call? = null

    private val sugTask = Runnable {
        if (!::cur.isInitialized) return@Runnable
        val q = etUrl.text.toString().trim()
        val urlLike = q.contains("://") || (q.contains('.') && !q.contains(' '))
        if (!Prefs.searchSuggestions || !etUrl.hasFocus() || q.isEmpty() || urlLike || cur.priv) {
            hideSuggestions()
            return@Runnable
        }
        sugCall?.cancel()
        val req = try {
            Request.Builder().url(Search.suggestUrl(q)).header("User-Agent", ua(false)).build()
        } catch (e: Exception) {
            return@Runnable
        }
        val call = Net.client.newCall(req)
        sugCall = call
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}

            override fun onResponse(call: Call, response: Response) {
                val list = ArrayList<String>()
                response.use { r ->
                    try {
                        val text = String(r.peekBody(65536).bytes(), Charsets.UTF_8)
                        val arr = JSONArray(text).getJSONArray(1)
                        for (i in 0 until minOf(arr.length(), 7)) list.add(arr.getString(i))
                    } catch (e: Exception) {
                    }
                }
                runOnUiThread {
                    if (!isFinishing && etUrl.text.toString().trim() == q) showSuggestions(list)
                }
            }
        })
    }

    private fun showSuggestions(list: List<String>) {
        if (list.isEmpty() || !etUrl.hasFocus()) {
            hideSuggestions()
            return
        }
        try {
            val p = sugPopup ?: ListPopupWindow(this).also { pw ->
                pw.anchorView = urlPill
                pw.isModal = false
                pw.inputMethodMode = ListPopupWindow.INPUT_METHOD_NEEDED
                pw.setOnItemClickListener { _, _, i, _ ->
                    val item = pw.listView?.adapter?.getItem(i) as? String
                    if (item != null) go(item)
                }
                sugPopup = pw
            }
            p.setBackgroundDrawable(ContextCompat.getDrawable(this, R.drawable.bg_popup))
            p.verticalOffset = dp(6)
            p.setAdapter(ArrayAdapter(this, R.layout.item_suggest, R.id.suggestText, list))
            p.width = urlPill.width
            p.show()
        } catch (e: Exception) {
        }
    }

    private fun hideSuggestions() {
        handler.removeCallbacks(sugTask)
        sugCall?.cancel()
        try {
            sugPopup?.dismiss()
        } catch (e: Exception) {
        }
    }

    // ---------------------------------------------------------------- tab switcher

    /** Tahan lalu geser untuk mengubah urutan baris. */
    private fun dragSort(rv: RecyclerView, movable: (Int) -> Boolean, move: (Int, Int) -> Unit, drop: () -> Unit = {}) {
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
            override fun getMovementFlags(r: RecyclerView, vh: RecyclerView.ViewHolder): Int =
                if (movable(vh.bindingAdapterPosition)) super.getMovementFlags(r, vh) else 0

            override fun onMove(r: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                val a = vh.bindingAdapterPosition
                val b = target.bindingAdapterPosition
                if (!movable(a) || !movable(b)) return false
                move(a, b)
                r.adapter?.notifyItemMoved(a, b)
                return true
            }

            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {}

            override fun onSelectedChanged(vh: RecyclerView.ViewHolder?, state: Int) {
                super.onSelectedChanged(vh, state)
                if (state == ItemTouchHelper.ACTION_STATE_DRAG) vh?.itemView?.alpha = 0.85f
            }

            override fun clearView(r: RecyclerView, vh: RecyclerView.ViewHolder) {
                super.clearView(r, vh)
                vh.itemView.alpha = 1f
                drop()
            }
        }).attachToRecyclerView(rv)
    }

    private fun showTabs() {
        if (tabs.isEmpty() || !::cur.isInitialized) return
        var showPriv = cur.priv
        val shown = ArrayList<Tab>()
        fun rebuildShown() {
            shown.clear()
            for (t in tabs) if (t.priv == showPriv) shown.add(t)
        }
        rebuildShown()

        val d = AppCompatDialog(this, R.style.Theme_Browserin_Dialog)
        d.setContentView(R.layout.dialog_tabs)
        d.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        val tabsRoot = d.findViewById<View>(R.id.tabsRoot)!!
        val btnNormal = d.findViewById<View>(R.id.btnModeNormal)!!
        val btnPriv = d.findViewById<View>(R.id.btnModePrivate)!!
        val tvNormalCount = d.findViewById<TextView>(R.id.tvModeNormalCount)!!
        val ivPriv = d.findViewById<ImageView>(R.id.ivModePrivate)!!
        val indNormal = d.findViewById<View>(R.id.indNormal)!!
        val indPriv = d.findViewById<View>(R.id.indPrivate)!!
        val btnClose = d.findViewById<ImageButton>(R.id.btnCloseTabs)!!
        val tvSub = d.findViewById<TextView>(R.id.tvTabsSub)!!
        val tvEmpty = d.findViewById<TextView>(R.id.tvTabsEmpty)!!
        val btnNew = d.findViewById<MaterialButton>(R.id.btnNewTab)!!
        val btnCloseAll = d.findViewById<View>(R.id.btnCloseAll)!!
        val rv = d.findViewById<RecyclerView>(R.id.rvTabs)!!
        rv.layoutManager = LinearLayoutManager(this)

        lateinit var ad: RecyclerView.Adapter<UrlVH>

        fun applyTabsUi() {
            rebuildShown()
            val dark = showPriv || night
            val surf = color(showPriv, R.color.surface, R.color.inc_surface)
            val onSurf = color(showPriv, R.color.on_surface, R.color.inc_on_surface)
            val prim = color(showPriv, R.color.primary, R.color.inc_primary)
            val onPrim = color(showPriv, R.color.on_primary, R.color.inc_on_primary)
            val muted = if (dark) 0xFF8B929E.toInt() else 0xFF6E7582.toInt()

            tabsRoot.setBackgroundColor(surf)
            d.window?.let { w ->
                w.statusBarColor = surf
                w.navigationBarColor = surf
                val c = WindowInsetsControllerCompat(w, w.decorView)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
                if (Prefs.blockScreenshots || ((showPriv || tabs.any { it.priv }) && !Prefs.allowIncognitoScreenshots)) {
                    w.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val normCount = tabs.count { !it.priv }
            tvNormalCount.text = normCount.toString()
            val normCol = if (!showPriv) prim else muted
            tvNormalCount.background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(7).toFloat()
                setStroke(dp(2), normCol)
            }
            tvNormalCount.setTextColor(normCol)
            ImageViewCompat.setImageTintList(ivPriv, ColorStateList.valueOf(if (showPriv) prim else muted))
            indNormal.setBackgroundColor(prim)
            indPriv.setBackgroundColor(prim)
            indNormal.visibility = if (!showPriv) View.VISIBLE else View.INVISIBLE
            indPriv.visibility = if (showPriv) View.VISIBLE else View.INVISIBLE
            ImageViewCompat.setImageTintList(btnClose, ColorStateList.valueOf(onSurf))

            tvSub.setTextColor(onSurf)
            tvEmpty.setTextColor(onSurf)
            tvSub.text = when {
                shown.isEmpty() -> if (showPriv) "Mode samaran" else "Tidak ada tab biasa"
                shown.size == 1 -> "1 tab terbuka"
                else -> "${shown.size} tab terbuka. Tahan lalu geser untuk memindah."
            }
            tvEmpty.text = if (showPriv) "Tidak ada tab samaran" else "Tidak ada tab biasa"
            tvEmpty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
            btnCloseAll.visibility = if (shown.isEmpty()) View.GONE else View.VISIBLE

            btnNew.text = if (showPriv) "Tab samaran baru" else "Tab baru"
            btnNew.setIconResource(if (showPriv) R.drawable.ic_incognito else R.drawable.ic_plus)
            btnNew.backgroundTintList = ColorStateList.valueOf(prim)
            btnNew.setTextColor(onPrim)
            btnNew.iconTint = ColorStateList.valueOf(onPrim)
            ad.notifyDataSetChanged()
            val curIdx = shown.indexOf(cur)
            if (curIdx >= 0) {
                rv.post {
                    (rv.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                        curIdx, maxOf(0, (rv.height - dp(64)) / 2)
                    )
                }
            }
        }

        ad = object : RecyclerView.Adapter<UrlVH>() {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                UrlVH(LayoutInflater.from(p.context).inflate(R.layout.item_url, p, false))

            override fun getItemCount() = shown.size

            override fun onBindViewHolder(h: UrlVH, i: Int) {
                val t = shown[i]
                val active = isCur(t)
                val onSurf = color(showPriv, R.color.on_surface, R.color.inc_on_surface)

                h.itemView.setBackgroundColor(
                    if (active) color(showPriv, R.color.container, R.color.inc_container)
                    else color(showPriv, R.color.surface, R.color.inc_surface)
                )
                h.title.setTextColor(if (active) color(showPriv, R.color.primary, R.color.inc_primary) else onSurf)
                h.title.typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                h.sub.setTextColor(onSurf)
                h.more.setImageResource(R.drawable.ic_close)
                h.more.contentDescription = "Tutup tab"
                ImageViewCompat.setImageTintList(h.more, ColorStateList.valueOf(onSurf))

                h.title.text = t.title.ifBlank { t.host.ifBlank { "Tab baru" } }
                h.sub.text = t.url.removePrefix("https://").ifEmpty { t.localName ?: "Beranda" }
                if (t.favicon != null) {
                    h.icon.tag = null
                    ImageViewCompat.setImageTintList(h.icon, null)
                    h.icon.setImageBitmap(t.favicon)
                } else {
                    Favicons.bind(this@MainActivity, hostOf(t.url), h.icon, t.priv, onSurf)
                }
                h.itemView.setOnClickListener {
                    select(t)
                    d.dismiss()
                }
                h.more.setOnClickListener {
                    closeTab(t)
                    applyTabsUi()
                }
            }
        }
        rv.adapter = ad
        dragSort(rv, { it in shown.indices }, { a, b ->
            val item = shown[a]
            val to = tabs.indexOf(shown[b])
            tabs.remove(item)
            tabs.add(to, item)
            shown.add(b, shown.removeAt(a))
        })

        btnNormal.setOnClickListener {
            if (showPriv) {
                showPriv = false
                applyTabsUi()
            }
        }
        btnPriv.setOnClickListener {
            if (!showPriv) {
                showPriv = true
                applyTabsUi()
            }
        }
        btnCloseAll.setOnClickListener {
            MaterialAlertDialogBuilder(dlgCtx()).setTitle("Hapus semua tab?")
                .setPositiveButton("Hapus") { _, _ ->
                    closeTabs(shown.toList())
                    applyTabsUi()
                }
                .setNegativeButton("Batal", null).show()
        }
        btnNew.setOnClickListener {
            d.dismiss()
            if (showPriv) addPrivateTab() else addTab(null)
        }
        btnClose.setOnClickListener { d.dismiss() }
        applyTabsUi()
        d.show()
    }

    // ---------------------------------------------------------------- dialog

    private fun copyText(label: String, text: String) {
        val cb = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    /** Daftar riwayat, atau daftar markah berfolder yang urutannya bisa digeser. */
    private fun showList(title: String, store: UrlStore, marks: Boolean) {
        if (store.all().isEmpty()) {
            msg("Kosong")
            return
        }
        val ctx = dlgCtx()
        val view = LayoutInflater.from(ctx).inflate(R.layout.dialog_list, null)
        val d = MaterialAlertDialogBuilder(ctx).setView(view).create()
        val head = view.findViewById<TextView>(R.id.tvListTitle)
        val sub = view.findViewById<TextView>(R.id.tvListSub)
        val empty = view.findViewById<View>(R.id.tvListEmpty)
        val back = view.findViewById<View>(R.id.btnListBack)
        val rv = view.findViewById<RecyclerView>(R.id.rvList)
        rv.layoutManager = LinearLayoutManager(this)

        var dir = ""
        /** Isi baris: nama folder (String) atau entri (UrlStore.Item). */
        val rows = ArrayList<Any>()
        lateinit var ad: RecyclerView.Adapter<UrlVH>

        fun refresh() {
            val all = store.all()
            if (all.none { it.folder == dir }) dir = ""
            rows.clear()
            if (marks && dir.isEmpty()) rows.addAll(store.folders())
            rows.addAll(all.filter { it.folder == dir })
            head.text = dir.ifEmpty { title }
            back.visibility = if (dir.isEmpty()) View.GONE else View.VISIBLE
            empty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
            sub.text = if (marks) "${rows.size} item. Tahan lalu geser untuk memindah." else "${rows.size} item"
            ad.notifyDataSetChanged()
        }

        fun up() {
            dir = ""
            refresh()
        }

        fun menu(anchor: View, labels: List<String>, pick: (String) -> Unit) {
            val pm = PopupMenu(ctx, anchor)
            labels.forEach { pm.menu.add(it) }
            pm.setOnMenuItemClickListener {
                pick(it.title.toString())
                true
            }
            pm.show()
        }

        ad = object : RecyclerView.Adapter<UrlVH>() {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                UrlVH(LayoutInflater.from(p.context).inflate(R.layout.item_url, p, false))

            override fun getItemCount() = rows.size

            override fun onBindViewHolder(h: UrlVH, i: Int) {
                val tint = color(cur.priv, R.color.on_surface, R.color.inc_on_surface)
                val item = rows[i] as? UrlStore.Item
                if (item == null) {
                    val name = rows[i] as String
                    h.title.text = name
                    h.sub.text = "${store.all().count { it.folder == name }} markah"
                    h.icon.tag = null
                    h.icon.setImageResource(R.drawable.ic_folder)
                    ImageViewCompat.setImageTintList(h.icon, ColorStateList.valueOf(tint))
                    h.itemView.setOnClickListener {
                        dir = name
                        refresh()
                    }
                    h.more.setOnClickListener { a ->
                        menu(a, listOf("Ubah nama", "Hapus")) { c ->
                            if (c == "Ubah nama") askName(ctx, "Ubah nama folder", name) {
                                store.renameFolder(name, it)
                                refresh()
                            } else confirmDelete(ctx, "Hapus folder $name beserta isinya?") {
                                store.removeFolder(name)
                                refresh()
                            }
                        }
                    }
                    return
                }
                h.title.text = item.title.ifBlank { item.url }
                h.sub.text = item.url.removePrefix("https://")
                Favicons.bind(this@MainActivity, hostOf(item.url), h.icon, cur.priv, tint)
                fun open() {
                    d.dismiss()
                    addTab(item.url, priv = cur.priv, after = cur)
                }
                h.itemView.setOnClickListener { open() }
                h.more.setOnClickListener { a ->
                    val labels = listOfNotNull(
                        "Buka di tab baru", "Buka di latar belakang", "Salin tautan", "Ubah".takeIf { marks }, "Hapus"
                    )
                    menu(a, labels) { c ->
                        when (c) {
                            "Buka di tab baru" -> open()
                            "Buka di latar belakang" -> openBackground(item.url, cur.priv, null, cur)
                            "Salin tautan" -> {
                                copyText("url", item.url)
                                msg("Tautan disalin")
                            }
                            "Ubah" -> editBookmark(item.url) { refresh() }
                            else -> {
                                store.remove(item.url)
                                refresh()
                            }
                        }
                    }
                }
            }
        }
        rv.adapter = ad

        if (marks) dragSort(
            rv, { rows.getOrNull(it) is UrlStore.Item }, { a, b -> rows.add(b, rows.removeAt(a)) },
            { store.reorder(rows.filterIsInstance<UrlStore.Item>()) }
        ) else {
            val clear = view.findViewById<View>(R.id.btnListClear)
            clear.visibility = View.VISIBLE
            clear.setOnClickListener {
                confirmDelete(ctx, "Hapus semua ${title.lowercase()}?") {
                    store.clear()
                    refresh()
                }
            }
        }
        back.setOnClickListener { up() }
        d.setOnKeyListener { _, code, e ->
            val handled = code == KeyEvent.KEYCODE_BACK && dir.isNotEmpty()
            if (handled && e.action == KeyEvent.ACTION_UP) up()
            handled
        }
        view.findViewById<View>(R.id.btnListClose).setOnClickListener { d.dismiss() }
        refresh()
        d.show()
        d.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun confirmDelete(ctx: Context, title: String, yes: () -> Unit) {
        MaterialAlertDialogBuilder(ctx).setTitle(title)
            .setPositiveButton("Hapus") { _, _ -> yes() }
            .setNegativeButton("Batal", null).show()
    }

    private fun askName(ctx: Context, title: String, now: String, done: (String) -> Unit) {
        val et = EditText(ctx)
        et.hint = "Nama folder"
        et.setText(now)
        et.setSingleLine()
        MaterialAlertDialogBuilder(ctx).setTitle(title).setView(Ui.fields(ctx, null, et))
            .setPositiveButton("Simpan") { _, _ ->
                val name = et.text.toString().trim()
                if (name.isNotEmpty()) done(name)
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun pickFolder(ctx: Context, now: String, done: (String) -> Unit) {
        val names = listOf("Tanpa folder") + (Store.bookmarks.folders() + now).filter { it.isNotEmpty() }.distinct()
        MaterialAlertDialogBuilder(ctx).setTitle("Folder")
            .setItems(names.toTypedArray()) { _, i -> done(if (i == 0) "" else names[i]) }
            .setNeutralButton("Folder baru") { _, _ -> askName(ctx, "Folder baru", "", done) }
            .setNegativeButton("Batal", null).show()
    }

    private fun showSiteLevel() {
        val t = cur
        val h = t.host
        if (h.isEmpty()) {
            msg("Buka situs dulu")
            return
        }
        val key = SiteRules.site(h)
        // Hitung elemen tersembunyi dulu bila JavaScript aktif.
        if (t.web.settings.javaScriptEnabled) countCosmetic(t.web) { showBlockSheet(t, key) }
        else showBlockSheet(t, key)
    }

    private fun showBlockSheet(t: Tab, key: String) {
        if (isFinishing) return
        LevelDialog.show(
            dlgCtx(), key, "Diblokir di halaman ini: ${t.blocked.get()} jaringan, ${t.hidden.get()} kosmetik", true,
            SiteRules.levelOverride(key) ?: -1, { col -> addBlockStats(col, t, key) }
        ) { v ->
            if (t.priv) {
                msg("Pengaturan situs tidak bisa diubah di mode samaran")
            } else {
                SiteRules.setLevel(key, v)
                reload()
            }
        }
    }

    private fun addBlockStats(col: LinearLayout, t: Tab, key: String) {
        val ctx = col.context
        fun head(text: String) {
            val tv = TextView(ctx)
            tv.text = text
            tv.textSize = 13f
            tv.alpha = 0.6f
            tv.setPadding(dp(28), dp(18), dp(28), dp(4))
            col.addView(tv)
        }

        fun line(k: String, v: String, bold: Boolean = false): TextView {
            val r = LinearLayout(ctx)
            r.orientation = LinearLayout.HORIZONTAL
            r.setPadding(dp(28), dp(5), dp(28), dp(5))
            val a = TextView(ctx)
            a.text = k
            a.textSize = 15f
            a.alpha = 0.8f
            val b = TextView(ctx)
            b.text = v
            b.textSize = 15f
            b.gravity = Gravity.END
            if (bold) b.setTypeface(b.typeface, Typeface.BOLD)
            r.addView(a, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(b, LinearLayout.LayoutParams(-2, -2))
            col.addView(r)
            return b
        }

        val snap = t.hosts.entries.map { it.key to it.value }
        val reqs = snap.sumOf { it.second.n.get() }
        val third = snap.count { it.first.isNotEmpty() && SiteRules.site(it.first) != key }
        head("Halaman ini")
        line("Permintaan", "$reqs")
        line("Diblokir", "${t.blocked.get()} jaringan, ${t.hidden.get()} kosmetik", true)
        line("Domain terhubung", "${snap.size}, pihak ketiga $third")
        line("Koneksi aktif sekarang", "${Stats.active.size} domain")

        head("Sejak browser dipakai")
        val nf = java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID"))
        val vTotal = line("Total diblokir", nf.format(Stats.blockedTotal.get() + Stats.cosmeticTotal.get()), true)
        val vNet = line("Jaringan", nf.format(Stats.blockedTotal.get()))
        val vCos = line("Kosmetik", nf.format(Stats.cosmeticTotal.get()))

        val reset = TextView(ctx)
        reset.text = "Atur ulang statistik"
        reset.textSize = 14f
        reset.setPadding(dp(28), dp(16), dp(28), dp(4))
        reset.setOnClickListener {
            MaterialAlertDialogBuilder(ctx)
                .setTitle("Atur ulang statistik?")
                .setMessage("Total iklan jaringan dan elemen kosmetik yang diblokir akan dikembalikan ke 0.")
                .setPositiveButton("Atur ulang") { _, _ ->
                    Stats.reset()
                    vTotal.text = "0"
                    vNet.text = "0"
                    vCos.text = "0"
                    msg("Statistik diatur ulang")
                }
                .setNegativeButton("Batal", null)
                .show()
        }
        col.addView(reset)

        val top = snap.sortedByDescending { it.second.n.get() }.take(10)
        if (top.isNotEmpty()) {
            head("Domain di halaman ini")
            for ((host, st) in top) {
                val on = Stats.active.containsKey(host)
                val bytes = Stats.bytesOf(host)
                val sb = StringBuilder()
                sb.append(st.n.get()).append(" permintaan")
                if (st.blocked.get() > 0) sb.append(", ").append(st.blocked.get()).append(" diblokir")
                if (bytes > 0) sb.append(", ").append(Fmt.size(bytes))
                val r = LinearLayout(ctx)
                r.orientation = LinearLayout.VERTICAL
                r.setPadding(dp(28), dp(5), dp(28), dp(5))
                val a = TextView(ctx)
                a.text = (if (on) "\u25CF " else "") + host.ifEmpty { "-" }
                a.textSize = 14f
                a.maxLines = 1
                a.ellipsize = android.text.TextUtils.TruncateAt.MIDDLE
                val b = TextView(ctx)
                b.text = sb.toString()
                b.textSize = 12f
                b.alpha = if (st.blocked.get() > 0) 0.9f else 0.55f
                r.addView(a)
                r.addView(b)
                col.addView(r)
            }
        }

    }

    private val permOpts = listOf("ask" to "Tanya dulu", "allow" to "Izinkan", "block" to "Blokir")

    private val siteOpts = listOf(
        SOpt("Kamera", "cam", permOpts),
        SOpt("Mikrofon", "mic", permOpts),
        SOpt("Lokasi", "geo", permOpts),
        SOpt("Putar otomatis media", "autoplay", listOf("allow" to "Izinkan", "block" to "Blokir")),
        SOpt("Mode desktop", "desktop", listOf("on" to "Aktif", "off" to "Mati")),
        SOpt("JavaScript", "js", listOf("on" to "Izinkan", "off" to "Blokir")),
        SOpt("Pop-up", "popup", listOf("allow" to "Izinkan", "block" to "Blokir"))
    )

    private fun resetSite() {
        val host = cur.host
        if (host.isEmpty()) return
        val key = SiteRules.site(host)
        SiteSettings.reset(key)
        SiteRules.setLevel(key, -1)
        privacyJs = null
        tuneWeb(cur.web)
        applySite(cur.web, host)
        reload()
    }

    private fun pickSiteOption(o: SOpt, host: String) {
        val names = (listOf("Ikuti pengaturan umum") + o.opts.map { it.second }).toTypedArray()
        val ov = SiteSettings.overrideOf(host, o.name)
        val now = if (ov == null) 0 else o.opts.indexOfFirst { it.first == ov } + 1
        MaterialAlertDialogBuilder(dlgCtx()).setTitle(o.label)
            .setSingleChoiceItems(names, now.coerceAtLeast(0)) { d, i ->
                SiteSettings.set(host, o.name, if (i == 0) null else o.opts[i - 1].first)
                d.dismiss()
                if (o.name == "autoplay") {
                    privacyJs = null
                    tuneWeb(cur.web)
                }
                if (o.name == "desktop") cur.desk = null
                applySite(cur.web, host)
                if (o.name == "desktop" || o.name == "js" || o.name == "autoplay") reload()
                showSecurity()
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun toggleDesktop() {
        val host = cur.host
        val on = cur.desk ?: (SiteSettings.get(host, "desktop") == "on")
        val next = !on
        if (host.isEmpty() || cur.priv) {
            cur.desk = next
        } else {
            SiteSettings.set(host, "desktop", if (next) "on" else "off")
            cur.desk = if (next) true else null
        }
        if (cur.hasWeb) applySite(cur.web, host)
        if (cur.atStart) {
            msg(if (next) "Mode desktop aktif" else "Mode desktop mati")
            return
        }
        val u = cur.url
        if (next && u.startsWith("https://m.")) {
            loadIn(cur, "https://" + u.removePrefix("https://m."))
        } else {
            reload()
        }
    }

    private fun toggleBookmark() {
        val u = cur.url
        if (!u.startsWith("https://")) return
        if (Store.bookmarks.has(u)) {
            confirmDelete(dlgCtx(), "Hapus markah?") {
                Store.bookmarks.remove(u)
                msg("Markah dihapus")
            }
        } else {
            Store.bookmarks.add(cur.title.ifBlank { u }, u)
            val sb = Snackbar.make(root, "Markah disimpan", Snackbar.LENGTH_LONG)
                .setAction("Ubah") { editBookmark(u) {} }
            val actBtn = sb.view.findViewById<Button>(com.google.android.material.R.id.snackbar_action)
            val content = actBtn.parent as? ViewGroup
            if (content != null) {
                val delBtn = Button(actBtn.context, null, android.R.attr.borderlessButtonStyle).apply {
                    text = "Hapus"
                    setTextColor(actBtn.textColors)
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, actBtn.textSize)
                    typeface = actBtn.typeface
                    isAllCaps = true
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(actBtn.paddingLeft, actBtn.paddingTop, actBtn.paddingRight, actBtn.paddingBottom)
                    setOnClickListener {
                        Store.bookmarks.remove(u)
                        sb.dismiss()
                        msg("Markah dihapus")
                    }
                }
                val idx = content.indexOfChild(actBtn)
                content.addView(delBtn, idx.coerceAtLeast(0), LinearLayout.LayoutParams(-2, -2))
            }
            sb.show()
        }
    }

    private fun editBookmark(url: String, done: () -> Unit) {
        val old = Store.bookmarks.all().firstOrNull { it.url == url } ?: return
        val ctx = dlgCtx()
        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(24), dp(8), dp(24), 0)
        val name = EditText(ctx)
        name.hint = "Nama"
        name.setText(old.title)
        name.setSingleLine()
        val addr = EditText(ctx)
        addr.hint = "Alamat"
        addr.setText(old.url)
        addr.setSingleLine()
        addr.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        box.addView(name)
        box.addView(addr)
        var folder = old.folder
        val dir = TextView(ctx)
        dir.textSize = 16f
        dir.setPadding(dp(4), dp(14), dp(4), dp(14))
        dir.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_folder, 0, 0, 0)
        dir.compoundDrawablePadding = dp(12)
        fun label() {
            dir.text = folder.ifEmpty { "Tanpa folder" }
        }
        label()
        dir.setOnClickListener {
            pickFolder(ctx, folder) {
                folder = it
                label()
            }
        }
        box.addView(dir)
        MaterialAlertDialogBuilder(ctx).setTitle("Ubah markah").setView(box)
            .setPositiveButton("Simpan") { _, _ ->
                var u = Privacy.https(addr.text.toString().trim())
                if (!u.startsWith("https://")) u = "https://$u"
                if (u.length <= 8) {
                    msg("Alamat tidak valid")
                } else {
                    Store.bookmarks.update(url, name.text.toString().trim().ifBlank { u }, u, folder)
                    done()
                    msg("Markah diperbarui")
                }
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun clearNow() {
        Cleaner.ask(dlgCtx()) { items ->
            if ("tabs" in items) resetTabs()
            Cleaner.run(this, items, normalWeb())
            msg("Data dihapus")
        }
    }

    private fun resetTabs() {
        closeTabs(tabs.toList())
        File(filesDir, "session.json").delete()
    }

    // ---------------------------------------------------------------- cari di halaman

    private fun startFind() {
        if (cur.atStart) return
        findBar.visibility = View.VISIBLE
        etFind.requestFocus()
        etFind.selectAll()
        (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .showSoftInput(etFind, 0)
    }

    /** Pusatkan hasil pencarian teks aktif di tengah layar WebView. */
    private fun centerFindMatch(w: WebView, query: String, active: Int, total: Int) {
        if (query.isEmpty() || !w.settings.javaScriptEnabled) return
        val qJson = JSONObject.quote(query)
        w.postDelayed({
            if (isFinishing || findBar.visibility != View.VISIBLE || cur.webOrNull !== w) return@postDelayed
            w.evaluateJavascript(
                "(function(q,idx,tot){try{var s=window.getSelection();if(s&&s.rangeCount>0&&!s.isCollapsed){" +
                    "var sr=s.getRangeAt(0).getBoundingClientRect();if(sr.height>0){var sdy=sr.top-(window.innerHeight-sr.height)/2;" +
                    "if(Math.abs(sdy)>8)window.scrollBy(0,sdy);return;}}" +
                    "var ql=q.toLowerCase(),tw=document.createTreeWalker(document.body||document.documentElement,4,null,false)," +
                    "n,vis=[],all=[];while((n=tw.nextNode())){var p=n.parentElement;if(!p)continue;var tg=p.tagName;" +
                    "if(tg==='SCRIPT'||tg==='STYLE'||tg==='NOSCRIPT'||tg==='TEXTAREA')continue;var st=getComputedStyle(p);" +
                    "if(st.display==='none'||st.visibility==='hidden'||+st.opacity===0)continue;var t=n.nodeValue,tl=t.toLowerCase(),pos=0;" +
                    "while((pos=tl.indexOf(ql,pos))>=0){var rg=document.createRange();rg.setStart(n,pos);rg.setEnd(n,pos+q.length);" +
                    "var rc=rg.getBoundingClientRect();if(rc.width>0&&rc.height>0){all.push(rc);if(rc.bottom>=0&&rc.top<=window.innerHeight)vis.push(rc);}" +
                    "pos+=q.length;if(all.length>2000)break;}if(all.length>2000)break;}" +
                    "var target=null;if(all.length===tot&&all[idx])target=all[idx];else if(vis.length===1)target=vis[0];" +
                    "else if(vis.length>1){var exp=all.length?Math.round(idx*all.length/tot):0,best=1e9,t0=all[exp];" +
                    "for(var i=0;i<vis.length;i++){var d=t0?Math.abs(vis[i].top-t0.top):Math.abs(vis[i].top-window.innerHeight/2);" +
                    "if(d<best){best=d;target=vis[i];}}}if(target){var dy=target.top-(window.innerHeight-target.height)/2;" +
                    "if(Math.abs(dy)>8)window.scrollBy(0,dy);}}catch(e){}})($qJson,$active,$total)",
                null
            )
        }, 45)
    }

    private fun stopFind() {
        findBar.visibility = View.GONE
        tvFindCount.text = ""
        try {
            cur.web.clearMatches()
        } catch (e: Exception) {
        }
        (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(etFind.windowToken, 0)
    }

    // ---------------------------------------------------------------- panel gembok

    private fun fmtDate(d: Date?): String =
        if (d == null) "-" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(d)

    private fun tlsInfo(url: String): Handshake? {
        return try {
            val u = Uri.parse(url)
            val port = if (u.port > 0) ":" + u.port else ""
            val req = Request.Builder().url("https://" + u.host + port + "/").head()
                .header("User-Agent", ua(false)).build()
            Net.client.newCall(req).execute().use { it.handshake }
        } catch (e: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun showSecurity() {
        val t = cur
        val ctx = dlgCtx()
        val priv = t.priv
        val https = t.url.startsWith("https://")
        val sheet = BottomSheetDialog(ctx)
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(24), dp(20), dp(24), dp(24))
        val onSurf = if (priv) ContextCompat.getColor(this, R.color.inc_on_surface) else ContextCompat.getColor(this, R.color.on_surface)
        val grpColor = if (priv) ContextCompat.getColor(this, R.color.inc_container) else ContextCompat.getColor(this, R.color.container)

        fun text(s: String, size: Float, bold: Boolean, alpha: Float): TextView {
            val tv = TextView(ctx)
            tv.text = s
            tv.textSize = size
            tv.alpha = alpha
            tv.setTextColor(onSurf)
            if (bold) tv.setTypeface(tv.typeface, Typeface.BOLD)
            tv.setTextIsSelectable(true)
            return tv
        }

        val head = text(if (https) "Koneksi aman" else "Halaman internal", 20f, true, 1f)
        val headIcon = ContextCompat.getDrawable(this, if (https) R.drawable.ic_lock else R.drawable.ic_shield)?.mutate()
        headIcon?.setTint(onSurf)
        head.setCompoundDrawablesRelativeWithIntrinsicBounds(headIcon, null, null, null)
        head.compoundDrawablePadding = dp(12)
        col.addView(head)
        col.addView(text(if (https) t.host else "Tidak ada koneksi ke situs", 14f, false, 0.7f))

        // Pengaturan khusus situs.
        if (https && t.priv) {
            col.addView(text("Mode samaran: pengaturan situs tidak disimpan.", 13f, false, 0.6f))
        } else if (https && t.host.isNotEmpty()) {
            val host = t.host
            val key = SiteRules.site(host)
            val ta = ctx.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
            val ripple = ta.getResourceId(0, 0)
            ta.recycle()
            val set = LinearLayout(ctx)
            set.orientation = LinearLayout.VERTICAL
            set.background = roundRect(grpColor, 18)
            set.setPadding(dp(16), dp(4), dp(16), dp(4))
            val slp = LinearLayout.LayoutParams(-1, -2)
            slp.topMargin = dp(16)
            col.addView(set, slp)

            fun srow(k: String, v: String, act: () -> Unit) {
                val r = LinearLayout(ctx)
                r.orientation = LinearLayout.VERTICAL
                r.setPadding(0, dp(10), 0, dp(10))
                if (ripple != 0) r.setBackgroundResource(ripple)
                val a = TextView(ctx)
                a.text = k
                a.textSize = 12f
                a.alpha = 0.6f
                a.setTextColor(onSurf)
                r.addView(a)
                if (v.isNotEmpty()) {
                    val b = TextView(ctx)
                    b.text = v
                    b.textSize = 14f
                    b.setTextColor(onSurf)
                    r.addView(b)
                }
                r.setOnClickListener {
                    sheet.dismiss()
                    act()
                }
                set.addView(r, LinearLayout.LayoutParams(-1, -2))
            }

            for (o in siteOpts) {
                val v = SiteSettings.get(host, o.name)
                srow(o.label, o.opts.firstOrNull { it.first == v }?.second ?: v) { pickSiteOption(o, host) }
            }
            val lvl = SiteRules.levelOverride(key)
            srow(
                "Blokir iklan",
                if (lvl == null) "Ikuti umum" else AdLevels.name(lvl)
            ) { showSiteLevel() }
            srow("Atur ulang pengaturan situs", "") { resetSite() }
        }

        // Informasi koneksi yang bisa diciutkan.
        val info = LinearLayout(ctx)
        info.orientation = LinearLayout.VERTICAL
        info.background = roundRect(grpColor, 18)
        info.setPadding(dp(16), dp(2), dp(16), dp(16))
        info.visibility = View.GONE
        val toggle = TextView(ctx)
        toggle.text = "Informasi koneksi"
        toggle.textSize = 15f
        toggle.setTextColor(onSurf)
        toggle.setPadding(dp(4), dp(14), dp(4), dp(14))
        val downIcon = ContextCompat.getDrawable(this, R.drawable.ic_down)?.mutate()?.apply { setTint(onSurf) }
        val upIcon = ContextCompat.getDrawable(this, R.drawable.ic_up)?.mutate()?.apply { setTint(onSurf) }
        toggle.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, downIcon, null)
        toggle.setOnClickListener {
            val open = info.visibility != View.VISIBLE
            info.visibility = if (open) View.VISIBLE else View.GONE
            toggle.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, if (open) upIcon else downIcon, null)
        }
        val tlp = LinearLayout.LayoutParams(-1, -2)
        tlp.topMargin = dp(12)
        col.addView(toggle, tlp)
        col.addView(info, LinearLayout.LayoutParams(-1, -2))

        fun row(k: String, v: String): TextView {
            val kv = text(k, 12f, false, 0.6f)
            kv.setPadding(0, dp(14), 0, 0)
            info.addView(kv)
            val vv = text(v, 14f, false, 1f)
            info.addView(vv)
            return vv
        }

        if (https) {
            row("Iklan diblokir", "${t.blocked.get()} permintaan di halaman ini")
            row("Cookie pihak ketiga", if (Prefs.block3pCookies) "Diblokir" else "Diizinkan")
            val c = t.web.certificate
            if (c != null) {
                row("Sertifikat diterbitkan untuk", c.issuedTo.cName ?: "-")
                row(
                    "Diterbitkan oleh",
                    listOfNotNull(c.issuedBy.oName, c.issuedBy.cName).distinct().joinToString(", ").ifEmpty { "-" }
                )
                row("Berlaku", fmtDate(c.validNotBeforeDate) + " sampai " + fmtDate(c.validNotAfterDate))
            }
            val enc = row("Enkripsi", "Memeriksa...")
            Net.io.execute {
                val h = tlsInfo(t.url)
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    if (h == null) {
                        enc.text = "Detail TLS tidak tersedia"
                        return@runOnUiThread
                    }
                    enc.text = h.tlsVersion.javaName + ", " + h.cipherSuite.javaName
                    val x = h.peerCertificates.firstOrNull() as? X509Certificate
                    if (x != null) {
                        row("Algoritma tanda tangan", x.sigAlgName)
                        val pk = x.publicKey
                        val bits = when (pk) {
                            is RSAPublicKey -> pk.modulus.bitLength()
                            is ECPublicKey -> pk.params.curve.field.fieldSize
                            else -> 0
                        }
                        row("Kunci publik", pk.algorithm + if (bits > 0) " $bits bit" else "")
                        val san = try {
                            x.subjectAlternativeNames?.mapNotNull {
                                if (it.size >= 2 && it[0] == 2) it[1].toString() else null
                            }?.take(6)?.joinToString("\n")
                        } catch (e: Exception) {
                            null
                        }
                        if (!san.isNullOrEmpty()) row("Nama alternatif", san)
                        row("Rantai sertifikat", "${h.peerCertificates.size} sertifikat")
                        val fp = MessageDigest.getInstance("SHA-256").digest(x.encoded)
                            .joinToString(":") { "%02X".format(it) }
                        row("Sidik jari SHA-256", fp)
                    }
                }
            }
        } else {
            row("Informasi", "Halaman ini dibuat oleh aplikasi dan tidak memakai koneksi jaringan.")
        }

        sheet.setContentView(ScrollView(ctx).apply { addView(col) })
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.show()
    }

    // ---------------------------------------------------------------- menu

    /** Tambahkan situs yang sedang dibuka ke pengecualian hapus data. */
    private fun addWhitelist() {
        val host = cur.host.lowercase().removePrefix("www.")
        if (host.isEmpty()) return
        val picks = listOfNotNull(host, "*.${SiteRules.site(host)}".takeUnless { host.last().isDigit() })
        val labels = picks.map { (if (it.startsWith("*.")) "Semua subdomain: " else "Domain ini saja: ") + it }
        MaterialAlertDialogBuilder(dlgCtx()).setTitle("Kecualikan dari hapus data")
            .setItems(labels.toTypedArray()) { _, i ->
                msg(if (Whitelist.add(picks[i])) "Ditambahkan ke pengecualian" else "Domain sudah ada")
            }
            .setNegativeButton("Batal", null).show()
    }

    private fun showMenu() {
        if (tabs.isEmpty()) return
        val ctx = dlgCtx()
        val priv = cur.priv
        val sheet = BottomSheetDialog(ctx)
        val ta = ctx.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
        val ripple = ta.getResourceId(0, 0)
        ta.recycle()
        val primary = color(priv, R.color.primary, R.color.inc_primary)
        val grpColor = color(priv, R.color.container, R.color.inc_container)
        val circColor = color(priv, R.color.container_high, R.color.inc_container_high)
        val onSurf = color(priv, R.color.on_surface, R.color.inc_on_surface)
        val danger = 0xFFE5484D.toInt()

        val content = LinearLayout(ctx)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(16), dp(10), dp(16), dp(24))

        val handle = View(ctx)
        handle.background = roundRect(if (priv) 0xFF454B57.toInt() else color(R.color.outline), 2)
        val hlp = LinearLayout.LayoutParams(dp(36), dp(4))
        hlp.gravity = Gravity.CENTER_HORIZONTAL
        hlp.bottomMargin = dp(18)
        content.addView(handle, hlp)

        val quick = LinearLayout(ctx)
        quick.orientation = LinearLayout.HORIZONTAL
        fun quickBtn(icon: Int, label: String, enabled: Boolean, accent: Boolean, act: () -> Unit) {
            val c = LinearLayout(ctx)
            c.orientation = LinearLayout.VERTICAL
            c.gravity = Gravity.CENTER_HORIZONTAL
            c.alpha = if (enabled) 1f else 0.4f
            val b = ImageView(ctx)
            b.background = roundRect(circColor, 26)
            b.setImageResource(icon)
            b.setPadding(dp(14), dp(14), dp(14), dp(14))
            ImageViewCompat.setImageTintList(b, ColorStateList.valueOf(if (accent) primary else onSurf))
            c.addView(b, LinearLayout.LayoutParams(dp(52), dp(52)))
            val tv = TextView(ctx)
            tv.text = label
            tv.textSize = 12f
            tv.setTextColor(onSurf)
            tv.gravity = Gravity.CENTER
            tv.setPadding(0, dp(6), 0, 0)
            c.addView(tv, LinearLayout.LayoutParams(-2, -2))
            c.setOnClickListener {
                if (enabled) {
                    sheet.dismiss()
                    act()
                }
            }
            quick.addView(c, LinearLayout.LayoutParams(0, -2, 1f))
        }
        quickBtn(R.drawable.ic_back, "Kembali", canBack(cur), false) { pageBack() }
        quickBtn(R.drawable.ic_forward, "Maju", canForward(cur), false) { pageForward() }
        quickBtn(R.drawable.ic_refresh, "Muat ulang", !cur.atStart, false) { reload() }
        content.addView(quick, LinearLayout.LayoutParams(-1, -2))

        fun group(): LinearLayout {
            val g = LinearLayout(ctx)
            g.orientation = LinearLayout.VERTICAL
            g.background = roundRect(grpColor, 18)
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.topMargin = dp(16)
            content.addView(g, lp)
            return g
        }

        fun row(
            g: LinearLayout, icon: Int, text: String, trailing: String?, red: Boolean,
            enabled: Boolean = true, accent: Boolean = false, act: () -> Unit
        ) {
            val r = LinearLayout(ctx)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.setPadding(dp(18), 0, dp(18), 0)
            r.alpha = if (enabled) 1f else 0.4f
            if (ripple != 0) r.setBackgroundResource(ripple)
            val iv = ImageView(ctx)
            iv.setImageResource(icon)
            val tint = when {
                red -> danger
                accent -> primary
                else -> onSurf
            }
            ImageViewCompat.setImageTintList(iv, ColorStateList.valueOf(tint))
            r.addView(iv, LinearLayout.LayoutParams(dp(22), dp(22)))
            val tv = TextView(ctx)
            tv.text = text
            tv.textSize = 15f
            tv.setPadding(dp(16), 0, 0, 0)
            tv.setTextColor(when {
                red -> danger
                accent -> primary
                else -> onSurf
            })
            r.addView(tv, LinearLayout.LayoutParams(0, -2, 1f))
            if (trailing != null) {
                val t2 = TextView(ctx)
                t2.text = trailing
                t2.textSize = 13f
                t2.setTextColor(onSurf)
                t2.alpha = 0.6f
                r.addView(t2)
            }
            r.setOnClickListener {
                if (enabled) {
                    sheet.dismiss()
                    act()
                }
            }
            g.addView(r, LinearLayout.LayoutParams(-1, dp(52)))
        }

        val marked = Store.bookmarks.has(cur.url)
        val hasWeb = !cur.atStart && cur.url.startsWith("https://")
        val hasPage = !cur.atStart && (cur.url.startsWith("https://") || cur.localName != null)
        val desk = cur.desk ?: (SiteSettings.get(cur.host, "desktop") == "on")
        val g1 = group()
        row(g1, R.drawable.ic_plus, "Tab baru", null, false) { addTab(null) }
        row(g1, R.drawable.ic_incognito, "Tab samaran baru", null, false) { addPrivateTab() }
        row(g1, R.drawable.ic_bookmark, if (marked) "Dimarkah" else "Markahi", null, false, hasWeb, marked) {
            toggleBookmark()
        }
        row(g1, R.drawable.ic_bookmark, "Daftar markah", null, false) { showList("Daftar markah", Store.bookmarks, true) }
        row(g1, R.drawable.ic_history, "Riwayat", null, false) { showList("Riwayat", Store.history, false) }
        row(g1, R.drawable.ic_search, "Cari di halaman", null, false, hasPage) { startFind() }
        row(g1, R.drawable.ic_media, "Unduh media di halaman", null, false, hasWeb) { showMedia() }
        row(g1, R.drawable.ic_download, "Unduhan", null, false) { startActivity(Intent(this, DownloadsActivity::class.java)) }

        val g2 = group()
        row(g2, R.drawable.ic_monitor, "Mode desktop", if (desk) "Aktif" else "Mati", false) { toggleDesktop() }
        if (!cur.priv) row(g2, R.drawable.ic_target, "Pilih elemen untuk diblokir", null, false, hasPage) { startPick() }
        if (!cur.priv) row(g2, R.drawable.ic_lock, "Kecualikan dari hapus data", null, false, hasWeb) { addWhitelist() }
        row(g2, R.drawable.ic_trash, "Hapus data penjelajahan", null, false) { clearNow() }

        val g3 = group()
        row(g3, R.drawable.ic_settings, "Pengaturan", null, false) {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        row(g3, R.drawable.ic_power, "Keluar", null, true) { finishAndRemoveTask() }

        sheet.setContentView(ScrollView(ctx).apply { addView(content) })
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.show()
    }
}
