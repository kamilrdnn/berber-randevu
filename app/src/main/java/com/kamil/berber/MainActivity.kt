package com.kamil.berber

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import java.io.File

/** Uygulama kabuğu: assets/ içindeki sayfa sabit bir adresten yüklenir, kayıtlar güncellemede silinmez. */
class MainActivity : AppCompatActivity() {
    private lateinit var web: WebView
    private var alici: BroadcastReceiver? = null
    private var dosyaGeri: ValueCallback<Array<Uri>>? = null
    private val ayar by lazy { getSharedPreferences(GuncellemeIsi.AYAR, MODE_PRIVATE) }

    private val dosyaSec = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        dosyaGeri?.onReceiveValue(if (uri == null) null else arrayOf(uri))
        dosyaGeri = null
    }
    private val izinIste = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        web = WebView(this)
        web.setBackgroundColor(ContextCompat.getColor(this, R.color.zemin))
        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(r.url)

            /* WhatsApp vb. bağlantılar uygulamanın dışında açılır */
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                if (r.url.host == "appassets.androidplatform.net") return false
                if (r.url.scheme == "https") try {
                    startActivity(Intent(Intent.ACTION_VIEW, r.url))
                } catch (e: Exception) { bilgi("Bağlantı açılamadı") }
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, g: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                dosyaGeri?.onReceiveValue(null)
                dosyaGeri = g
                dosyaSec.launch("*/*")
                return true
            }
        }
        web.addJavascriptInterface(Kabuk(), "AndroidKabuk")

        val kap = FrameLayout(this)
        kap.setBackgroundColor(ContextCompat.getColor(this, R.color.zemin))
        kap.addView(web)
        setContentView(kap)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val gece = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, kap).run {
            isAppearanceLightStatusBars = !gece
            isAppearanceLightNavigationBars = !gece
        }
        @Suppress("DEPRECATION")
        window.statusBarColor = 0
        ViewCompat.setOnApplyWindowInsetsListener(kap) { v, i ->
            val b = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsetsCompat.CONSUMED
        }
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("!!(window.geriTusu && geriTusu())") { if (it != "true") finish() }
            }
        })
        alici = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                val id = i?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                if (id != -1L && id == ayar.getLong("indirme", -2L)) indirmeBitti(id)
            }
        }
        ContextCompat.registerReceiver(this, alici, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), ContextCompat.RECEIVER_EXPORTED)
        GuncellemeIsi.kanalKur(this)
        GuncellemeIsi.planla(this)
        if (Build.VERSION.SDK_INT >= 33 && !ayar.getBoolean("izin_soruldu", false) &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ayar.edit().putBoolean("izin_soruldu", true).apply()
            izinIste.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /* uygulamaya her dönüşte sessizce sürüm bakılır */
    override fun onResume() {
        super.onResume()
        web.evaluateJavascript("window.guncellemeBak && guncellemeBak(false)", null)
    }

    override fun onDestroy() {
        alici?.let { unregisterReceiver(it) }
        web.destroy()
        super.onDestroy()
    }

    private fun bilgi(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    private fun apk() = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        ?: File(filesDir, "indirilenler").apply { mkdirs() }, "guncelleme.apk")

    private fun indirmeBitti(id: Long) {
        val y = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
        val tamam = y.query(DownloadManager.Query().setFilterById(id)).use {
            it.moveToFirst() && it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) == DownloadManager.STATUS_SUCCESSFUL
        }
        if (!tamam) return bilgi("Güncelleme indirilemedi, tekrar dene")
        try {
            startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(FileProvider.getUriForFile(this@MainActivity, "$packageName.dosya", apk()), "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        } catch (e: Exception) { bilgi("Kurulum başlatılamadı") }
    }

    inner class Kabuk {
        private val paket get() = packageManager.getPackageInfo(packageName, 0)

        @JavascriptInterface
        fun surum(): String = paket.versionName ?: ""

        @JavascriptInterface
        fun surumKodu(): Int = PackageInfoCompat.getLongVersionCode(paket).toInt()

        @JavascriptInterface
        fun guncelle(url: String) {
            if (!url.startsWith("https://github.com/kamilrdnn/berber-randevu/releases/download/")) return
            runOnUiThread {
                try {
                    apk().delete()
                    val id = (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(
                        DownloadManager.Request(Uri.parse(url)).setTitle("Berber Randevu güncellemesi")
                            .setDestinationUri(Uri.fromFile(apk())))
                    ayar.edit().putLong("indirme", id).apply()
                } catch (e: Exception) { bilgi("İndirme başlatılamadı") }
            }
        }

        @JavascriptInterface
        fun paylas(ad: String, icerik: String) {
            val d = File(File(cacheDir, "yedek").apply { deleteRecursively(); mkdirs() }, File(ad).name)
            d.writeText(icerik)
            runOnUiThread {
                val uri = FileProvider.getUriForFile(this@MainActivity, "$packageName.dosya", d)
                val n = Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                n.clipData = android.content.ClipData.newRawUri(null, uri)
                startActivity(Intent.createChooser(n, "Yedeği gönder"))
            }
        }
    }
}
