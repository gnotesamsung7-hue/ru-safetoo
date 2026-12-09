package com.xppower.rusafetoo

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

/**
 * RU-SAFETOO is a thin native wrapper around the live RU-SAFETOO Claude artifact.
 *
 * It intentionally does NOT bundle a local copy of the app's HTML. The Checklist, Incident
 * Report, and Safety & Sustainability Observation tabs all share data across every Safety
 * Champion's phone through the Claude artifact platform's `window.claude.use("db")`
 * capability — that only exists when the page is actually served from claude.ai. A bundled
 * offline copy would silently fall back to local-only mode with nothing shared. See NOTES.md.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var splash: LinearLayout

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        webView = findViewById(R.id.webview)
        splash = findViewById(R.id.splash)
        findViewById<TextView>(R.id.splash_version).text = "v${BuildConfig.VERSION_NAME}"

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.databaseEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (splash.visibility != LinearLayout.GONE) {
                    splash.animate().alpha(0f).setDuration(250).withEndAction {
                        splash.visibility = LinearLayout.GONE
                    }.start()
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request == null || request.isForMainFrame) {
                    webView.loadUrl("file:///android_asset/offline.html")
                }
            }
        }

        webView.loadUrl(getString(R.string.artifact_url))
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_reload -> {
                splash.alpha = 1f
                splash.visibility = LinearLayout.VISIBLE
                webView.loadUrl(getString(R.string.artifact_url))
                true
            }
            R.id.action_share -> {
                shareApp()
                true
            }
            R.id.action_about -> {
                showAbout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun shareApp() {
        val url = getString(R.string.download_url)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
            putExtra(
                Intent.EXTRA_TEXT,
                "${getString(R.string.app_name)} (v${BuildConfig.VERSION_NAME}) — download: $url"
            )
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share_title)))
    }

    private fun showAbout() {
        val view = layoutInflater.inflate(R.layout.dialog_about, null)
        view.findViewById<TextView>(R.id.about_version).text = "Version ${BuildConfig.VERSION_NAME}"
        AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
