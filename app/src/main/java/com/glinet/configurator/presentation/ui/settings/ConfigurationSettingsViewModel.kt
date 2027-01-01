package com.glinet.configurator.presentation.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.util.LocalFiles
import com.glinet.configurator.core.util.RouterMacOui
import com.glinet.configurator.data.datasource.remote.bluemerle.BlueMerleInstaller
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.security.SecureRandom
import javax.inject.Inject
import kotlin.random.asKotlinRandom

/**
 * ViewModel for Configuration Settings screen.
 */
@HiltViewModel
class ConfigurationSettingsViewModel @Inject constructor(
    private val configurationHolder: ConfigurationHolder,
    private val blueMerleInstaller: BlueMerleInstaller,
    private val localFiles: LocalFiles
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigurationSettingsState())
    val uiState: StateFlow<ConfigurationSettingsState> = _uiState.asStateFlow()

    private val random = SecureRandom().asKotlinRandom()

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
     * Pre-fill the settings form with current router configuration.
     *
     * The MAC addresses are generated instead: filling in the current ones
     * would "spoof" the router's own addresses.
     */
    private fun prefillFromCurrentConfig(config: RouterConfiguration) {
        val provider = DnsProvider.entries.find {
            it != DnsProvider.CUSTOM && it.primary == config.primaryDns && it.secondary == config.secondaryDns
        } ?: if (config.dnsEnabled) DnsProvider.CUSTOM else _uiState.value.dnsProvider
        _uiState.update { state ->
            state.copy(
                ssidName = config.ssidName.ifEmpty { state.ssidName },
                hideSSID = config.hideSSID,
                radio0Enabled = config.radio0Enabled,
                radio1Enabled = config.radio1Enabled,
                hostname = config.hostname.ifEmpty { state.hostname },
                dnsProvider = provider,
                customPrimaryDns = config.primaryDns,
                customSecondaryDns = config.secondaryDns,
                dnsEnabled = config.dnsEnabled,
                disableIpv6 = config.disableIpv6,
                blockInboundWan = config.blockInboundWan,
                installLuci = config.installLuci,
                ttlBypassEnabled = config.ttlBypassEnabled,
                ttlValue = config.ttlValue,
                detectedRouterModel = config.routerModel,
                currentFirmwareVersion = config.firmwareVersion
            )
        }
        regenerateAllMacs()
    }

    // Network Settings
    fun toggleSsidEnabled() {
        _uiState.update { it.copy(ssidEnabled = !it.ssidEnabled) }
    }

    fun updateSsidName(name: String) {
        _uiState.update { it.copy(ssidName = name, ssidError = SettingsValidation.ssidError(name)) }
    }

    fun updateSsidPassword(password: String) {
        val error = if (password.isEmpty()) null else SettingsValidation.passwordError(password)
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
        password.append(lowercase.random(random))
        password.append(uppercase.random(random))
        password.append(digits.random(random))
        password.append(special.random(random))

        // Fill the rest randomly
        repeat(length - 4) {
            password.append(allChars.random(random))
        }

        // Shuffle the password
        return password.toString().toList().shuffled(random).joinToString("")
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
        val number = (10..99).random(random)
        return "${adjectives.random(random)}${nouns.random(random)}$number"
    }

    // DNS Settings
    fun toggleDnsEnabled() {
        _uiState.update { it.copy(dnsEnabled = !it.dnsEnabled) }
    }

    fun selectDnsProvider(provider: DnsProvider) {
        _uiState.update { it.copy(dnsProvider = provider, dnsError = null) }
    }

    fun updateCustomPrimaryDns(dns: String) {
        _uiState.update { it.copy(customPrimaryDns = dns, dnsError = dnsError(dns, it.customSecondaryDns)) }
    }

    fun updateCustomSecondaryDns(dns: String) {
        _uiState.update { it.copy(customSecondaryDns = dns, dnsError = dnsError(it.customPrimaryDns, dns)) }
    }

    private fun dnsError(vararg servers: String): String? =
        if (servers.any { it.isNotEmpty() && !SettingsValidation.isValidIp(it) }) "Invalid IP address" else null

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
        _uiState.update { it.copy(wanMac = mac.uppercase(), macError = macError(mac)) }
    }

    fun updateManualRadio0Mac(mac: String) {
        _uiState.update { it.copy(radio0Mac = mac.uppercase(), macError = macError(mac)) }
    }

    fun updateManualRadio1Mac(mac: String) {
        _uiState.update { it.copy(radio1Mac = mac.uppercase(), macError = macError(mac)) }
    }

    private fun macError(mac: String): String? =
        if (mac.isEmpty() || RouterMacOui.isValidMacFormat(mac)) null
        else "Not a usable MAC address (XX:XX:XX:XX:XX:XX)"

    fun toggleWirelessMacEnabled() {
        _uiState.update { it.copy(wirelessMacEnabled = !it.wirelessMacEnabled) }
    }

    // Radio Settings. One radio always stays on, or the router loses its WiFi.
    fun toggleRadio0Enabled() {
        _uiState.update { it.copy(radio0Enabled = !it.radio0Enabled || !it.radio1Enabled) }
    }

    fun toggleRadio1Enabled() {
        _uiState.update { it.copy(radio1Enabled = !it.radio1Enabled || !it.radio0Enabled) }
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
        _uiState.update { it.copy(hostname = hostname, hostnameError = SettingsValidation.hostnameError(hostname)) }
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
        val number = (100..999).random(random)
        return "${prefixes.random(random)}-${suffixes.random(random)}-$number"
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
        _uiState.update {
            it.copy(
                vpnProtocol = protocol,
                // A file for the other kind of VPN is of no use.
                vpnConfigName = if (protocol == it.vpnProtocol) it.vpnConfigName else "",
                vpnConfigContent = if (protocol == it.vpnProtocol) it.vpnConfigContent else "",
                vpnError = null
            )
        }
    }

    /** Loads a VPN configuration file chosen with the file picker. */
    fun loadVpnFile(uri: String) {
        viewModelScope.launch {
            try {
                val (name, content) = withContext(Dispatchers.IO) {
                    localFiles.displayName(uri) to localFiles.readText(uri)
                }
                setVpnConfig(name, content)
            } catch (e: IOException) {
                _uiState.update { it.copy(vpnError = "Could not read the file: ${e.message}") }
            } catch (e: SecurityException) {
                _uiState.update { it.copy(vpnError = "Could not read the file: ${e.message}") }
            }
        }
    }

    fun setVpnConfig(name: String, content: String) {
        val protocol = SettingsValidation.vpnProtocolOf(content)
        _uiState.update {
            if (protocol == null) {
                it.copy(vpnError = "This is neither a WireGuard nor an OpenVPN configuration")
            } else {
                it.copy(vpnProtocol = protocol, vpnConfigName = name, vpnConfigContent = content, vpnError = null)
            }
        }
    }

    fun toggleVpnKillSwitch() {
        _uiState.update { it.copy(vpnKillSwitch = !it.vpnKillSwitch) }
    }

    // BlueMerle Settings
    fun toggleInstallBlueMerle() {
        _uiState.update { it.copy(installBlueMerle = !it.installBlueMerle) }
    }

    fun toggleBlueMerleAllowUntested() {
        _uiState.update { it.copy(blueMerleAllowUntested = !it.blueMerleAllowUntested) }
    }

    fun toggleChangeImei() {
        _uiState.update { it.copy(changeImei = !it.changeImei) }
    }

    fun updateImei(imei: String) {
        val filtered = imei.filter { it.isDigit() }.take(15)
        val error = when {
            filtered.isNotEmpty() && filtered.length != 15 -> "IMEI must be 15 digits"
            filtered.isNotEmpty() && !SettingsValidation.isValidImei(filtered) -> "Invalid IMEI checksum"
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
        ).random(random)
        val serial = (100000..999999).random(random).toString()
        val partialImei = tac + serial
        val checkDigit = SettingsValidation.luhnCheckDigit(partialImei)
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

    fun selectFirmwareFile(uri: String) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { localFiles.displayName(uri) }
            _uiState.update { it.copy(firmwareFileUri = uri, firmwareFileName = name) }
        }
    }

    /**
     * Hands the chosen settings to the configuration screen.
     */
    fun saveConfiguration() {
        val state = _uiState.value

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
            vpnConfigContent = state.vpnConfigContent,
            vpnKillSwitch = state.vpnKillSwitch,
            installBlueMerle = state.installBlueMerle,
            blueMerleSource = state.blueMerleSource.name,
            blueMerleVersion = state.blueMerleVersion,
            blueMerleAllowUntested = state.blueMerleAllowUntested,
            changeImei = state.changeImei,
            newImei = state.newImei,
            upgradeFirmware = state.upgradeFirmware,
            firmwareUrl = if (state.firmwareSource == FirmwareSource.LOCAL_FILE) state.firmwareFileUri else state.firmwareUrl,
            firmwareSource = state.firmwareSource.name,
            firmwareKeepConfig = state.firmwareKeepConfig
        )

        configurationHolder.setConfiguration(config)
    }
}
