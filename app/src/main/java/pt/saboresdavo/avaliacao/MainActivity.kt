package pt.saboresdavo.avaliacao

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentValues
import android.os.Bundle
import android.provider.MediaStore
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader

class MainActivity : Activity() {

    private lateinit var web: WebView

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
        fun lock() = runOnUiThread { try { startLockTask() } catch (_: Exception) {} }

        @JavascriptInterface
        fun unlock() = runOnUiThread { try { stopLockTask() } catch (_: Exception) {} }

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
