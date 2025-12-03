package com.glinet.configurator.domain.model

/**
 * Represents the type of VPN service.
 */
enum class VpnType {
    /**
     * OpenVPN service
     */
    OPENVPN,

    /**
     * WireGuard service
     */
    WIREGUARD,

    /**
     * L2TP/IPSec service
     */
    L2TP,

    /**
     * PPTP (Point-to-Point Tunneling Protocol)
     */
    PPTP,

    /**
     * IKEv2 service
     */
    IKEV2
}

/**
 * Represents the VPN protocol version.
 */
enum class VpnProtocol {
    /**
     * OpenVPN protocol (uses TCP/UDP)
     */
    OPENVPN_UDP,

    /**
     * OpenVPN protocol over TCP
     */
    OPENVPN_TCP,

    /**
     * WireGuard protocol
     */
    WIREGUARD,

    /**
     * L2TP protocol
     */
    L2TP,

    /**
     * PPTP protocol
     */
    PPTP,

    /**
     * IKEv2 protocol
     */
    IKEV2
}

/**
 * Represents the encryption level for VPN connections.
 */
enum class EncryptionLevel {
    /**
     * Low encryption
     */
    LOW,

    /**
     * Medium encryption
     */
    MEDIUM,

    /**
     * High encryption (default)
     */
    HIGH,

    /**
     * Maximum encryption
     */
    MAXIMUM
}

/**
 * Represents OpenVPN specific configuration.
 *
 * @param caCert The CA certificate content
 * @param clientCert The client certificate content
 * @param clientKey The client key content
 * @param tlsAuth The TLS authentication key (optional)
 * @param cipher The cipher algorithm to use
 * @param compression The compression method (lz4, snappy, none, etc.)
 */
data class OpenVpnConfig(
    val caCert: String,
    val clientCert: String,
    val clientKey: String,
    val tlsAuth: String = "",
    val cipher: String = "AES-128-CBC",
    val compression: String = "lz4"
)

/**
 * Represents WireGuard specific configuration.
 *
 * @param privateKey The WireGuard private key
 * @param address The IP address to assign to this peer
 * @param dns The DNS servers to use (comma-separated)
 * @param publicKey The server's public key
 * @param endpoint The VPN server endpoint (address:port)
 * @param allowedIps The IP ranges allowed through the tunnel
 * @param preSharedKey Optional pre-shared key for additional security
 */
data class WireGuardConfig(
    val privateKey: String,
    val address: String,
    val dns: String = "1.1.1.1",
    val publicKey: String,
    val endpoint: String,
    val allowedIps: String = "0.0.0.0/0",
    val preSharedKey: String = ""
)

/**
 * Represents L2TP/IPSec specific configuration.
 *
 * @param username The username for authentication
 * @param password The password for authentication
 * @param presharedKey The IPSec pre-shared key
 */
data class L2tpConfig(
    val username: String,
    val password: String,
    val presharedKey: String
)

/**
 * Represents PPTP specific configuration.
 *
 * @param username The username for authentication
 * @param password The password for authentication
 * @param encryptionLevel The encryption level to use
 */
data class PptpConfig(
    val username: String,
    val password: String,
    val encryptionLevel: EncryptionLevel = EncryptionLevel.HIGH
)

/**
 * Represents IKEv2 specific configuration.
 *
 * @param username The username for authentication
 * @param password The password for authentication
 * @param serverId The server ID string
 */
data class IkEv2Config(
    val username: String,
    val password: String,
    val serverId: String
)

/**
 * Represents the complete VPN configuration.
 *
 * @param vpnType The type of VPN service to use
 * @param isEnabled Whether VPN is enabled
 * @param vpnProtocol The specific VPN protocol
 * @param server The VPN server address or hostname
 * @param port The VPN server port
 * @param username Optional username for authentication (protocol-specific)
 * @param password Optional password for authentication (protocol-specific)
 * @param encryptionLevel The encryption level
 * @param autoStart Whether to automatically start the VPN connection
 * @param killSwitch Whether to enable kill switch (block all traffic if VPN disconnects)
 * @param openVpnConfig OpenVPN specific configuration (if VPN type is OPENVPN)
 * @param wireGuardConfig WireGuard specific configuration (if VPN type is WIREGUARD)
 * @param l2tpConfig L2TP specific configuration (if VPN type is L2TP)
 * @param pptpConfig PPTP specific configuration (if VPN type is PPTP)
 * @param ikEv2Config IKEv2 specific configuration (if VPN type is IKEV2)
 */
data class VpnConfig(
    val vpnType: VpnType = VpnType.OPENVPN,
    val isEnabled: Boolean = false,
    val vpnProtocol: VpnProtocol = VpnProtocol.OPENVPN_UDP,
    val server: String = "",
    val port: Int = 1194,
    val username: String = "",
    val password: String = "",
    val encryptionLevel: EncryptionLevel = EncryptionLevel.HIGH,
    val autoStart: Boolean = false,
    val killSwitch: Boolean = false,
    val openVpnConfig: OpenVpnConfig? = null,
    val wireGuardConfig: WireGuardConfig? = null,
    val l2tpConfig: L2tpConfig? = null,
    val pptpConfig: PptpConfig? = null,
    val ikEv2Config: IkEv2Config? = null
) {
    init {
        require(server.isNotEmpty()) { "VPN server must not be empty" }
        require(port in 1..65535) { "VPN port must be between 1 and 65535, got $port" }
    }

    /**
     * Validates that the configuration is complete and consistent with the selected VPN type.
     *
     * @return true if the configuration is valid
     */
    fun isValid(): Boolean {
        if (!isEnabled) return true

        return when (vpnType) {
            VpnType.OPENVPN -> openVpnConfig != null &&
                    openVpnConfig.caCert.isNotEmpty() &&
                    openVpnConfig.clientCert.isNotEmpty() &&
                    openVpnConfig.clientKey.isNotEmpty()

            VpnType.WIREGUARD -> wireGuardConfig != null &&
                    wireGuardConfig.privateKey.isNotEmpty() &&
                    wireGuardConfig.publicKey.isNotEmpty() &&
                    wireGuardConfig.endpoint.isNotEmpty()

            VpnType.L2TP -> l2tpConfig != null &&
                    l2tpConfig.username.isNotEmpty() &&
                    l2tpConfig.password.isNotEmpty() &&
                    l2tpConfig.presharedKey.isNotEmpty()

            VpnType.PPTP -> pptpConfig != null &&
                    pptpConfig.username.isNotEmpty() &&
                    pptpConfig.password.isNotEmpty()

            VpnType.IKEV2 -> ikEv2Config != null &&
                    ikEv2Config.username.isNotEmpty() &&
                    ikEv2Config.password.isNotEmpty() &&
                    ikEv2Config.serverId.isNotEmpty()
        }
    }

    /**
     * Returns a human-readable description of the VPN configuration.
     */
    fun getDisplayText(): String {
        if (!isEnabled) return "VPN Disabled"
        return "$vpnType - $server:$port"
    }

    /**
     * Returns the appropriate protocol string for the VPN connection.
     */
    fun getProtocolString(): String = when (vpnProtocol) {
        VpnProtocol.OPENVPN_UDP -> "openvpn-udp"
        VpnProtocol.OPENVPN_TCP -> "openvpn-tcp"
        VpnProtocol.WIREGUARD -> "wireguard"
        VpnProtocol.L2TP -> "l2tp"
        VpnProtocol.PPTP -> "pptp"
        VpnProtocol.IKEV2 -> "ikev2"
    }

    /**
     * Returns the default port for the selected VPN type.
     */
    companion object {
        fun getDefaultPort(vpnType: VpnType): Int = when (vpnType) {
            VpnType.OPENVPN -> 1194
            VpnType.WIREGUARD -> 51820
            VpnType.L2TP -> 1701
            VpnType.PPTP -> 1723
            VpnType.IKEV2 -> 500
        }
    }
}
