package com.glinet.configurator.presentation.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.util.RouterMacOui
import com.glinet.configurator.data.datasource.remote.bluemerle.BlueMerleInstaller
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel for Configuration Settings screen.
 */
@HiltViewModel
class ConfigurationSettingsViewModel @Inject constructor(
    private val configurationHolder: ConfigurationHolder,
    private val blueMerleInstaller: BlueMerleInstaller
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigurationSettingsState())
    val uiState: StateFlow<ConfigurationSettingsState> = _uiState.asStateFlow()

    init {
        // Try to load current router configuration and pre-fill values
        val currentConfig = configurationHolder.getCurrentRouterConfiguration()
        if (currentConfig != null) {
            prefillFromCurrentConfig(currentConfig)
        } else {
            // Generate initial MAC addresses for all interfaces if no current config
            regenerateAllMacs()
        }
    }

    /**
     * Pre-fill the settings form with current router configuration
     */
    private fun prefillFromCurrentConfig(config: RouterConfiguration) {
        _uiState.update { state ->
            state.copy(
                ssidName = config.ssidName.ifEmpty { state.ssidName },
                hideSSID = config.hideSSID,
                wanMac = config.wanMac.ifEmpty { state.wanMac },
                radio0Mac = config.radio0Mac.ifEmpty { state.radio0Mac },
                radio1Mac = state.radio1Mac, // Keep generated for radio1
                hostname = config.hostname.ifEmpty { state.hostname },
                customPrimaryDns = config.primaryDns,
                customSecondaryDns = config.secondaryDns,
                dnsEnabled = config.dnsEnabled,
                disableIpv6 = config.disableIpv6,
                blockInboundWan = config.blockInboundWan,
                installLuci = config.installLuci,
                ttlBypassEnabled = config.ttlBypassEnabled,
                ttlValue = config.ttlValue
            )
        }

        // Generate new MAC addresses if current ones are empty
        if (_uiState.value.wanMac.isEmpty()) {
            regenerateWanMac()
        }
        if (_uiState.value.radio0Mac.isEmpty()) {
            regenerateRadio0Mac()
        }
        if (_uiState.value.radio1Mac.isEmpty()) {
            regenerateRadio1Mac()
        }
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

    /**
     * Select vendor for WAN MAC (client device OUIs like iPhone, laptop, etc.)
     */
    fun selectWanMacVendor(vendor: String) {
        _uiState.update { it.copy(wanMacVendor = vendor) }
        regenerateWanMac()
    }

    /**
     * Select vendor for wireless radio MACs (router/AP OUIs)
     */
    fun selectWirelessMacVendor(vendor: String) {
        _uiState.update { it.copy(wirelessMacVendor = vendor) }
        regenerateRadioMacs()
    }

    /**
     * Generate all MAC addresses - WAN uses client device OUI, radios use router OUI
     */
    fun regenerateAllMacs() {
        // WAN MAC from client device vendor (for captive portal compatibility)
        val wanMac = RouterMacOui.generateClientDeviceMacForVendor(_uiState.value.wanMacVendor)
            ?: RouterMacOui.generateClientDeviceMac()

        // Radio MACs from router vendor (same OUI for both radios)
        val radioMacs = RouterMacOui.generateRelatedMacs(_uiState.value.wirelessMacVendor, 2)

        // Safety check for radio MACs
        if (radioMacs.size < 2) {
            _uiState.update { it.copy(macError = "Failed to generate radio MACs") }
            return
        }

        _uiState.update {
            it.copy(
                wanMac = wanMac,
                radio0Mac = radioMacs[0],
                radio1Mac = radioMacs[1],
                macError = null
            )
        }
    }

    /**
     * Regenerate only the WAN MAC using client device OUI
     */
    fun regenerateWanMac() {
        val mac = RouterMacOui.generateClientDeviceMacForVendor(_uiState.value.wanMacVendor)
            ?: RouterMacOui.generateClientDeviceMac()
        _uiState.update { it.copy(wanMac = mac, macError = null) }
    }

    /**
     * Regenerate both radio MACs from the same router OUI
     */
    fun regenerateRadioMacs() {
        val macs = RouterMacOui.generateRelatedMacs(_uiState.value.wirelessMacVendor, 2)

        // Safety check for radio MACs
        if (macs.size < 2) {
            _uiState.update { it.copy(macError = "Failed to generate radio MACs") }
            return
        }

        _uiState.update {
            it.copy(
                radio0Mac = macs[0],
                radio1Mac = macs[1],
                macError = null
            )
        }
    }

    fun regenerateRadio0Mac() {
        val mac = RouterMacOui.generateRandomMacForVendor(_uiState.value.wirelessMacVendor)
            ?: RouterMacOui.generateRandomMac()
        _uiState.update { it.copy(radio0Mac = mac, macError = null) }
    }

    fun regenerateRadio1Mac() {
        val mac = RouterMacOui.generateRandomMacForVendor(_uiState.value.wirelessMacVendor)
            ?: RouterMacOui.generateRandomMac()
        _uiState.update { it.copy(radio1Mac = mac, macError = null) }
    }

    fun updateManualWanMac(mac: String) {
        val error = if (mac.isNotBlank() && !RouterMacOui.isValidMacFormat(mac)) {
            "Invalid MAC format (XX:XX:XX:XX:XX:XX)"
        } else null
        _uiState.update { it.copy(wanMac = mac.uppercase(), macError = error) }
    }

    fun updateManualRadio0Mac(mac: String) {
        val error = if (mac.isNotBlank() && !RouterMacOui.isValidMacFormat(mac)) {
            "Invalid MAC format (XX:XX:XX:XX:XX:XX)"
        } else null
        _uiState.update { it.copy(radio0Mac = mac.uppercase(), macError = error) }
    }

    fun updateManualRadio1Mac(mac: String) {
        val error = if (mac.isNotBlank() && !RouterMacOui.isValidMacFormat(mac)) {
            "Invalid MAC format (XX:XX:XX:XX:XX:XX)"
        } else null
        _uiState.update { it.copy(radio1Mac = mac.uppercase(), macError = error) }
    }

    fun toggleWirelessMacEnabled() {
        _uiState.update { it.copy(wirelessMacEnabled = !it.wirelessMacEnabled) }
    }

    // Radio Settings
    fun toggleRadio0Enabled() {
        _uiState.update { it.copy(radio0Enabled = !it.radio0Enabled) }
    }

    fun toggleRadio1Enabled() {
        _uiState.update { it.copy(radio1Enabled = !it.radio1Enabled) }
    }

    fun selectRadio0TxPower(level: TxPowerLevel) {
        _uiState.update { it.copy(radio0TxPower = level) }
    }

    fun selectRadio1TxPower(level: TxPowerLevel) {
        _uiState.update { it.copy(radio1TxPower = level) }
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

    fun toggleTtlBypass() {
        _uiState.update { it.copy(ttlBypassEnabled = !it.ttlBypassEnabled) }
    }

    fun updateTtlValue(value: Int) {
        val clampedValue = value.coerceIn(1, 255)
        _uiState.update { it.copy(ttlValue = clampedValue) }
    }

    // Package Removal - Telemetry & Cloud Services
    fun toggleRemoveGlCloud() {
        _uiState.update { it.copy(removeGlCloud = !it.removeGlCloud) }
    }

    fun toggleRemoveGlMqtt() {
        _uiState.update { it.copy(removeGlMqtt = !it.removeGlMqtt) }
    }

    fun toggleRemoveGlRtty() {
        _uiState.update { it.copy(removeGlRtty = !it.removeGlRtty) }
    }

    fun toggleRemoveGlTraffic() {
        _uiState.update { it.copy(removeGlTraffic = !it.removeGlTraffic) }
    }

    fun toggleRemoveGlBigdata() {
        _uiState.update { it.copy(removeGlBigdata = !it.removeGlBigdata) }
    }

    fun toggleRemoveGlUpload() {
        _uiState.update { it.copy(removeGlUpload = !it.removeGlUpload) }
    }

    fun toggleRemoveGlSdk4Cloud() {
        _uiState.update { it.copy(removeGlSdk4Cloud = !it.removeGlSdk4Cloud) }
    }

    // Package Removal - Network Services
    fun toggleRemoveGlDdns() {
        _uiState.update { it.copy(removeGlDdns = !it.removeGlDdns) }
    }

    fun toggleRemoveGlS2s() {
        _uiState.update { it.copy(removeGlS2s = !it.removeGlS2s) }
    }

    fun toggleRemoveGlTertf() {
        _uiState.update { it.copy(removeGlTertf = !it.removeGlTertf) }
    }

    fun toggleRemoveGlGps() {
        _uiState.update { it.copy(removeGlGps = !it.removeGlGps) }
    }

    fun toggleRemoveGlSiderouter() {
        _uiState.update { it.copy(removeGlSiderouter = !it.removeGlSiderouter) }
    }

    /**
     * Select/deselect all telemetry packages (recommended for privacy)
     */
    fun selectAllTelemetryPackages(select: Boolean) {
        _uiState.update {
            it.copy(
                removeGlCloud = select,
                removeGlMqtt = select,
                removeGlRtty = select,
                removeGlTraffic = select,
                removeGlBigdata = select,
                removeGlUpload = select,
                removeGlSdk4Cloud = select
            )
        }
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

    fun selectBlueMerleSource(source: BlueMerleSource) {
        _uiState.update { it.copy(blueMerleSource = source, blueMerleFetchedVersion = null) }

        // Auto-fetch version if GitHub Latest is selected
        if (source == BlueMerleSource.GITHUB_LATEST) {
            fetchBlueMerleVersion()
        }
    }

    fun updateBlueMerleVersion(version: String) {
        _uiState.update { it.copy(blueMerleVersion = version) }
    }

    /**
     * Fetches the latest BlueMerle version from GitHub
     */
    fun fetchBlueMerleVersion() {
        viewModelScope.launch {
            _uiState.update { it.copy(blueMerleFetching = true) }

            try {
                val source = _uiState.value.blueMerleSource
                val version = if (source == BlueMerleSource.GITHUB_SPECIFIC) {
                    _uiState.value.blueMerleVersion
                } else {
                    null
                }

                val releaseInfo = blueMerleInstaller.fetchReleaseInfo(
                    source = when (source) {
                        BlueMerleSource.OPKG -> BlueMerleInstaller.InstallSource.OPKG
                        BlueMerleSource.GITHUB_LATEST -> BlueMerleInstaller.InstallSource.GITHUB_LATEST
                        BlueMerleSource.GITHUB_SPECIFIC -> BlueMerleInstaller.InstallSource.GITHUB_SPECIFIC
                    },
                    version = version
                )

                _uiState.update {
                    it.copy(
                        blueMerleFetchedVersion = releaseInfo?.version,
                        blueMerleFetching = false
                    )
                }

                Timber.d("Fetched BlueMerle version: ${releaseInfo?.version}")
            } catch (e: Exception) {
                Timber.e(e, "Failed to fetch BlueMerle version")
                _uiState.update {
                    it.copy(
                        blueMerleFetchedVersion = null,
                        blueMerleFetching = false
                    )
                }
            }
        }
    }

    // Firmware Settings
    fun toggleUpgradeFirmware() {
        _uiState.update { it.copy(upgradeFirmware = !it.upgradeFirmware) }
    }

    fun updateFirmwareUrl(url: String) {
        _uiState.update { it.copy(firmwareUrl = url) }
    }

    fun selectFirmwareSource(source: FirmwareSource) {
        _uiState.update {
            it.copy(
                firmwareSource = source,
                upgradeFirmware = source != FirmwareSource.NONE
            )
        }
    }

    fun toggleFirmwareKeepConfig() {
        _uiState.update { it.copy(firmwareKeepConfig = !it.firmwareKeepConfig) }
    }

    fun updateFirmwareStatus(message: String?) {
        _uiState.update { it.copy(firmwareStatusMessage = message) }
    }

    fun updateFirmwareDownloadProgress(progress: Int) {
        _uiState.update { it.copy(firmwareDownloadProgress = progress) }
    }

    fun updateFirmwareUploadProgress(progress: Int) {
        _uiState.update { it.copy(firmwareUploadProgress = progress) }
    }

    fun updateDetectedRouterModel(model: String) {
        _uiState.update { it.copy(detectedRouterModel = model) }
    }

    fun updateCurrentFirmwareVersion(version: String) {
        _uiState.update { it.copy(currentFirmwareVersion = version) }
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
            wanMac = state.wanMac,
            radio0Mac = state.radio0Mac,
            radio1Mac = state.radio1Mac,
            wirelessMacEnabled = state.wirelessMacEnabled,
            radio0Enabled = state.radio0Enabled,
            radio1Enabled = state.radio1Enabled,
            radio0TxPower = state.radio0TxPower.dbm,
            radio1TxPower = state.radio1TxPower.dbm,
            hostnameEnabled = state.hostnameEnabled,
            hostname = state.hostname,
            disableIpv6 = state.disableIpv6,
            installLuci = state.installLuci,
            blockInboundWan = state.blockInboundWan,
            ttlBypassEnabled = state.ttlBypassEnabled,
            ttlValue = state.ttlValue,
            removeGlCloud = state.removeGlCloud,
            removeGlMqtt = state.removeGlMqtt,
            removeGlRtty = state.removeGlRtty,
            removeGlTraffic = state.removeGlTraffic,
            removeGlBigdata = state.removeGlBigdata,
            removeGlUpload = state.removeGlUpload,
            removeGlSdk4Cloud = state.removeGlSdk4Cloud,
            removeGlDdns = state.removeGlDdns,
            removeGlS2s = state.removeGlS2s,
            removeGlTertf = state.removeGlTertf,
            removeGlGps = state.removeGlGps,
            removeGlSiderouter = state.removeGlSiderouter,
            vpnProtocol = state.vpnProtocol.name,
            vpnConfigPath = state.vpnConfigPath,
            vpnKillSwitch = state.vpnKillSwitch,
            installBlueMerle = state.installBlueMerle,
            blueMerleSource = state.blueMerleSource.name,
            blueMerleVersion = state.blueMerleFetchedVersion ?: state.blueMerleVersion,
            changeImei = state.changeImei,
            newImei = state.newImei,
            upgradeFirmware = state.upgradeFirmware,
            firmwareUrl = state.firmwareUrl,
            firmwareSource = state.firmwareSource.name,
            firmwareKeepConfig = state.firmwareKeepConfig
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
            "wanMac" to state.wanMac,
            "radio0Mac" to state.radio0Mac,
            "radio1Mac" to state.radio1Mac,
            "wirelessMacEnabled" to state.wirelessMacEnabled,
            "radio0Enabled" to state.radio0Enabled,
            "radio1Enabled" to state.radio1Enabled,
            "radio0TxPower" to state.radio0TxPower.dbm,
            "radio1TxPower" to state.radio1TxPower.dbm,
            "hostnameEnabled" to state.hostnameEnabled,
            "hostname" to state.hostname,
            "disableIpv6" to state.disableIpv6,
            "installLuci" to state.installLuci,
            "blockInboundWan" to state.blockInboundWan,
            "ttlBypassEnabled" to state.ttlBypassEnabled,
            "ttlValue" to state.ttlValue,
            "removeGlCloud" to state.removeGlCloud,
            "removeGlMqtt" to state.removeGlMqtt,
            "removeGlRtty" to state.removeGlRtty,
            "removeGlTraffic" to state.removeGlTraffic,
            "removeGlBigdata" to state.removeGlBigdata,
            "removeGlUpload" to state.removeGlUpload,
            "removeGlSdk4Cloud" to state.removeGlSdk4Cloud,
            "removeGlDdns" to state.removeGlDdns,
            "removeGlS2s" to state.removeGlS2s,
            "removeGlTertf" to state.removeGlTertf,
            "removeGlGps" to state.removeGlGps,
            "removeGlSiderouter" to state.removeGlSiderouter,
            "vpnProtocol" to state.vpnProtocol.name,
            "vpnConfigPath" to state.vpnConfigPath,
            "vpnKillSwitch" to state.vpnKillSwitch,
            "installBlueMerle" to state.installBlueMerle,
            "changeImei" to state.changeImei,
            "newImei" to state.newImei,
            "upgradeFirmware" to state.upgradeFirmware,
            "firmwareUrl" to state.firmwareUrl,
            "firmwareSource" to state.firmwareSource.name,
            "firmwareKeepConfig" to state.firmwareKeepConfig
        )
    }
}
