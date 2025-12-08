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

    private val _configuration = MutableStateFlow<RouterConfiguration?>(null)
    val configuration: StateFlow<RouterConfiguration?> = _configuration.asStateFlow()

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
    val wirelessMacEnabled: Boolean = false,
    val wirelessMac: String = "",

    // Hostname Settings
    val hostnameEnabled: Boolean = false,
    val hostname: String = "",

    // Firewall Settings
    val disableIpv6: Boolean = false,
    val installLuci: Boolean = false,
    val blockInboundWan: Boolean = false,

    // Package Removal
    val removeCloudPackage: Boolean = false,
    val removeDdnsPackage: Boolean = false,
    val removeMqttPackage: Boolean = false,

    // VPN Settings
    val vpnProtocol: String = "NONE",
    val vpnConfigPath: String = "",
    val vpnKillSwitch: Boolean = false,

    // BlueMerle Settings
    val installBlueMerle: Boolean = false,
    val changeImei: Boolean = false,
    val newImei: String = "",

    // Firmware Settings
    val upgradeFirmware: Boolean = false,
    val firmwareUrl: String = ""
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
                wirelessMacEnabled = map["wirelessMacEnabled"] as? Boolean ?: false,
                wirelessMac = map["wirelessMac"] as? String ?: "",
                hostnameEnabled = map["hostnameEnabled"] as? Boolean ?: false,
                hostname = map["hostname"] as? String ?: "",
                disableIpv6 = map["disableIpv6"] as? Boolean ?: false,
                installLuci = map["installLuci"] as? Boolean ?: false,
                blockInboundWan = map["blockInboundWan"] as? Boolean ?: false,
                removeCloudPackage = map["removeCloudPackage"] as? Boolean ?: false,
                removeDdnsPackage = map["removeDdnsPackage"] as? Boolean ?: false,
                removeMqttPackage = map["removeMqttPackage"] as? Boolean ?: false,
                vpnProtocol = map["vpnProtocol"] as? String ?: "NONE",
                vpnConfigPath = map["vpnConfigPath"] as? String ?: "",
                vpnKillSwitch = map["vpnKillSwitch"] as? Boolean ?: false,
                installBlueMerle = map["installBlueMerle"] as? Boolean ?: false,
                changeImei = map["changeImei"] as? Boolean ?: false,
                newImei = map["newImei"] as? String ?: "",
                upgradeFirmware = map["upgradeFirmware"] as? Boolean ?: false,
                firmwareUrl = map["firmwareUrl"] as? String ?: ""
            )
        }
    }
}
