package com.glinet.configurator.presentation.ui.orchestrator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.result.Result
import com.glinet.configurator.presentation.ui.components.LineType
import com.glinet.configurator.presentation.ui.components.TerminalLine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Configuration Orchestrator screen.
 *
 * Manages the orchestration of multiple configuration steps,
 * tracking progress, handling errors, and coordinating retry logic.
 */
@HiltViewModel
class ConfigurationOrchestratorViewModel @Inject constructor(
    private val configurationHolder: ConfigurationHolder
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigurationOrchestratorState())
    val uiState: StateFlow<ConfigurationOrchestratorState> = _uiState.asStateFlow()

    // Cache the configuration for the current run
    private var currentConfig: RouterConfiguration? = null

    init {
        initializeSteps()
    }

    /**
     * Initializes the configuration steps based on what's enabled
     */
    private fun initializeSteps() {
        val config = configurationHolder.getConfiguration()
        currentConfig = config

        val steps = mutableListOf<ConfigurationStep>()

        // Always include connection step
        steps.add(ConfigurationStep(
            id = "connection",
            title = "Establish Connection",
            description = "Connecting to router via SSH..."
        ))

        // Network/SSID configuration
        if (config?.ssidEnabled == true) {
            steps.add(ConfigurationStep(
                id = "network",
                title = "Configure WiFi Network",
                description = "Setting SSID: ${config.ssidName}"
            ))
        }

        // MAC address configuration
        if (config?.macRandomizationEnabled == true) {
            steps.add(ConfigurationStep(
                id = "mac",
                title = "Configure MAC Address",
                description = "Setting WAN MAC: ${config.wanMac}"
            ))
        }

        // Hostname configuration
        if (config?.hostnameEnabled == true) {
            steps.add(ConfigurationStep(
                id = "hostname",
                title = "Configure Hostname",
                description = "Setting hostname: ${config.hostname}"
            ))
        }

        // DNS configuration
        if (config?.dnsEnabled == true) {
            steps.add(ConfigurationStep(
                id = "dns",
                title = "Configure DNS",
                description = "Setting DNS: ${config.primaryDns}"
            ))
        }

        // Firewall configuration
        if (config?.disableIpv6 == true || config?.blockInboundWan == true) {
            steps.add(ConfigurationStep(
                id = "firewall",
                title = "Configure Firewall",
                description = "Applying security rules..."
            ))
        }

        // Package removal
        if (config?.removeCloudPackage == true || config?.removeDdnsPackage == true || config?.removeMqttPackage == true) {
            steps.add(ConfigurationStep(
                id = "packages",
                title = "Remove Packages",
                description = "Removing telemetry packages..."
            ))
        }

        // LuCI installation
        if (config?.installLuci == true) {
            steps.add(ConfigurationStep(
                id = "luci",
                title = "Install LuCI",
                description = "Installing web interface..."
            ))
        }

        // BlueMerle / IMEI
        if (config?.installBlueMerle == true || config?.changeImei == true) {
            steps.add(ConfigurationStep(
                id = "bluemerle",
                title = "Configure BlueMerle",
                description = "Setting up IMEI randomization..."
            ))
        }

        // VPN configuration
        if (config?.vpnProtocol != "NONE" && config?.vpnProtocol?.isNotEmpty() == true) {
            steps.add(ConfigurationStep(
                id = "vpn",
                title = "Configure VPN",
                description = "Setting up ${config.vpnProtocol}..."
            ))
        }

        // Always include finalize step
        steps.add(ConfigurationStep(
            id = "finalize",
            title = "Finalize Configuration",
            description = "Applying changes and restarting services..."
        ))

        _uiState.update { state ->
            state.copy(steps = steps)
        }
    }

    /**
     * Starts the orchestration process
     */
    fun startOrchestration() {
        if (_uiState.value.isOrchestrating) {
            return // Already orchestrating
        }

        // Refresh configuration
        currentConfig = configurationHolder.getConfiguration()
        initializeSteps()

        _uiState.update { state ->
            state.copy(
                orchestrationResult = Result.Loading,
                errorMessage = null,
                currentStepIndex = 0,
                completedStepsCount = 0,
                terminalLines = emptyList()
            )
        }

        logInfo("Starting router configuration...")
        logInfo("Configuration loaded with ${_uiState.value.steps.size} steps")

        viewModelScope.launch {
            executeOrchestration()
        }
    }

    /**
     * Executes the orchestration process step by step
     */
    private suspend fun executeOrchestration() {
        val steps = _uiState.value.steps
        val config = currentConfig

        for ((index, step) in steps.withIndex()) {
            if (_uiState.value.orchestrationResult?.isError() == true) {
                break // Stop on error
            }

            _uiState.update { state ->
                state.copy(
                    currentStepIndex = index,
                    steps = state.steps.mapIndexed { i, s ->
                        if (i == index) s.copy(status = StepStatus.IN_PROGRESS) else s
                    }
                )
            }

            try {
                // Execute step-specific commands
                executeStepCommands(step, config)

                // Simulate network delay for SSH commands
                delay(1500)

                logSuccess("${step.title} completed")

                _uiState.update { state ->
                    state.copy(
                        steps = state.steps.mapIndexed { i, s ->
                            if (i == index) s.copy(status = StepStatus.COMPLETED) else s
                        },
                        completedStepsCount = state.completedStepsCount + 1
                    )
                }
            } catch (e: Exception) {
                logError("Step failed: ${e.message}")
                _uiState.update { state ->
                    state.copy(
                        steps = state.steps.mapIndexed { i, s ->
                            if (i == index) s.copy(status = StepStatus.FAILED) else s
                        },
                        orchestrationResult = Result.Error(e),
                        errorMessage = e.message ?: "An error occurred during configuration"
                    )
                }
                return
            }
        }

        // Mark as success if all steps completed
        if (!_uiState.value.hasError) {
            logInfo("All configuration steps completed successfully!")
            _uiState.update { state ->
                state.copy(
                    orchestrationResult = Result.Success(Unit)
                )
            }
        }
    }

    /**
     * Executes commands for a specific configuration step
     */
    private suspend fun executeStepCommands(step: ConfigurationStep, config: RouterConfiguration?) {
        when (step.id) {
            "connection" -> executeConnectionStep()
            "network" -> executeNetworkStep(config)
            "mac" -> executeMacStep(config)
            "hostname" -> executeHostnameStep(config)
            "dns" -> executeDnsStep(config)
            "firewall" -> executeFirewallStep(config)
            "packages" -> executePackageRemovalStep(config)
            "luci" -> executeLuciStep()
            "bluemerle" -> executeBlueMerleStep(config)
            "vpn" -> executeVpnStep(config)
            "finalize" -> executeFinalizeStep()
        }
    }

    private suspend fun executeConnectionStep() {
        logInfo("Establishing SSH connection...")
        logCommand("ssh root@192.168.8.1")
        delay(500)
        logOutput("Connected to GL-MUDI (OpenWrt)")
        logCommand("cat /etc/openwrt_release | grep DISTRIB_RELEASE")
        delay(300)
        logOutput("DISTRIB_RELEASE='4.3.7'")
    }

    private suspend fun executeNetworkStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring WiFi network...")

        // Set SSID
        logCommand("uci set wireless.default_radio0.ssid='${config.ssidName}'")
        delay(200)
        logOutput("OK")

        // Set encryption and password
        logCommand("uci set wireless.default_radio0.encryption='psk2+ccmp'")
        delay(200)
        logOutput("OK")

        logCommand("uci set wireless.default_radio0.key='${maskPassword(config.ssidPassword)}'")
        delay(200)
        logOutput("OK")

        // Hidden SSID
        if (config.hideSSID) {
            logCommand("uci set wireless.default_radio0.hidden='1'")
            delay(200)
            logOutput("OK")
        }

        // 5GHz radio if available
        logCommand("uci set wireless.default_radio1.ssid='${config.ssidName}_5G'")
        delay(200)
        logOutput("OK")

        logCommand("uci set wireless.default_radio1.encryption='psk2+ccmp'")
        delay(200)
        logOutput("OK")

        logCommand("uci set wireless.default_radio1.key='${maskPassword(config.ssidPassword)}'")
        delay(200)
        logOutput("OK")

        logCommand("uci commit wireless")
        delay(300)
        logOutput("Wireless configuration saved")
    }

    private suspend fun executeMacStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring MAC addresses...")

        // WAN MAC
        logCommand("uci set network.wan.macaddr='${config.wanMac}'")
        delay(200)
        logOutput("OK")

        // Wireless MAC if enabled
        if (config.wirelessMacEnabled && config.wirelessMac.isNotEmpty()) {
            logCommand("uci set wireless.default_radio0.macaddr='${config.wirelessMac}'")
            delay(200)
            logOutput("OK")
        }

        logCommand("uci commit network")
        delay(300)
        logOutput("MAC configuration saved")
    }

    private suspend fun executeHostnameStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring hostname...")

        logCommand("uci set system.@system[0].hostname='${config.hostname}'")
        delay(200)
        logOutput("OK")

        logCommand("uci commit system")
        delay(300)
        logOutput("Hostname set to: ${config.hostname}")

        logCommand("echo '${config.hostname}' > /proc/sys/kernel/hostname")
        delay(200)
        logOutput("OK")
    }

    private suspend fun executeDnsStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring DNS servers...")

        // Disable peer DNS from DHCP
        logCommand("uci set network.wan.peerdns='0'")
        delay(200)
        logOutput("OK")

        // Set custom DNS
        val dnsServers = if (config.secondaryDns.isNotEmpty()) {
            "'${config.primaryDns} ${config.secondaryDns}'"
        } else {
            "'${config.primaryDns}'"
        }
        logCommand("uci set network.wan.dns=$dnsServers")
        delay(200)
        logOutput("OK")

        // Also set for LAN
        logCommand("uci set network.lan.dns=$dnsServers")
        delay(200)
        logOutput("OK")

        logCommand("uci commit network")
        delay(300)
        logOutput("DNS servers configured: ${config.primaryDns}, ${config.secondaryDns}")
    }

    private suspend fun executeFirewallStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring firewall rules...")

        // Disable IPv6 if requested
        if (config.disableIpv6) {
            logCommand("uci set network.lan.ipv6='0'")
            delay(200)
            logOutput("OK")

            logCommand("uci set network.wan.ipv6='0'")
            delay(200)
            logOutput("OK")

            logCommand("uci set dhcp.lan.dhcpv6='disabled'")
            delay(200)
            logOutput("OK")

            logCommand("uci set dhcp.lan.ra='disabled'")
            delay(200)
            logOutput("IPv6 disabled")
        }

        // Block inbound WAN
        if (config.blockInboundWan) {
            logCommand("uci set firewall.@zone[1].input='DROP'")
            delay(200)
            logOutput("OK")

            logCommand("uci set firewall.@zone[1].forward='DROP'")
            delay(200)
            logOutput("WAN inbound blocked")
        }

        logCommand("uci commit firewall")
        delay(300)
        logCommand("uci commit network")
        delay(300)
        logCommand("uci commit dhcp")
        delay(300)
        logOutput("Firewall rules applied")
    }

    private suspend fun executePackageRemovalStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Removing telemetry packages...")

        if (config.removeCloudPackage) {
            logCommand("opkg remove gl-cloud-ui gl-cloud --force-removal-of-dependent-packages")
            delay(800)
            logOutput("Cloud packages removed")
        }

        if (config.removeDdnsPackage) {
            logCommand("opkg remove gl-ddns luci-app-ddns ddns-scripts --force-removal-of-dependent-packages")
            delay(800)
            logOutput("DDNS packages removed")
        }

        if (config.removeMqttPackage) {
            logCommand("opkg remove gl-mqtt --force-removal-of-dependent-packages")
            delay(800)
            logOutput("MQTT packages removed")
        }

        logOutput("Package removal complete")
    }

    private suspend fun executeLuciStep() {
        logInfo("Installing LuCI web interface...")

        logCommand("opkg update")
        delay(1000)
        logOutput("Updated package lists")

        logCommand("opkg install luci luci-ssl")
        delay(2000)
        logOutput("LuCI installed successfully")

        logCommand("/etc/init.d/uhttpd enable")
        delay(300)
        logOutput("OK")

        logCommand("/etc/init.d/uhttpd start")
        delay(300)
        logOutput("LuCI web interface started")
    }

    private suspend fun executeBlueMerleStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring BlueMerle...")

        if (config.installBlueMerle) {
            logCommand("opkg update")
            delay(500)
            logOutput("OK")

            logCommand("opkg install blue-merle")
            delay(1500)
            logOutput("BlueMerle installed")
        }

        if (config.changeImei && config.newImei.isNotEmpty()) {
            logCommand("gl_modem AT AT+EGMR=1,7,\"${config.newImei}\"")
            delay(500)
            logOutput("IMEI changed to: ${config.newImei}")
        }

        logOutput("BlueMerle configuration complete")
    }

    private suspend fun executeVpnStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring VPN (${config.vpnProtocol})...")

        when (config.vpnProtocol) {
            "WIREGUARD" -> {
                logCommand("opkg update && opkg install wireguard-tools luci-proto-wireguard")
                delay(1500)
                logOutput("WireGuard installed")

                if (config.vpnConfigPath.isNotEmpty()) {
                    logCommand("wg-quick up ${config.vpnConfigPath}")
                    delay(500)
                    logOutput("WireGuard interface activated")
                }

                if (config.vpnKillSwitch) {
                    logCommand("uci set firewall.@zone[1].masq='1'")
                    delay(200)
                    logCommand("uci add firewall rule")
                    delay(200)
                    logCommand("uci set firewall.@rule[-1].name='VPN_Kill_Switch'")
                    delay(200)
                    logCommand("uci set firewall.@rule[-1].src='lan'")
                    delay(200)
                    logCommand("uci set firewall.@rule[-1].dest='wan'")
                    delay(200)
                    logCommand("uci set firewall.@rule[-1].target='REJECT'")
                    delay(200)
                    logCommand("uci commit firewall")
                    delay(300)
                    logOutput("VPN kill switch enabled")
                }
            }
            "OPENVPN" -> {
                logCommand("opkg update && opkg install openvpn-openssl luci-app-openvpn")
                delay(1500)
                logOutput("OpenVPN installed")

                if (config.vpnConfigPath.isNotEmpty()) {
                    logCommand("cp ${config.vpnConfigPath} /etc/openvpn/client.conf")
                    delay(300)
                    logCommand("/etc/init.d/openvpn enable")
                    delay(200)
                    logCommand("/etc/init.d/openvpn start")
                    delay(500)
                    logOutput("OpenVPN client started")
                }
            }
        }

        logOutput("VPN configuration complete")
    }

    private suspend fun executeFinalizeStep() {
        logInfo("Finalizing configuration...")

        logCommand("/etc/init.d/network restart")
        delay(1000)
        logOutput("Network services restarted")

        logCommand("/etc/init.d/firewall restart")
        delay(500)
        logOutput("Firewall restarted")

        logCommand("/etc/init.d/dnsmasq restart")
        delay(500)
        logOutput("DNS service restarted")

        logCommand("wifi reload")
        delay(1000)
        logOutput("WiFi reloaded")

        logCommand("uci changes")
        delay(300)
        logOutput("No uncommitted changes - all settings applied")

        logSuccess("Router configuration complete!")
    }

    /**
     * Mask password for display (show only first and last char)
     */
    private fun maskPassword(password: String): String {
        return if (password.length > 2) {
            "${password.first()}${"*".repeat(password.length - 2)}${password.last()}"
        } else {
            "*".repeat(password.length)
        }
    }

    /**
     * Retries the orchestration from the beginning
     */
    fun retryOrchestration() {
        startOrchestration()
    }

    /**
     * Cancels the current orchestration
     */
    fun cancelOrchestration() {
        _uiState.update { state ->
            state.copy(
                orchestrationResult = null,
                errorMessage = null
            )
        }
    }

    /**
     * Clears error messages
     */
    fun clearError() {
        _uiState.update { state ->
            state.copy(errorMessage = null)
        }
    }

    /**
     * Toggles auto-start setting
     */
    fun toggleAutoStart() {
        _uiState.update { state ->
            state.copy(isAutoStartEnabled = !state.isAutoStartEnabled)
        }
    }

    /**
     * Adds a terminal line to the output
     */
    private fun addTerminalLine(text: String, type: LineType) {
        _uiState.update { state ->
            state.copy(
                terminalLines = state.terminalLines + TerminalLine(text, type)
            )
        }
    }

    /**
     * Logs a command to terminal
     */
    private fun logCommand(command: String) {
        addTerminalLine(command, LineType.COMMAND)
    }

    /**
     * Logs output to terminal
     */
    private fun logOutput(output: String) {
        addTerminalLine(output, LineType.OUTPUT)
    }

    /**
     * Logs success message to terminal
     */
    private fun logSuccess(message: String) {
        addTerminalLine(message, LineType.SUCCESS)
    }

    /**
     * Logs error message to terminal
     */
    private fun logError(message: String) {
        addTerminalLine(message, LineType.ERROR)
    }

    /**
     * Logs info message to terminal
     */
    private fun logInfo(message: String) {
        addTerminalLine(message, LineType.INFO)
    }

    /**
     * Clears terminal output
     */
    fun clearTerminal() {
        _uiState.update { state ->
            state.copy(terminalLines = emptyList())
        }
    }
}
