package com.glinet.configurator.presentation.ui.settings

import androidx.lifecycle.ViewModel
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.util.RouterMacOui
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * ViewModel for Configuration Settings screen.
 */
@HiltViewModel
class ConfigurationSettingsViewModel @Inject constructor(
    private val configurationHolder: ConfigurationHolder
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigurationSettingsState())
    val uiState: StateFlow<ConfigurationSettingsState> = _uiState.asStateFlow()

    init {
        // Generate initial MAC addresses
        regenerateMac()
        regenerateWirelessMac()
    }

    // Network Settings
    fun toggleSsidEnabled() {
        _uiState.update { it.copy(ssidEnabled = !it.ssidEnabled) }
    }

    fun updateSsidName(name: String) {
        val error = when {
            name.isBlank() -> "SSID cannot be empty"
            name.length > 32 -> "SSID must be 32 characters or less"
            else -> null
        }
        _uiState.update { it.copy(ssidName = name, ssidError = error) }
    }

    fun updateSsidPassword(password: String) {
        val error = when {
            password.isNotEmpty() && password.length < 8 -> "Password must be at least 8 characters"
            password.length > 63 -> "Password must be 63 characters or less"
            else -> null
        }
        _uiState.update { it.copy(ssidPassword = password, passwordError = error) }
    }

    fun toggleHideSSID() {
        _uiState.update { it.copy(hideSSID = !it.hideSSID) }
    }

    /**
     * Generate a secure random password for WiFi
     */
    fun generatePassword() {
        val password = generateSecurePassword()
        _uiState.update { it.copy(ssidPassword = password, passwordError = null) }
    }

    /**
     * Generate a random SSID name
     */
    fun generateRandomSsid() {
        val ssid = generateRandomSsidName()
        _uiState.update { it.copy(ssidName = ssid, ssidError = null) }
    }

    private fun generateSecurePassword(length: Int = 16): String {
        val lowercase = "abcdefghijkmnopqrstuvwxyz"  // Removed l for readability
        val uppercase = "ABCDEFGHJKLMNPQRSTUVWXYZ"   // Removed I, O for readability
        val digits = "23456789"                       // Removed 0, 1 for readability
        val special = "!@#$%^&*"
        val allChars = lowercase + uppercase + digits + special

        // Ensure at least one of each type
        val password = StringBuilder()
        password.append(lowercase.random())
        password.append(uppercase.random())
        password.append(digits.random())
        password.append(special.random())

        // Fill the rest randomly
        repeat(length - 4) {
            password.append(allChars.random())
        }

        // Shuffle the password
        return password.toString().toList().shuffled().joinToString("")
    }

    private fun generateRandomSsidName(): String {
        val adjectives = listOf(
            "Swift", "Silent", "Shadow", "Stealth", "Secure", "Private",
            "Hidden", "Ghost", "Phantom", "Covert", "Dark", "Night",
            "Storm", "Thunder", "Lightning", "Frost", "Iron", "Steel"
        )
        val nouns = listOf(
            "Router", "Network", "Link", "Node", "Hub", "Gate",
            "Shield", "Guard", "Vault", "Fortress", "Tower", "Base",
            "Wolf", "Hawk", "Eagle", "Falcon", "Raven", "Fox"
        )
        val number = (10..99).random()
        return "${adjectives.random()}${nouns.random()}$number"
    }

    // DNS Settings
    fun toggleDnsEnabled() {
        _uiState.update { it.copy(dnsEnabled = !it.dnsEnabled) }
    }

    fun selectDnsProvider(provider: DnsProvider) {
        _uiState.update { it.copy(dnsProvider = provider, dnsError = null) }
    }

    fun updateCustomPrimaryDns(dns: String) {
        val error = if (dns.isNotBlank() && !isValidIp(dns)) "Invalid IP address" else null
        _uiState.update { it.copy(customPrimaryDns = dns, dnsError = error) }
    }

    fun updateCustomSecondaryDns(dns: String) {
        _uiState.update { it.copy(customSecondaryDns = dns) }
    }

    // MAC Settings
    fun toggleMacRandomization() {
        _uiState.update { it.copy(macRandomizationEnabled = !it.macRandomizationEnabled) }
    }

    fun selectVendor(vendor: String) {
        _uiState.update { it.copy(selectedVendor = vendor) }
        regenerateMac()
    }

    fun regenerateMac() {
        val mac = RouterMacOui.generateRandomMacForVendor(_uiState.value.selectedVendor)
            ?: RouterMacOui.generateRandomMac()
        _uiState.update { it.copy(generatedMac = mac, macError = null) }
    }

    fun updateManualMac(mac: String) {
        val error = if (mac.isNotBlank() && !RouterMacOui.isValidMacFormat(mac)) {
            "Invalid MAC format (XX:XX:XX:XX:XX:XX)"
        } else null
        _uiState.update { it.copy(generatedMac = mac.uppercase(), macError = error) }
    }

    fun toggleWirelessMacEnabled() {
        _uiState.update { it.copy(wirelessMacEnabled = !it.wirelessMacEnabled) }
    }

    fun regenerateWirelessMac() {
        val mac = RouterMacOui.generateRandomMacForVendor(_uiState.value.selectedVendor)
            ?: RouterMacOui.generateRandomMac()
        _uiState.update { it.copy(wirelessMac = mac) }
    }

    // Hostname Settings
    fun toggleHostnameEnabled() {
        _uiState.update { it.copy(hostnameEnabled = !it.hostnameEnabled) }
    }

    fun updateHostname(hostname: String) {
        val error = when {
            hostname.isBlank() -> "Hostname cannot be empty"
            !hostname.matches(Regex("^[a-zA-Z][a-zA-Z0-9-]*$")) -> "Invalid hostname format"
            hostname.length > 63 -> "Hostname must be 63 characters or less"
            else -> null
        }
        _uiState.update { it.copy(hostname = hostname, hostnameError = error) }
    }

    /**
     * Generate a random hostname
     */
    fun generateRandomHostname() {
        val hostname = generateHostname()
        _uiState.update { it.copy(hostname = hostname, hostnameError = null) }
    }

    private fun generateHostname(): String {
        val prefixes = listOf(
            "router", "gateway", "ap", "node", "host", "device",
            "box", "hub", "core", "edge", "relay", "proxy"
        )
        val suffixes = listOf(
            "alpha", "beta", "delta", "gamma", "omega", "sigma",
            "prime", "main", "home", "office", "mobile", "travel"
        )
        val number = (100..999).random()
        return "${prefixes.random()}-${suffixes.random()}-$number"
    }

    // Firewall Settings
    fun toggleDisableIpv6() {
        _uiState.update { it.copy(disableIpv6 = !it.disableIpv6) }
    }

    fun toggleInstallLuci() {
        _uiState.update { it.copy(installLuci = !it.installLuci) }
    }

    fun toggleBlockInboundWan() {
        _uiState.update { it.copy(blockInboundWan = !it.blockInboundWan) }
    }

    // Package Removal
    fun toggleRemoveCloudPackage() {
        _uiState.update { it.copy(removeCloudPackage = !it.removeCloudPackage) }
    }

    fun toggleRemoveDdnsPackage() {
        _uiState.update { it.copy(removeDdnsPackage = !it.removeDdnsPackage) }
    }

    fun toggleRemoveMqttPackage() {
        _uiState.update { it.copy(removeMqttPackage = !it.removeMqttPackage) }
    }

    // VPN Settings
    fun selectVpnProtocol(protocol: VpnProtocol) {
        _uiState.update { it.copy(vpnProtocol = protocol) }
    }

    fun updateVpnConfigPath(path: String) {
        _uiState.update { it.copy(vpnConfigPath = path) }
    }

    fun toggleVpnKillSwitch() {
        _uiState.update { it.copy(vpnKillSwitch = !it.vpnKillSwitch) }
    }

    // BlueMerle Settings
    fun toggleInstallBlueMerle() {
        _uiState.update { it.copy(installBlueMerle = !it.installBlueMerle) }
    }

    fun toggleChangeImei() {
        _uiState.update { it.copy(changeImei = !it.changeImei) }
    }

    fun updateImei(imei: String) {
        val filtered = imei.filter { it.isDigit() }.take(15)
        val error = when {
            filtered.isNotEmpty() && filtered.length != 15 -> "IMEI must be 15 digits"
            filtered.isNotEmpty() && !isValidImei(filtered) -> "Invalid IMEI checksum"
            else -> null
        }
        _uiState.update { it.copy(newImei = filtered, imeiError = error) }
    }

    fun generateRandomImei() {
        // Generate a random valid IMEI
        val tac = listOf(
            "35332509", // Common TAC
            "35407006",
            "86769703",
            "35457006"
        ).random()
        val serial = (100000..999999).random().toString()
        val partialImei = tac + serial
        val checkDigit = calculateLuhnCheckDigit(partialImei)
        _uiState.update { it.copy(newImei = partialImei + checkDigit, imeiError = null) }
    }

    // Firmware Settings
    fun toggleUpgradeFirmware() {
        _uiState.update { it.copy(upgradeFirmware = !it.upgradeFirmware) }
    }

    fun updateFirmwareUrl(url: String) {
        _uiState.update { it.copy(firmwareUrl = url) }
    }

    // Validation helpers
    private fun isValidIp(ip: String): Boolean {
        val pattern = Regex("^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$")
        return pattern.matches(ip)
    }

    private fun isValidImei(imei: String): Boolean {
        if (imei.length != 15) return false
        return calculateLuhnCheckDigit(imei.substring(0, 14)) == imei.last().toString()
    }

    private fun calculateLuhnCheckDigit(number: String): String {
        var sum = 0
        for (i in number.indices) {
            var digit = number[i].digitToInt()
            if (i % 2 == 1) {
                digit *= 2
                if (digit > 9) digit -= 9
            }
            sum += digit
        }
        return ((10 - (sum % 10)) % 10).toString()
    }

    /**
     * Build configuration parameters for orchestration and save to holder
     */
    fun buildConfigurationParams(): Map<String, Any> {
        val state = _uiState.value

        // Create the RouterConfiguration and save to holder
        val config = RouterConfiguration(
            ssidEnabled = state.ssidEnabled,
            ssidName = state.ssidName,
            ssidPassword = state.ssidPassword,
            hideSSID = state.hideSSID,
            dnsEnabled = state.dnsEnabled,
            primaryDns = state.effectivePrimaryDns,
            secondaryDns = state.effectiveSecondaryDns,
            macRandomizationEnabled = state.macRandomizationEnabled,
            wanMac = state.generatedMac,
            wirelessMacEnabled = state.wirelessMacEnabled,
            wirelessMac = state.wirelessMac,
            hostnameEnabled = state.hostnameEnabled,
            hostname = state.hostname,
            disableIpv6 = state.disableIpv6,
            installLuci = state.installLuci,
            blockInboundWan = state.blockInboundWan,
            removeCloudPackage = state.removeCloudPackage,
            removeDdnsPackage = state.removeDdnsPackage,
            removeMqttPackage = state.removeMqttPackage,
            vpnProtocol = state.vpnProtocol.name,
            vpnConfigPath = state.vpnConfigPath,
            vpnKillSwitch = state.vpnKillSwitch,
            installBlueMerle = state.installBlueMerle,
            changeImei = state.changeImei,
            newImei = state.newImei,
            upgradeFirmware = state.upgradeFirmware,
            firmwareUrl = state.firmwareUrl
        )

        configurationHolder.setConfiguration(config)

        // Return map for backward compatibility
        return mapOf(
            "ssidEnabled" to state.ssidEnabled,
            "ssidName" to state.ssidName,
            "ssidPassword" to state.ssidPassword,
            "hideSSID" to state.hideSSID,
            "dnsEnabled" to state.dnsEnabled,
            "primaryDns" to state.effectivePrimaryDns,
            "secondaryDns" to state.effectiveSecondaryDns,
            "macRandomizationEnabled" to state.macRandomizationEnabled,
            "wanMac" to state.generatedMac,
            "wirelessMacEnabled" to state.wirelessMacEnabled,
            "wirelessMac" to state.wirelessMac,
            "hostnameEnabled" to state.hostnameEnabled,
            "hostname" to state.hostname,
            "disableIpv6" to state.disableIpv6,
            "installLuci" to state.installLuci,
            "blockInboundWan" to state.blockInboundWan,
            "removeCloudPackage" to state.removeCloudPackage,
            "removeDdnsPackage" to state.removeDdnsPackage,
            "removeMqttPackage" to state.removeMqttPackage,
            "vpnProtocol" to state.vpnProtocol.name,
            "vpnConfigPath" to state.vpnConfigPath,
            "vpnKillSwitch" to state.vpnKillSwitch,
            "installBlueMerle" to state.installBlueMerle,
            "changeImei" to state.changeImei,
            "newImei" to state.newImei,
            "upgradeFirmware" to state.upgradeFirmware,
            "firmwareUrl" to state.firmwareUrl
        )
    }
}
