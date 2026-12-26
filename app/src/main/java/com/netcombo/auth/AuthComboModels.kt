package com.netcombo.auth

enum class ConnectorType(val label: String) {
    ETHERNET("Ethernet (LAN)"),
    WIFI("Wi-Fi"),
    CELLULAR("Seluler (4G/5G)"),
    VPN("VPN Tunnel"),
    PROXY("Proxy HTTP"),
    USB("Tethering USB")
}

data class AuthCombinationRule(
    val code: String,
    val title: String,
    val requiredConnectors: Set<ConnectorType>,
    val description: String,
    val riskLevel: String = "Standar"
)

data class AuthRuleStatus(
    val rule: AuthCombinationRule,
    val isActive: Boolean,
    val matchedConnectors: Set<ConnectorType>,
    val missingConnectors: Set<ConnectorType>,
    val lastChanged: String
)

data class AuthEventLog(
    val timestamp: String,
    val code: String,
    val status: String,
    val message: String
)

object DefaultAuthRules {
    val rules = listOf(
        AuthCombinationRule(
            code = "AUTH-LAN-VPN",
            title = "Otorisasi Kantor Utama",
            requiredConnectors = setOf(ConnectorType.ETHERNET, ConnectorType.VPN),
            description = "Koneksi kabel LAN terproteksi tunnel VPN.",
            riskLevel = "Aman"
        ),
        AuthCombinationRule(
            code = "AUTH-WIFI-VPN",
            title = "Otorisasi Mobile Terenkripsi",
            requiredConnectors = setOf(ConnectorType.WIFI, ConnectorType.VPN),
            description = "Akses nirkabel dengan enkripsi VPN aktif.",
            riskLevel = "Aman"
        ),
        AuthCombinationRule(
            code = "AUTH-DUAL-LINK",
            title = "Kombinasi Redundan LAN + Wi-Fi",
            requiredConnectors = setOf(ConnectorType.ETHERNET, ConnectorType.WIFI),
            description = "Dua jalur fisik aktif bersamaan (pantau konflik routing).",
            riskLevel = "Peringatan"
        ),
        AuthCombinationRule(
            code = "AUTH-DOUBLE-HOP",
            title = "Otorisasi Double-Hop",
            requiredConnectors = setOf(ConnectorType.VPN, ConnectorType.PROXY),
            description = "Trafik melewati VPN dan Proxy sekaligus.",
            riskLevel = "Peringatan"
        ),
        AuthCombinationRule(
            code = "AUTH-CELL-FAILOVER",
            title = "Otorisasi Cadangan Seluler",
            requiredConnectors = setOf(ConnectorType.CELLULAR),
            description = "Jalur cadangan darurat berbasis kuota operator.",
            riskLevel = "Sedang"
        ),
        AuthCombinationRule(
            code = "AUTH-USB-BACKUP",
            title = "Otorisasi Tethering Darurat",
            requiredConnectors = setOf(ConnectorType.USB),
            description = "Akses melalui koneksi tethering USB perangkat lain.",
            riskLevel = "Sedang"
        )
    )
}
