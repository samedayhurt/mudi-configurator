package com.glinet.configurator.core.config

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the current configuration settings to be applied to the router.
 * This is a singleton that allows sharing configuration between Settings and Orchestrator screens.
 */
@Singleton
class ConfigurationHolder @Inject constructor() {

    // Configuration to be applied (new configuration)
    private val _configuration = MutableStateFlow<RouterConfiguration?>(null)
    val configuration: StateFlow<RouterConfiguration?> = _configuration.asStateFlow()

    // Current configuration from the router (before changes)
    private val _currentRouterConfiguration = MutableStateFlow<RouterConfiguration?>(null)
    val currentRouterConfiguration: StateFlow<RouterConfiguration?> = _currentRouterConfiguration.asStateFlow()

    /**
     * Set the configuration to be applied
     */
    fun setConfiguration(config: RouterConfiguration) {
        _configuration.value = config
    }

    /**
     * Clear the configuration after it's been applied
     */
    fun clearConfiguration() {
        _configuration.value = null
    }

    /**
     * Get the current configuration
     */
    fun getConfiguration(): RouterConfiguration? = _configuration.value

    /**
     * Set the current router configuration (pulled from the router)
     */
    fun setCurrentRouterConfiguration(config: RouterConfiguration) {
        _currentRouterConfiguration.value = config
    }

    /**
     * Clear the current router configuration
     */
    fun clearCurrentRouterConfiguration() {
        _currentRouterConfiguration.value = null
    }

    /**
     * Get the current router configuration
     */
    fun getCurrentRouterConfiguration(): RouterConfiguration? = _currentRouterConfiguration.value
}

/**
 * Data class containing all router configuration settings
 */
data class RouterConfiguration(
    // Network Settings
    val ssidEnabled: Boolean = false,
    val ssidName: String = "",
    val ssidPassword: String = "",
    val hideSSID: Boolean = false,

    // DNS Settings
    val dnsEnabled: Boolean = false,
    val primaryDns: String = "",
    val secondaryDns: String = "",

    // MAC Settings
    val macRandomizationEnabled: Boolean = false,
    val wanMac: String = "",
    val radio0Mac: String = "",  // 2.4GHz radio MAC
    val radio1Mac: String = "",  // 5GHz radio MAC
    val wirelessMacEnabled: Boolean = false,

    // Radio Settings
    val radio0Enabled: Boolean = true,   // 2.4GHz radio enable/disable
    val radio1Enabled: Boolean = true,   // 5GHz radio enable/disable
    val radio0TxPower: Int = 17,         // 2.4GHz TX power in dBm
    val radio1TxPower: Int = 17,         // 5GHz TX power in dBm

    // Hostname Settings
    val hostnameEnabled: Boolean = false,
    val hostname: String = "",

    // Firewall Settings
    val disableIpv6: Boolean = false,
    val installLuci: Boolean = false,
    val blockInboundWan: Boolean = false,
    val ttlBypassEnabled: Boolean = false,
    val ttlValue: Int = 65,

    // Package Removal - Telemetry & Cloud Services
    val removeGlCloud: Boolean = false,
    val removeGlMqtt: Boolean = false,
    val removeGlRtty: Boolean = false,
    val removeGlTraffic: Boolean = false,
    val removeGlBigdata: Boolean = false,
    val removeGlUpload: Boolean = false,
    val removeGlSdk4Cloud: Boolean = false,

    // Package Removal - Network Services
    val removeGlDdns: Boolean = false,
    val removeGlS2s: Boolean = false,
    val removeGlTertf: Boolean = false,
    val removeGlGps: Boolean = false,
    val removeGlSiderouter: Boolean = false,

    // VPN Settings
    val vpnProtocol: String = "NONE",
    val vpnConfigPath: String = "",
    val vpnConfigContent: String = "",
    val vpnKillSwitch: Boolean = false,

    // BlueMerle Settings
    val installBlueMerle: Boolean = false,
    val blueMerleSource: String = "GITHUB_LATEST",
    val blueMerleVersion: String = "latest",
    val changeImei: Boolean = false,
    val newImei: String = "",

    // Firmware Settings
    val upgradeFirmware: Boolean = false,
    val firmwareUrl: String = "",
    val firmwareSource: String = "NONE",
    val firmwareKeepConfig: Boolean = false
) {
    companion object {
        /**
         * Create RouterConfiguration from a Map (for backward compatibility)
         */
        fun fromMap(map: Map<String, Any>): RouterConfiguration {
            return RouterConfiguration(
                ssidEnabled = map["ssidEnabled"] as? Boolean ?: false,
                ssidName = map["ssidName"] as? String ?: "",
                ssidPassword = map["ssidPassword"] as? String ?: "",
                hideSSID = map["hideSSID"] as? Boolean ?: false,
                dnsEnabled = map["dnsEnabled"] as? Boolean ?: false,
                primaryDns = map["primaryDns"] as? String ?: "",
                secondaryDns = map["secondaryDns"] as? String ?: "",
                macRandomizationEnabled = map["macRandomizationEnabled"] as? Boolean ?: false,
                wanMac = map["wanMac"] as? String ?: "",
                radio0Mac = map["radio0Mac"] as? String ?: "",
                radio1Mac = map["radio1Mac"] as? String ?: "",
                wirelessMacEnabled = map["wirelessMacEnabled"] as? Boolean ?: false,
                radio0Enabled = map["radio0Enabled"] as? Boolean ?: true,
                radio1Enabled = map["radio1Enabled"] as? Boolean ?: true,
                radio0TxPower = map["radio0TxPower"] as? Int ?: 17,
                radio1TxPower = map["radio1TxPower"] as? Int ?: 17,
                hostnameEnabled = map["hostnameEnabled"] as? Boolean ?: false,
                hostname = map["hostname"] as? String ?: "",
                disableIpv6 = map["disableIpv6"] as? Boolean ?: false,
                installLuci = map["installLuci"] as? Boolean ?: false,
                blockInboundWan = map["blockInboundWan"] as? Boolean ?: false,
                ttlBypassEnabled = map["ttlBypassEnabled"] as? Boolean ?: false,
                ttlValue = map["ttlValue"] as? Int ?: 65,
                removeGlCloud = map["removeGlCloud"] as? Boolean ?: false,
                removeGlMqtt = map["removeGlMqtt"] as? Boolean ?: false,
                removeGlRtty = map["removeGlRtty"] as? Boolean ?: false,
                removeGlTraffic = map["removeGlTraffic"] as? Boolean ?: false,
                removeGlBigdata = map["removeGlBigdata"] as? Boolean ?: false,
                removeGlUpload = map["removeGlUpload"] as? Boolean ?: false,
                removeGlSdk4Cloud = map["removeGlSdk4Cloud"] as? Boolean ?: false,
                removeGlDdns = map["removeGlDdns"] as? Boolean ?: false,
                removeGlS2s = map["removeGlS2s"] as? Boolean ?: false,
                removeGlTertf = map["removeGlTertf"] as? Boolean ?: false,
                removeGlGps = map["removeGlGps"] as? Boolean ?: false,
                removeGlSiderouter = map["removeGlSiderouter"] as? Boolean ?: false,
                vpnProtocol = map["vpnProtocol"] as? String ?: "NONE",
                vpnConfigPath = map["vpnConfigPath"] as? String ?: "",
                vpnConfigContent = map["vpnConfigContent"] as? String ?: "",
                vpnKillSwitch = map["vpnKillSwitch"] as? Boolean ?: false,
                installBlueMerle = map["installBlueMerle"] as? Boolean ?: false,
                blueMerleSource = map["blueMerleSource"] as? String ?: "GITHUB_LATEST",
                blueMerleVersion = map["blueMerleVersion"] as? String ?: "latest",
                changeImei = map["changeImei"] as? Boolean ?: false,
                newImei = map["newImei"] as? String ?: "",
                upgradeFirmware = map["upgradeFirmware"] as? Boolean ?: false,
                firmwareUrl = map["firmwareUrl"] as? String ?: "",
                firmwareSource = map["firmwareSource"] as? String ?: "NONE",
                firmwareKeepConfig = map["firmwareKeepConfig"] as? Boolean ?: false
            )
        }
    }
}
