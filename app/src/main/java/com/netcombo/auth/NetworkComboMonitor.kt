package com.netcombo.auth

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NetworkComboMonitor(context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _activeConnectors = MutableStateFlow<Set<ConnectorType>>(emptySet())
    val activeConnectors: StateFlow<Set<ConnectorType>> = _activeConnectors.asStateFlow()

    private val _ruleStatuses = MutableStateFlow<List<AuthRuleStatus>>(emptyList())
    val ruleStatuses: StateFlow<List<AuthRuleStatus>> = _ruleStatuses.asStateFlow()

    private val _eventLogs = MutableStateFlow<List<AuthEventLog>>(emptyList())
    val eventLogs: StateFlow<List<AuthEventLog>> = _eventLogs.asStateFlow()

    private val previousActiveMap = mutableMapOf<String, Boolean>()
    private var rules: List<AuthCombinationRule> = DefaultAuthRules.rules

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
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            connectivityManager.registerNetworkCallback(request, networkCallback)
        } catch (_: SecurityException) {
            // Izin jaringan dibatasi perangkat
        }
        refreshNetworkState()
    }

    fun stop() {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: IllegalArgumentException) {
            // Callback belum terdaftar
        }
    }

    fun refreshNetworkState() {
        val detected = mutableSetOf<ConnectorType>()
        @Suppress("DEPRECATION")
        val allNetworks = connectivityManager.allNetworks

        for (network in allNetworks) {
            val caps = connectivityManager.getNetworkCapabilities(network) ?: continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                detected.add(ConnectorType.ETHERNET)
            }
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                detected.add(ConnectorType.WIFI)
            }
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                detected.add(ConnectorType.CELLULAR)
            }
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                detected.add(ConnectorType.VPN)
            }
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_USB)) {
                detected.add(ConnectorType.USB)
            }
        }

        val proxyHost = System.getProperty("http.proxyHost")
        if (!proxyHost.isNullOrBlank()) {
            detected.add(ConnectorType.PROXY)
        }

        _activeConnectors.value = detected
        evaluateRules(detected)
    }

    private fun evaluateRules(activeSet: Set<ConnectorType>) {
        val now = timeFormat.format(Date())
        val updatedLogs = _eventLogs.value.toMutableList()

        val statuses = rules.map { rule ->
            val matched = rule.requiredConnectors.intersect(activeSet)
            val missing = rule.requiredConnectors.subtract(activeSet)
            val isActive = missing.isEmpty()
            val prev = previousActiveMap[rule.code]

            if (prev == null || prev != isActive) {
                previousActiveMap[rule.code] = isActive
                val statusText = if (isActive) "AKTIF" else "TIDAK AKTIF"
                val detail = if (isActive) {
                    "Semua penghubung terpenuhi: ${matched.joinToString { it.label }}"
                } else {
                    "Menunggu penghubung: ${missing.joinToString { it.label }}"
                }
                updatedLogs.add(
                    0,
                    AuthEventLog(
                        timestamp = now,
                        code = rule.code,
                        status = statusText,
                        message = detail
                    )
                )
            }

            AuthRuleStatus(
                rule = rule,
                isActive = isActive,
                matchedConnectors = matched,
                missingConnectors = missing,
                lastChanged = now
            )
        }

        _ruleStatuses.value = statuses
        _eventLogs.value = updatedLogs.take(100)
    }
}
