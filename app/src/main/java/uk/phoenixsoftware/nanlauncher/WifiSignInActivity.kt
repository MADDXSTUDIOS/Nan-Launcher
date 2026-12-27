package uk.phoenixsoftware.nanlauncher

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.Gravity
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlin.concurrent.thread

/** Shows the Wi-Fi's own sign-in page, and closes itself once the internet works. */
class WifiSignInActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var cm: ConnectivityManager
    private var network: Network? = null
    @Volatile private var checking = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cm = getSystemService(ConnectivityManager::class.java)
        network = findWifi()
        if (network == null) { finish(); return }
        // The page has to go over this Wi-Fi even though Android thinks it has no internet yet.
        cm.bindProcessToNetwork(network)

        val ui = Ui(this)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            setBackgroundColor(Color.WHITE)
            webViewClient = object : WebViewClient() {
                // Web pages only: no links that open other apps.
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    request.url.scheme != "http" && request.url.scheme != "https"
            }
        }
        val bar = ui.row().apply {
            addView(ui.text("Wi-Fi sign-in", 40, bold = true), ui.lp(0, Ui.WRAP, 1f))
            addView(ui.button("Try again", 30, Ui.NAVY, Color.WHITE, 40, border = Ui.SOFT) { load() }, ui.lp(Ui.WRAP, 80, r = 16))
            addView(ui.button("Go back", 30, Color.WHITE, Ui.NAVY, 40) { finish() }, ui.lp(Ui.WRAP, 80))
        }
        setContentView(ui.column(Gravity.CENTER_HORIZONTAL).apply {
            setBackgroundColor(Ui.NAVY)
            fitsSystemWindows = true
            addView(bar, ui.lp(Ui.MATCH, 88, l = 36, t = 24, r = 36, b = 20))
            addView(web, ui.lp(Ui.MATCH, 0, 1f, l = 24, r = 24, b = 24))
        })
        load()
    }

    private fun load() = web.loadUrl(Wifi.CHECK_URL)

    private fun findWifi(): Network? = cm.allNetworksSafe().firstOrNull {
        cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }

    @Suppress("DEPRECATION")
    private fun ConnectivityManager.allNetworksSafe(): Array<Network> = allNetworks

    override fun onResume() {
        super.onResume()
        val n = network ?: return
        checking = true
        thread(name = "wifi-check") {
            while (checking) {
                if (Wifi.works(n)) {
                    runOnUiThread { if (!isFinishing) done(n) }
                    return@thread
                }
                Thread.sleep(3000)
            }
        }
    }

    private fun done(n: Network) {
        Wifi.signedIn = n
        cm.reportNetworkConnectivity(n, true) // tells Android to look again
        finish()
    }

    override fun onPause() {
        checking = false
        super.onPause()
    }

    override fun onDestroy() {
        cm.bindProcessToNetwork(null)
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else finish()
    }
}
