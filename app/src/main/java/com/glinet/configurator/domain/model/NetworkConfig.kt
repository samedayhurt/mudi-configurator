package com.glinet.configurator.domain.model

/**
 * Represents the transmit power level for wireless networks.
 */
enum class TransmitPower(val value: Int, val description: String) {
    /**
     * High transmission power (maximum)
     */
    HIGH(3, "High (Maximum)"),

    /**
     * Medium transmission power
     */
    MEDIUM(2, "Medium"),

    /**
     * Low transmission power
     */
    LOW(1, "Low"),

    /**
     * Lowest transmission power
     */
    LOWEST(0, "Lowest");

    companion object {
        /**
         * Gets the TransmitPower from its integer value.
         *
         * @param value The integer value
         * @return The corresponding TransmitPower or HIGH if not found
         */
        fun fromValue(value: Int): TransmitPower = values().find { it.value == value } ?: HIGH
    }
}

/**
 * Represents the network band for wireless communications.
 */
enum class WifiBand {
    /**
     * 2.4 GHz WiFi band
     */
    BAND_2_4GHZ,

    /**
     * 5 GHz WiFi band
     */
    BAND_5GHZ,

    /**
     * 6 GHz WiFi band (WiFi 6E)
     */
    BAND_6GHZ
}

/**
 * Represents a single WiFi network configuration.
 *
 * @param ssid The network name (SSID)
 * @param password The network password
 * @param band The frequency band
 * @param channel The WiFi channel number
 * @param transmitPower The transmission power level
 * @param isEnabled Whether this network is enabled
 * @param isHidden Whether the SSID is hidden
 * @param encryptionType The encryption method (WPA2, WPA3, etc.)
 */
data class WifiConfig(
    val ssid: String,
    val password: String = "",
    val band: WifiBand,
    val channel: Int = 0,
    val transmitPower: TransmitPower = TransmitPower.HIGH,
    val isEnabled: Boolean = true,
    val isHidden: Boolean = false,
    val encryptionType: String = "WPA2"
) {
    init {
        require(ssid.isNotEmpty()) { "SSID must not be empty" }
        require(ssid.length <= 32) { "SSID must not exceed 32 characters" }
        if (password.isNotEmpty()) {
            require(password.length >= 8) { "Password must be at least 8 characters" }
            require(password.length <= 63) { "Password must not exceed 63 characters" }
        }
        require(channel in 0..165 || channel == 0) { "Invalid WiFi channel: $channel" }
    }

    /**
     * Returns whether this configuration is valid for connection.
     */
    fun isValidForConnection(): Boolean = isEnabled && ssid.isNotEmpty() && password.isNotEmpty()
}

/**
 * Represents the Ethernet interface configuration.
 *
 * @param macAddress The MAC address of the interface
 * @param ipAddress The IP address (or null for DHCP)
 * @param subnetMask The subnet mask
 * @param gateway The default gateway
 * @param isDhcpEnabled Whether DHCP is enabled
 */
data class EthernetConfig(
    val macAddress: MacAddress? = null,
    val ipAddress: String? = null,
    val subnetMask: String = "255.255.255.0",
    val gateway: String = "192.168.8.1",
    val isDhcpEnabled: Boolean = true
) {
    init {
        if (!isDhcpEnabled) {
            require(!ipAddress.isNullOrEmpty()) { "Static IP must be provided when DHCP is disabled" }
        }
    }
}

/**
 * Represents the complete network configuration for a router.
 *
 * @param wifi2_4Ghz Configuration for 2.4 GHz WiFi network (or null to disable)
 * @param wifi5Ghz Configuration for 5 GHz WiFi network (or null to disable)
 * @param wifi6Ghz Configuration for 6 GHz WiFi network (or null to disable)
 * @param ethernet Ethernet interface configuration
 * @param hostname The hostname of the router
 * @param domainName The domain name for DHCP clients
 * @param enabledIpv6 Whether IPv6 is enabled
 * @param ipv6Prefix The IPv6 prefix (if IPv6 is enabled)
 */
data class NetworkConfig(
    val wifi2_4Ghz: WifiConfig? = null,
    val wifi5Ghz: WifiConfig? = null,
    val wifi6Ghz: WifiConfig? = null,
    val ethernet: EthernetConfig = EthernetConfig(),
    val hostname: String = "glinet",
    val domainName: String = "lan",
    val enabledIpv6: Boolean = false,
    val ipv6Prefix: String = "fd00::/60"
) {
    init {
        require(hostname.isNotEmpty()) { "Hostname must not be empty" }
        require(hostname.length <= 63) { "Hostname must not exceed 63 characters" }
        require(domainName.isNotEmpty()) { "Domain name must not be empty" }
    }

    /**
     * Returns the count of enabled WiFi networks.
     */
    fun getEnabledWifiNetworkCount(): Int {
        var count = 0
        if (wifi2_4Ghz?.isEnabled == true) count++
        if (wifi5Ghz?.isEnabled == true) count++
        if (wifi6Ghz?.isEnabled == true) count++
        return count
    }

    /**
     * Gets the primary WiFi network configuration (preferring 5GHz, then 2.4GHz).
     */
    fun getPrimaryWifiNetwork(): WifiConfig? {
        return when {
            wifi5Ghz?.isEnabled == true -> wifi5Ghz
            wifi2_4Ghz?.isEnabled == true -> wifi2_4Ghz
            wifi6Ghz?.isEnabled == true -> wifi6Ghz
            else -> null
        }
    }

    /**
     * Returns true if at least one WiFi network is enabled.
     */
    fun hasEnabledWifi(): Boolean = getEnabledWifiNetworkCount() > 0

    /**
     * Returns true if dual-band WiFi is configured and enabled.
     */
    fun isDualBandEnabled(): Boolean {
        val enabledNetworks = getEnabledWifiNetworkCount()
        return enabledNetworks >= 2
    }
}
