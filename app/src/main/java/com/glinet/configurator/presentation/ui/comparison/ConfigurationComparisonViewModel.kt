package com.glinet.configurator.presentation.ui.comparison

import androidx.lifecycle.ViewModel
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.router.ConfigurationPlan
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * ViewModel for Configuration Comparison screen.
 * Compares before and after configurations and generates comparison items.
 */
@HiltViewModel
class ConfigurationComparisonViewModel @Inject constructor(
    private val configurationHolder: ConfigurationHolder
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigurationComparisonState())
    val uiState: StateFlow<ConfigurationComparisonState> = _uiState.asStateFlow()

    init {
        loadComparisons()
    }

    /**
     * Load configuration comparisons from the holders
     */
    private fun loadComparisons() {
        val currentConfig = configurationHolder.getCurrentRouterConfiguration()
        val newConfig = configurationHolder.getConfiguration()

        if (newConfig != null && ConfigurationPlan.isFactoryReset(newConfig)) {
            _uiState.value = _uiState.value.copy(
                title = "Firmware Upgrade Started",
                message = "The router reboots with factory settings in a few minutes. Keep it powered. " +
                    "Then open its web page, set an admin password, and run this app again for the other settings."
            )
        }

        if (currentConfig == null || newConfig == null) {
            return
        }

        val comparisons = buildComparisonList(currentConfig, newConfig)
        _uiState.value = _uiState.value.copy(comparisons = comparisons)
    }

    /**
     * Build list of configuration comparisons
     */
    private fun buildComparisonList(
        before: RouterConfiguration,
        after: RouterConfiguration
    ): List<ConfigComparison> {
        val comparisons = mutableListOf<ConfigComparison>()

        if (after.upgradeFirmware) {
            comparisons.add(
                ConfigComparison(
                    settingName = "Firmware",
                    beforeValue = before.firmwareVersion.ifEmpty { "(Unknown)" },
                    afterValue = "New image installed",
                    changed = true
                )
            )
        }
        // The upgrade erased the router, so nothing else was applied.
        if (ConfigurationPlan.isFactoryReset(after)) return comparisons

        // SSID Configuration
        if (after.ssidEnabled && before.ssidName != after.ssidName) {
            comparisons.add(
                ConfigComparison(
                    settingName = "WiFi SSID",
                    beforeValue = before.ssidName.ifEmpty { "(Not set)" },
                    afterValue = after.ssidName,
                    changed = true
                )
            )
        }

        // Hidden SSID
        if (after.ssidEnabled && before.hideSSID != after.hideSSID) {
            comparisons.add(
                ConfigComparison(
                    settingName = "Hidden SSID",
                    beforeValue = if (before.hideSSID) "Enabled" else "Disabled",
                    afterValue = if (after.hideSSID) "Enabled" else "Disabled",
                    changed = true
                )
            )
        }

        // DNS Configuration
        if (after.dnsEnabled && (before.primaryDns != after.primaryDns || before.dnsEnabled != after.dnsEnabled)) {
            comparisons.add(
                ConfigComparison(
                    settingName = "Primary DNS",
                    beforeValue = before.primaryDns.ifEmpty { "DHCP (Auto)" },
                    afterValue = after.primaryDns,
                    changed = true
                )
            )
        }

        if (after.dnsEnabled && after.secondaryDns.isNotEmpty() && before.secondaryDns != after.secondaryDns) {
            comparisons.add(
                ConfigComparison(
                    settingName = "Secondary DNS",
                    beforeValue = before.secondaryDns.ifEmpty { "(Not set)" },
                    afterValue = after.secondaryDns,
                    changed = true
                )
            )
        }

        // WAN MAC Address
        if (after.macRandomizationEnabled && before.wanMac != after.wanMac) {
            comparisons.add(
                ConfigComparison(
                    settingName = "WAN MAC Address",
                    beforeValue = before.wanMac.ifEmpty { "(Not set)" },
                    afterValue = after.wanMac,
                    changed = true
                )
            )
        }

        // Wireless MAC Address (2.4GHz)
        if (after.macRandomizationEnabled && after.wirelessMacEnabled && before.radio0Mac != after.radio0Mac) {
            comparisons.add(
                ConfigComparison(
                    settingName = "Wireless MAC (2.4GHz)",
                    beforeValue = before.radio0Mac.ifEmpty { "(Not set)" },
                    afterValue = after.radio0Mac,
                    changed = true
                )
            )
        }

        // Wireless MAC Address (5GHz)
        if (after.macRandomizationEnabled && after.wirelessMacEnabled && before.radio1Mac != after.radio1Mac) {
            comparisons.add(
                ConfigComparison(
                    settingName = "Wireless MAC (5GHz)",
                    beforeValue = before.radio1Mac.ifEmpty { "(Not set)" },
                    afterValue = after.radio1Mac,
                    changed = true
                )
            )
        }

        // Hostname
        if (after.hostnameEnabled && before.hostname != after.hostname) {
            comparisons.add(
                ConfigComparison(
                    settingName = "Hostname",
                    beforeValue = before.hostname.ifEmpty { "(Not set)" },
                    afterValue = after.hostname,
                    changed = true
                )
            )
        }

        // Radios
        fun addRadioComparison(name: String, wasOn: Boolean, isOn: Boolean, oldPower: Int, newPower: Int) {
            fun describe(on: Boolean, power: Int) = when {
                !on -> "Off"
                power > 0 -> "On, $power dBm"
                else -> "On"
            }
            if (wasOn != isOn || (isOn && newPower > 0 && newPower != oldPower)) {
                comparisons.add(
                    ConfigComparison(
                        settingName = "$name Radio",
                        beforeValue = describe(wasOn, oldPower),
                        afterValue = describe(isOn, if (newPower > 0) newPower else oldPower),
                        changed = true
                    )
                )
            }
        }
        addRadioComparison("2.4GHz", before.radio0Enabled, after.radio0Enabled, before.radio0TxPower, after.radio0TxPower)
        addRadioComparison("5GHz", before.radio1Enabled, after.radio1Enabled, before.radio1TxPower, after.radio1TxPower)

        // TTL
        if (after.ttlBypassEnabled && (!before.ttlBypassEnabled || before.ttlValue != after.ttlValue)) {
            comparisons.add(
                ConfigComparison(
                    settingName = "Outgoing TTL",
                    beforeValue = if (before.ttlBypassEnabled) "${before.ttlValue}" else "Unchanged",
                    afterValue = "${after.ttlValue}",
                    changed = true
                )
            )
        }

        // IPv6 Status
        if (after.disableIpv6 && !before.disableIpv6) {
            comparisons.add(
                ConfigComparison(
                    settingName = "IPv6",
                    beforeValue = if (before.disableIpv6) "Disabled" else "Enabled",
                    afterValue = if (after.disableIpv6) "Disabled" else "Enabled",
                    changed = true
                )
            )
        }

        // WAN Firewall
        if (after.blockInboundWan && !before.blockInboundWan) {
            comparisons.add(
                ConfigComparison(
                    settingName = "WAN Inbound Traffic",
                    beforeValue = if (before.blockInboundWan) "Blocked" else "Allowed",
                    afterValue = if (after.blockInboundWan) "Blocked" else "Allowed",
                    changed = true
                )
            )
        }

        // LuCI Installation
        if (after.installLuci && !before.installLuci) {
            comparisons.add(
                ConfigComparison(
                    settingName = "LuCI Web Interface",
                    beforeValue = if (before.installLuci) "Installed" else "Not Installed",
                    afterValue = if (after.installLuci) "Installed" else "Not Installed",
                    changed = true
                )
            )
        }

        // Package Removals - Telemetry & Cloud Services
        fun addPackageComparison(beforeRemove: Boolean, afterRemove: Boolean, name: String) {
            if (beforeRemove != afterRemove && afterRemove) {
                comparisons.add(
                    ConfigComparison(
                        settingName = "$name Package",
                        beforeValue = "Installed",
                        afterValue = "Removed",
                        changed = true
                    )
                )
            }
        }

        addPackageComparison(before.removeGlCloud, after.removeGlCloud, "GoodCloud")
        addPackageComparison(before.removeGlMqtt, after.removeGlMqtt, "MQTT")
        addPackageComparison(before.removeGlRtty, after.removeGlRtty, "RTTY")
        addPackageComparison(before.removeGlTraffic, after.removeGlTraffic, "Traffic Monitor")
        addPackageComparison(before.removeGlBigdata, after.removeGlBigdata, "Big Data")
        addPackageComparison(before.removeGlUpload, after.removeGlUpload, "Upload")
        addPackageComparison(before.removeGlSdk4Cloud, after.removeGlSdk4Cloud, "SDK4 Cloud")
        addPackageComparison(before.removeGlDdns, after.removeGlDdns, "DDNS")
        addPackageComparison(before.removeGlS2s, after.removeGlS2s, "Site-to-Site VPN")
        addPackageComparison(before.removeGlTertf, after.removeGlTertf, "Tertf")
        addPackageComparison(before.removeGlGps, after.removeGlGps, "GPS")
        addPackageComparison(before.removeGlSiderouter, after.removeGlSiderouter, "Siderouter")

        // VPN Configuration
        if (after.vpnProtocol != "NONE" && before.vpnProtocol != after.vpnProtocol) {
            comparisons.add(
                ConfigComparison(
                    settingName = "VPN Protocol",
                    beforeValue = before.vpnProtocol.ifEmpty { "None" },
                    afterValue = after.vpnProtocol,
                    changed = true
                )
            )
        }

        // BlueMerle
        if (before.installBlueMerle != after.installBlueMerle && after.installBlueMerle) {
            comparisons.add(
                ConfigComparison(
                    settingName = "BlueMerle",
                    beforeValue = if (before.installBlueMerle) "Installed" else "Not Installed",
                    afterValue = "Installed",
                    changed = true
                )
            )
        }

        // IMEI
        if (after.installBlueMerle && after.changeImei) {
            comparisons.add(
                ConfigComparison(
                    settingName = "IMEI",
                    beforeValue = "(Original)",
                    afterValue = after.newImei,
                    changed = true
                )
            )
        }

        return comparisons
    }
}

/**
 * UI State for Configuration Comparison screen
 */
data class ConfigurationComparisonState(
    val title: String = "Configuration Applied",
    val message: String = "Every setting was checked on the router after the restart.",
    val comparisons: List<ConfigComparison> = emptyList()
)

/**
 * Represents a single configuration comparison
 */
data class ConfigComparison(
    val settingName: String,
    val beforeValue: String,
    val afterValue: String,
    val changed: Boolean
)
