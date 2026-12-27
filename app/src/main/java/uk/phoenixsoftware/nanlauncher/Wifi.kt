package uk.phoenixsoftware.nanlauncher

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL

/** Watches the Wi-Fi and notices when it wants someone to sign in. */
class Wifi(c: Context, private val onChange: () -> Unit) {
    private val cm = c.getSystemService(ConnectivityManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var registered = false

    /** The Wi-Fi network waiting for a sign-in, if there is one. */
    var needsSignIn: Network? = null
        private set

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            main.post {
                val valid = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                val portal = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
                if (valid || !portal) { if (signedIn == network) signedIn = null }
                set(if (portal && !valid) network else null, valid)
            }
        }

        override fun onLost(network: Network) {
            main.post {
                if (signedIn == network) signedIn = null
                set(null, false)
            }
        }
    }

    private var working = false

    /** Only speaks up on a real change: signal strength updates come through here constantly. */
    private fun set(n: Network?, valid: Boolean) {
        if (n == needsSignIn && valid == working) return
        needsSignIn = n
        working = valid
        onChange()
    }

    fun start() {
        if (registered) return
        cm.registerNetworkCallback(
            NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), callback
        )
        registered = true
    }

    fun stop() {
        if (registered) cm.unregisterNetworkCallback(callback)
        registered = false
    }

    /** True when the TV buttons should give way to the sign-in screen. */
    fun blocked(): Boolean = needsSignIn != null && needsSignIn != signedIn && !online()

    /** Working internet of any sort, a SIM included. */
    fun online(): Boolean = cm.getNetworkCapabilities(cm.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

    companion object {
        const val CHECK_URL = "http://connectivitycheck.gstatic.com/generate_204"

        /** Just signed in through our page; Android can take a moment to notice. */
        var signedIn: Network? = null

        /** Asks the real internet for an empty reply. A sign-in page gets in the way of it. Not for the main thread. */
        fun works(n: Network): Boolean = try {
            val con = n.openConnection(URL(CHECK_URL)) as HttpURLConnection
            con.instanceFollowRedirects = false
            con.connectTimeout = 4000
            con.readTimeout = 4000
            con.useCaches = false
            try { con.responseCode == 204 } finally { con.disconnect() }
        } catch (e: Exception) {
            false
        }
    }
}
