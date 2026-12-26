package com.netcombo.auth

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

class NetworkComboMonitor(context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _portalState = MutableStateFlow(WifiPortalState())
    val portalState: StateFlow<WifiPortalState> = _portalState.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetworkState()
        override fun onLost(network: Network) = refreshNetworkState()
        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) = refreshNetworkState()
    }

    fun start() {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        try {
            connectivityManager.registerNetworkCallback(request, networkCallback)
        } catch (_: SecurityException) {
            // Izin dibatasi perangkat
        }
        refreshNetworkState()
    }

    fun stop() {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: IllegalArgumentException) {
            // Callback belum terdaftar
        }
        scope.cancel()
    }

    fun refreshNetworkState() {
        var wifiConnected = false
        var captivePortal = false
        var validated = false

        @Suppress("DEPRECATION")
        for (network in connectivityManager.allNetworks) {
            val caps = connectivityManager.getNetworkCapabilities(network) ?: continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                wifiConnected = true
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) {
                    captivePortal = true
                }
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                    validated = true
                }
            }
        }

        val initialText = when {
            !wifiConnected -> "Wi-Fi tidak tersambung"
            captivePortal -> "Captive Portal terdeteksi — perlu login kode"
            validated -> "Wi-Fi tersambung & akses internet aktif"
            else -> "Wi-Fi tersambung, memeriksa halaman login..."
        }

        _portalState.value = _portalState.value.copy(
            isWifiConnected = wifiConnected,
            hasCaptivePortal = captivePortal,
            isInternetValidated = validated,
            statusText = initialText
        )

        if (wifiConnected) {
            probePortalRedirect()
        }
    }

    private fun probePortalRedirect() {
        scope.launch {
            try {
                val url = URL("http://connectivitycheck.gstatic.com/generate_204")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 4000
                    readTimeout = 4000
                    requestMethod = "GET"
                }
                conn.connect()
                val code = conn.responseCode
                val location = conn.getHeaderField("Location")
                conn.disconnect()

                if (code in 300..399 && !location.isNullOrBlank()) {
                    _portalState.value = _portalState.value.copy(
                        hasCaptivePortal = true,
                        isInternetValidated = false,
                        portalUrl = location,
                        statusText = "Login dibutuhkan — diarahkan ke portal"
                    )
                } else if (code == 204) {
                    _portalState.value = _portalState.value.copy(
                        hasCaptivePortal = false,
                        isInternetValidated = true,
                        statusText = "Internet aktif (tidak ada halaman login)"
                    )
                }
            } catch (_: Exception) {
                // Abaikan jika gagal memeriksa saat transisi Wi-Fi
            }
        }
    }
}
