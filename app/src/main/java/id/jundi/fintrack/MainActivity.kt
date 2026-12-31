package id.jundi.fintrack

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.util.Base64
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var rootLayout: FrameLayout
    private var splashOverlay: View? = null
    private var splashStartedAt = 0L
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private val fileChooserRequestCode = 1001

    inner class DownloadBridge {
        @JavascriptInterface
        fun saveFile(fileName: String, mimeType: String, base64Data: String) {
            try {
                val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, mimeType)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw Exception("Tidak dapat membuat file di folder Download")
                    contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: throw Exception("Tidak dapat menyimpan file")
                } else {
                    val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                        ?: throw Exception("Folder Download tidak tersedia")
                    FileOutputStream(File(dir, safeName)).use { it.write(bytes) }
                }
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "File tersimpan: $safeName", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "Gagal menyimpan file: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    @Suppress("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        splashStartedAt = android.os.SystemClock.uptimeMillis()
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = true
        webView.addJavascriptInterface(DownloadBridge(), "FINTRACKBridge")
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                dismissSplashWhenReady()
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileChooserCallback?.onReceiveValue(null)
                fileChooserCallback = filePathCallback
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/json", "text/plain"))
                }
                return try {
                    startActivityForResult(intent, fileChooserRequestCode)
                    true
                } catch (e: Exception) {
                    fileChooserCallback?.onReceiveValue(null)
                    fileChooserCallback = null
                    Toast.makeText(this@MainActivity, "Tidak dapat membuka pemilih file", Toast.LENGTH_LONG).show()
                    false
                }
            }
        }
        // Draw the system status bar over the app surface with no opaque status-bar strip.
        window.statusBarColor = Color.TRANSPARENT
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(16, 45, 37))
            setOnApplyWindowInsetsListener { view, insets ->
                view.setPadding(0, insets.systemWindowInsetTop, 0, 0)
                insets
            }
        }
        rootLayout.addView(webView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        showLaunchSplash()
        setContentView(rootLayout)
        if (savedInstanceState == null) {
            webView.loadUrl("file:///android_asset/index.html")
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    private fun showLaunchSplash() {
        val overlay = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(7, 29, 22), Color.rgb(16, 60, 45), Color.rgb(9, 37, 27))
            )
        }
        val content = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val greeting = TextView(this).apply {
            text = "Hello."
            setTextColor(Color.rgb(247, 248, 242))
            textSize = 49f
            letterSpacing = -.045f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            alpha = 0f
            translationY = dp(12).toFloat()
        }
        val name = TextView(this).apply {
            text = "Artha."
            setTextColor(Color.WHITE)
            textSize = 48f
            letterSpacing = -.055f
            typeface = Typeface.create("sans-serif", Typeface.BOLD_ITALIC)
            gravity = Gravity.CENTER
            alpha = 0f
            scaleX = .96f
            scaleY = .96f
        }
        val tagline = TextView(this).apply {
            text = "PERSONAL FINANCE"
            setTextColor(Color.rgb(185, 211, 196))
            textSize = 10f
            letterSpacing = .24f
            gravity = Gravity.CENTER
            alpha = 0f
            translationY = dp(8).toFloat()
        }
        content.addView(greeting, android.widget.LinearLayout.LayoutParams(-2, dp(76)))
        content.addView(name, android.widget.LinearLayout.LayoutParams(-2, dp(76)))
        content.addView(tagline, android.widget.LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(5) })
        overlay.addView(content, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        rootLayout.addView(overlay, FrameLayout.LayoutParams(-1, -1))
        splashOverlay = overlay

        greeting.animate().alpha(1f).translationY(0f).setStartDelay(100).setDuration(620)
            .setInterpolator(DecelerateInterpolator()).start()

        val greetings = listOf("Halo.", "مرحبا.", "Bonjour.")
        greetings.forEachIndexed { index, word ->
            val delay = 720L + index * 680L
            greeting.postDelayed({
                greeting.animate().alpha(0f).translationY(-dp(8).toFloat()).setDuration(220)
                    .withEndAction {
                        greeting.text = word
                        greeting.translationY = dp(10).toFloat()
                        greeting.animate().alpha(1f).translationY(0f).setDuration(360)
                            .setInterpolator(DecelerateInterpolator()).start()
                    }.start()
            }, delay)
        }
        greeting.postDelayed({
            greeting.animate().alpha(0f).setDuration(240).withEndAction {
                greeting.visibility = View.GONE
                name.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(650)
                    .setInterpolator(DecelerateInterpolator()).start()
                tagline.animate().alpha(1f).translationY(0f).setStartDelay(180).setDuration(500)
                    .setInterpolator(DecelerateInterpolator()).start()
            }.start()
        }, 2820L)
    }

    private fun dismissSplashWhenReady() {
        val overlay = splashOverlay ?: return
        val elapsed = android.os.SystemClock.uptimeMillis() - splashStartedAt
        val delay = (4100L - elapsed).coerceAtLeast(0L)
        overlay.postDelayed({
            overlay.animate().alpha(0f).setDuration(520).setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    rootLayout.removeView(overlay)
                    splashOverlay = null
                }.start()
        }, delay)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == fileChooserRequestCode) {
            val result = if (resultCode == RESULT_OK) {
                data?.data?.let { arrayOf(it) }
            } else null
            fileChooserCallback?.onReceiveValue(result)
            fileChooserCallback = null
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        fileChooserCallback?.onReceiveValue(null)
        fileChooserCallback = null
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
