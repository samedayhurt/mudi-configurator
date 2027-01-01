package com.glinet.configurator.presentation.ui.settings

import com.glinet.configurator.core.util.MacOui
import com.glinet.configurator.core.util.RouterMacOui

/**
 * DNS provider options
 */
enum class DnsProvider(val displayName: String, val primary: String, val secondary: String) {
    CLOUDFLARE("Cloudflare", "1.1.1.1", "1.0.0.1"),
    CLOUDFLARE_MALWARE("Cloudflare (Malware Block)", "1.1.1.2", "1.0.0.2"),
    CLOUDFLARE_FAMILY("Cloudflare (Family)", "1.1.1.3", "1.0.0.3"),
    GOOGLE("Google", "8.8.8.8", "8.8.4.4"),
    QUAD9("Quad9", "9.9.9.9", "149.112.112.112"),
    QUAD9_UNSECURED("Quad9 (No Filtering)", "9.9.9.10", "149.112.112.10"),
    OPENDNS("OpenDNS", "208.67.222.222", "208.67.220.220"),
    OPENDNS_FAMILY("OpenDNS (Family)", "208.67.222.123", "208.67.220.123"),
    ADGUARD("AdGuard", "94.140.14.14", "94.140.15.15"),
    ADGUARD_FAMILY("AdGuard (Family)", "94.140.14.15", "94.140.15.16"),
    MULLVAD("Mullvad (only works inside a Mullvad VPN)", "100.64.0.1", "100.64.0.2"),
    CUSTOM("Custom", "", "")
}

/**
 * VPN protocol options
 */
enum class VpnProtocol(val displayName: String) {
    NONE("None"),
    OPENVPN("OpenVPN"),
    WIREGUARD("WireGuard")
}

/**
 * BlueMerle installation source options
 */
enum class BlueMerleSource(val displayName: String) {
    OPKG("From a package feed already on the router"),
    GITHUB_LATEST("Install latest from GitHub"),
    GITHUB_SPECIFIC("Install specific version from GitHub")
}

/**
 * Firmware source options
 */
enum class FirmwareSource(val displayName: String) {
    NONE("Don't upgrade firmware"),
    URL("Download from URL"),
    LOCAL_FILE("Upload local file")
}

/**
 * TX power level options for wireless radios
 */
enum class TxPowerLevel(val dbm: Int, val label: String) {
    KEEP(0, "Keep current"),
    LOW(10, "Low (10 dBm)"),
    MEDIUM(17, "Medium (17 dBm)"),
    HIGH(20, "High (20 dBm)")
}

/**
 * UI State for Configuration Settings screen.
 */
data class ConfigurationSettingsState(
    // Network Settings
    val ssidEnabled: Boolean = true,
    val ssidName: String = "MUDI_Secure",
    val ssidPassword: String = "",
    val hideSSID: Boolean = false,

    // DNS Settings
    val dnsEnabled: Boolean = true,
    val dnsProvider: DnsProvider = DnsProvider.CLOUDFLARE,
    val customPrimaryDns: String = "",
    val customSecondaryDns: String = "",

    // MAC Address Settings
    val macRandomizationEnabled: Boolean = true,
    val wanMacVendor: String = "Apple",  // Client device vendor for WAN (for hotel hotspot compatibility)
    val wirelessMacVendor: String = "Ubiquiti Networks",  // Router vendor for wireless interfaces
    val wanMac: String = "",
    val radio0Mac: String = "",  // 2.4GHz radio MAC
    val radio1Mac: String = "",  // 5GHz radio MAC
    val wirelessMacEnabled: Boolean = true,

    // Available vendors for MAC selection
    val availableClientDeviceVendors: List<String> = RouterMacOui.clientDeviceVendors,
    val availableRouterVendors: List<String> = RouterMacOui.vendors,

    // Radio Settings
    val radio0Enabled: Boolean = true,  // 2.4GHz enabled by default
    val radio1Enabled: Boolean = true,  // 5GHz enabled by default
    val radio0TxPower: TxPowerLevel = TxPowerLevel.KEEP,
    val radio1TxPower: TxPowerLevel = TxPowerLevel.KEEP,

    // Hostname Settings
    val hostnameEnabled: Boolean = true,
    val hostname: String = "router",

    // Firewall Settings
    val disableIpv6: Boolean = true,
    val installLuci: Boolean = false,
    val blockInboundWan: Boolean = true,
    val ttlBypassEnabled: Boolean = false,
    val ttlValue: Int = 65,

    // Package Removal - Telemetry & Cloud Services
    val removeGlCloud: Boolean = true,         // gl-cloud, gl-cloud-ui - GoodCloud remote management
    val removeGlMqtt: Boolean = true,          // gl-mqtt, mqtt - MQTT messaging for cloud services
    val removeGlRtty: Boolean = true,          // gl-rtty, rtty-openssl - Remote terminal access
    val removeGlTraffic: Boolean = true,       // gl-traffic - Traffic monitoring/reporting
    val removeGlBigdata: Boolean = true,       // gl-bigdata - Data collection/analytics
    val removeGlUpload: Boolean = true,        // gl-upload - Upload functionality to cloud
    val removeGlSdk4Cloud: Boolean = true,     // gl-sdk4-cloud, gl-sdk4-cloud-batch-manage

    // Package Removal - Network Services (optional)
    val removeGlDdns: Boolean = true,          // gl-ddns, gl-sdk4-ddns - Dynamic DNS
    val removeGlS2s: Boolean = false,          // gl-s2s, gl-sdk4-s2s - Site-to-site VPN (GoodCloud)
    val removeGlTertf: Boolean = true,         // gl-tertf - Unknown telemetry function
    val removeGlGps: Boolean = true,           // gl-gps - GPS reporting (mobile routers)
    val removeGlSiderouter: Boolean = false,   // gl-siderouter - Siderouter functionality

    // VPN Settings
    val vpnProtocol: VpnProtocol = VpnProtocol.NONE,
    val vpnConfigName: String = "",
    val vpnConfigContent: String = "",
    val vpnError: String? = null,
    val vpnKillSwitch: Boolean = true,

    // BlueMerle Settings
    val installBlueMerle: Boolean = false,
    val blueMerleSource: BlueMerleSource = BlueMerleSource.GITHUB_LATEST,
    val blueMerleVersion: String = "latest",
    val blueMerleAllowUntested: Boolean = false,
    val blueMerleFetchedVersion: String? = null,
    val blueMerleFetching: Boolean = false,
    val changeImei: Boolean = false,
    val newImei: String = "",

    // Firmware Settings
    val upgradeFirmware: Boolean = false,
    val firmwareUrl: String = "",
    val firmwareFileUri: String = "",
    val firmwareFileName: String = "",
    val firmwareSource: FirmwareSource = FirmwareSource.NONE,
    val firmwareKeepConfig: Boolean = false,
    val detectedRouterModel: String = "",
    val currentFirmwareVersion: String = "",

    // Validation errors
    val ssidError: String? = null,
    val passwordError: String? = null,
    val dnsError: String? = null,
    val macError: String? = null,
    val hostnameError: String? = null,
    val imeiError: String? = null
) {
    /**
     * True when the firmware upgrade erases the router, which leaves nothing
     * else to apply in this run.
     */
    val isFirmwareOnly: Boolean
        get() = upgradeFirmware && !firmwareKeepConfig

    /**
     * Check if form is valid for proceeding
     */
    val isValid: Boolean
        get() = isFirmwareValid && (isFirmwareOnly || areSettingsValid)

    private val isFirmwareValid: Boolean
        get() = !upgradeFirmware || when (firmwareSource) {
            FirmwareSource.NONE -> false
            FirmwareSource.URL -> SettingsValidation.isHttpUrl(firmwareUrl)
            FirmwareSource.LOCAL_FILE -> firmwareFileUri.isNotEmpty()
        }

    private val areSettingsValid: Boolean
        get() = (!ssidEnabled || SettingsValidation.ssidError(ssidName) == null &&
                    SettingsValidation.passwordError(ssidPassword) == null) &&
                (!dnsEnabled || SettingsValidation.isValidIp(effectivePrimaryDns) &&
                    (effectiveSecondaryDns.isEmpty() || SettingsValidation.isValidIp(effectiveSecondaryDns))) &&
                (!macRandomizationEnabled || RouterMacOui.isValidMacFormat(wanMac) &&
                    (!wirelessMacEnabled || RouterMacOui.isValidMacFormat(radio0Mac) &&
                        RouterMacOui.isValidMacFormat(radio1Mac))) &&
                (!hostnameEnabled || SettingsValidation.hostnameError(hostname) == null) &&
                (vpnProtocol == VpnProtocol.NONE ||
                    SettingsValidation.vpnProtocolOf(vpnConfigContent) == vpnProtocol) &&
                (!installBlueMerle || blueMerleSource != BlueMerleSource.GITHUB_SPECIFIC ||
                    SettingsValidation.isReleaseNumber(blueMerleVersion)) &&
                (!installBlueMerle || !changeImei || SettingsValidation.isValidImei(newImei))

    /**
     * Get the effective DNS servers based on selection
     */
    val effectivePrimaryDns: String
        get() = if (dnsProvider == DnsProvider.CUSTOM) customPrimaryDns else dnsProvider.primary

    val effectiveSecondaryDns: String
        get() = if (dnsProvider == DnsProvider.CUSTOM) customSecondaryDns else dnsProvider.secondary

    /**
     * Summary of enabled features for display
     */
    val enabledFeaturesSummary: String
        get() {
            val features = mutableListOf<String>()
            if (ssidEnabled) features.add("SSID")
            if (dnsEnabled) features.add("DNS")
            if (macRandomizationEnabled) features.add("MAC")
            if (hostnameEnabled) features.add("Hostname")
            if (disableIpv6) features.add("IPv6 Disable")
            if (ttlBypassEnabled) features.add("TTL Bypass")
            if (removeGlCloud || removeGlMqtt || removeGlRtty || removeGlTraffic ||
                removeGlBigdata || removeGlUpload || removeGlSdk4Cloud || removeGlDdns ||
                removeGlS2s || removeGlTertf || removeGlGps || removeGlSiderouter) {
                features.add("Package Removal")
            }
            if (vpnProtocol != VpnProtocol.NONE) features.add("VPN")
            if (installBlueMerle) features.add("BlueMerle")
            if (upgradeFirmware) features.add("Firmware")
            return features.joinToString(", ")
        }
}
