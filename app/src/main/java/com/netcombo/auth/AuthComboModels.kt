package com.netcombo.auth

enum class VoucherStatus(val label: String) {
    BELUM_AKTIF("Belum Aktif"),
    AKTIF("Aktif"),
    KEDALUWARSA("Kedaluwarsa")
}

data class VoucherItem(
    val id: Long,
    val code: String,
    val note: String,
    val status: VoucherStatus,
    val updatedAt: String
)

data class WifiPortalState(
    val isWifiConnected: Boolean = false,
    val hasCaptivePortal: Boolean = false,
    val isInternetValidated: Boolean = false,
    val portalUrl: String = "http://connectivitycheck.gstatic.com/generate_204",
    val statusText: String = "Memeriksa koneksi Wi-Fi..."
)
