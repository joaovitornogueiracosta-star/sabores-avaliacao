package pt.saboresdavo.avaliacao

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.ContentValues
import android.os.Bundle
import android.provider.MediaStore
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader

class MainActivity : Activity() {

    private lateinit var web: WebView
    private val prefs by lazy { getSharedPreferences("kiosk", Context.MODE_PRIVATE) }
    /* fica true quando o admin desbloqueia; volta a bloquear só quando a app for aberta de novo */
    private var unlockedByAdmin = false
    private var fileCb: ValueCallback<Array<Uri>>? = null

    private fun autoLock() = prefs.getBoolean("autolock", true)

    private fun isLocked(): Boolean {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    private fun lockNow() { try { if (!isLocked()) startLockTask() } catch (_: Exception) {} }

    override fun onResume() {
        super.onResume()
        // Bloqueia o tablet nesta app logo ao abrir (afixação de ecrã).
        if (autoLock() && !unlockedByAdmin) web.postDelayed({ lockNow() }, 600)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Serve os ficheiros de assets num endereço https local, para o localStorage funcionar de forma fiável.
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.setSupportZoom(false)
            isHapticFeedbackEnabled = true
            overScrollMode = WebView.OVER_SCROLL_NEVER
            setBackgroundColor(0xFF5A1520.toInt())
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest) =
                    loader.shouldInterceptRequest(request.url)
                override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest) =
                    request.url.host != "appassets.androidplatform.net" // não sai da app
            }
            // Permite escolher um ficheiro (restaurar cópia de segurança).
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                    fileCb?.onReceiveValue(null)
                    fileCb = cb
                    val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }
                    return try { startActivityForResult(i, 42); true } catch (_: Exception) { fileCb = null; false }
                }
            }
            addJavascriptInterface(Bridge(), "AndroidKiosk")
        }
        setContentView(web)
        // Encolhe a página quando o teclado aparece, para a caixa de comentário não ficar tapada.
        ViewCompat.setOnApplyWindowInsetsListener(web) { v, insets ->
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            v.setPadding(0, 0, 0, ime)
            insets
        }
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")
        hideBars()
    }

    @Deprecated("Activity simples")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42) {
            fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
            fileCb = null
        }
    }

    private fun hideBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    @Deprecated("Botão voltar desativado em modo quiosque")
    @Suppress("DEPRECATION", "MissingSuperCall")
    override fun onBackPressed() { /* ignorado */ }

    inner class Bridge {
        @JavascriptInterface
        fun lock() = runOnUiThread { unlockedByAdmin = false; lockNow() }

        @JavascriptInterface
        fun unlock() = runOnUiThread { unlockedByAdmin = true; try { stopLockTask() } catch (_: Exception) {} }

        @JavascriptInterface
        fun getAutoLock(): Boolean = autoLock()

        @JavascriptInterface
        fun setAutoLock(on: Boolean) { prefs.edit().putBoolean("autolock", on).apply() }

        /* Cópia de segurança automática em Transferências/SaboresAvaliacao/avaliacoes_backup.json */
        @JavascriptInterface
        fun saveBackup(json: String): Boolean = try {
            val bytes = json.toByteArray(Charsets.UTF_8)
            var ok = false
            prefs.getString("backupUri", null)?.let { saved ->
                try { contentResolver.openOutputStream(Uri.parse(saved), "wt")?.use { it.write(bytes); ok = true } } catch (_: Exception) {}
            }
            if (!ok) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, "avaliacoes_backup.json")
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.RELATIVE_PATH, "Download/SaboresAvaliacao/")
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("sem acesso")
                contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }
                prefs.edit().putString("backupUri", uri.toString()).apply()
            }
            true
        } catch (_: Exception) { false }

        @JavascriptInterface
        fun saveCsv(name: String, content: String): String = try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "text/csv")
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/")
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("sem acesso")
            contentResolver.openOutputStream(uri)!!.use { it.write(content.toByteArray(Charsets.UTF_8)) }
            "Guardado em Transferências: $name"
        } catch (e: Exception) {
            "Erro ao exportar: ${e.message}"
        }
    }
}
