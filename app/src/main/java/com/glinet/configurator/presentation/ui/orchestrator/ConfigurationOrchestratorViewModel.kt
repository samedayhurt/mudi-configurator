package com.glinet.configurator.presentation.ui.orchestrator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.core.result.Result
import com.glinet.configurator.presentation.ui.components.LineType
import com.glinet.configurator.presentation.ui.components.TerminalLine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * ViewModel for Configuration Orchestrator screen.
 *
 * Manages the orchestration of multiple configuration steps,
 * tracking progress, handling errors, and coordinating retry logic.
 * Executes real SSH commands to configure the router.
 */
@HiltViewModel
class ConfigurationOrchestratorViewModel @Inject constructor(
    private val configurationHolder: ConfigurationHolder,
    private val sshConnectionHolder: SshConnectionHolder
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

        // Always include connection verification step
        steps.add(ConfigurationStep(
            id = "connection",
            title = "Verify Connection",
            description = "Verifying SSH connection to router..."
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

        // Add verification step
        steps.add(ConfigurationStep(
            id = "verify",
            title = "Verify Configuration",
            description = "Verifying all settings were applied..."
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
                withContext(Dispatchers.IO) {
                    executeStepCommands(step, config)
                }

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
            "verify" -> executeVerificationStep(config)
        }
    }

    /**
     * Execute a command and log it to terminal
     */
    private fun runCommand(command: String): String {
        logCommand(command)
        return try {
            val output = sshConnectionHolder.executeCommand(command)
            if (output.isNotBlank()) {
                output.trim().lines().forEach { line ->
                    logOutput(line)
                }
            }
            output.trim()
        } catch (e: Exception) {
            logError("Command failed: ${e.message}")
            throw e
        }
    }

    /**
     * Execute a command silently (without logging output)
     */
    private fun runCommandSilent(command: String): String {
        logCommand(command)
        return try {
            sshConnectionHolder.executeCommand(command).trim()
        } catch (e: Exception) {
            logError("Command failed: ${e.message}")
            throw e
        }
    }

    private suspend fun executeConnectionStep() {
        logInfo("Verifying SSH connection...")

        // Ensure we're connected
        sshConnectionHolder.ensureConnected()

        // Test connection with a simple command
        val output = runCommand("cat /etc/openwrt_release | grep DISTRIB_RELEASE")
        logSuccess("Connected to router: $output")
    }

    private suspend fun executeNetworkStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring WiFi network...")

        // Set 2.4GHz SSID
        runCommand("uci set wireless.default_radio0.ssid='${config.ssidName}'")

        // Set encryption
        runCommand("uci set wireless.default_radio0.encryption='psk2+ccmp'")

        // Set password
        runCommandSilent("uci set wireless.default_radio0.key='${config.ssidPassword}'")
        logOutput("Password set (hidden)")

        // Hidden SSID
        if (config.hideSSID) {
            runCommand("uci set wireless.default_radio0.hidden='1'")
        }

        // Also configure 5GHz radio if exists
        try {
            runCommand("uci set wireless.default_radio1.ssid='${config.ssidName}_5G'")
            runCommand("uci set wireless.default_radio1.encryption='psk2+ccmp'")
            runCommandSilent("uci set wireless.default_radio1.key='${config.ssidPassword}'")
            logOutput("5GHz password set (hidden)")
            if (config.hideSSID) {
                runCommand("uci set wireless.default_radio1.hidden='1'")
            }
        } catch (e: Exception) {
            logInfo("5GHz radio not available or already configured")
        }

        // Commit changes
        runCommand("uci commit wireless")
    }

    private suspend fun executeMacStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring MAC addresses...")

        // WAN MAC
        runCommand("uci set network.wan.macaddr='${config.wanMac}'")

        // Wireless MAC if enabled
        if (config.wirelessMacEnabled && config.wirelessMac.isNotEmpty()) {
            runCommand("uci set wireless.default_radio0.macaddr='${config.wirelessMac}'")
        }

        // Commit changes
        runCommand("uci commit network")
        runCommand("uci commit wireless")
    }

    private suspend fun executeHostnameStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring hostname...")

        runCommand("uci set system.@system[0].hostname='${config.hostname}'")
        runCommand("uci commit system")

        // Apply hostname immediately
        runCommand("echo '${config.hostname}' > /proc/sys/kernel/hostname")
    }

    private suspend fun executeDnsStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring DNS servers...")

        // Disable peer DNS from DHCP
        runCommand("uci set network.wan.peerdns='0'")

        // Set custom DNS
        val dnsServers = if (config.secondaryDns.isNotEmpty()) {
            "${config.primaryDns} ${config.secondaryDns}"
        } else {
            config.primaryDns
        }
        runCommand("uci set network.wan.dns='$dnsServers'")
        runCommand("uci set network.lan.dns='$dnsServers'")

        // Commit changes
        runCommand("uci commit network")
    }

    private suspend fun executeFirewallStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring firewall rules...")

        // Disable IPv6 if requested
        if (config.disableIpv6) {
            runCommand("uci set network.lan.ipv6='0'")
            runCommand("uci set network.wan.ipv6='0'")

            try {
                runCommand("uci set dhcp.lan.dhcpv6='disabled'")
                runCommand("uci set dhcp.lan.ra='disabled'")
            } catch (e: Exception) {
                logInfo("DHCPv6 settings may not exist")
            }
        }

        // Block inbound WAN
        if (config.blockInboundWan) {
            runCommand("uci set firewall.@zone[1].input='DROP'")
            runCommand("uci set firewall.@zone[1].forward='DROP'")
        }

        // Commit changes
        runCommand("uci commit firewall")
        runCommand("uci commit network")
        try {
            runCommand("uci commit dhcp")
        } catch (e: Exception) {
            // dhcp config may not need committing
        }
    }

    private suspend fun executePackageRemovalStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Removing telemetry packages...")

        if (config.removeCloudPackage) {
            try {
                runCommand("opkg remove gl-cloud-ui gl-cloud --force-removal-of-dependent-packages 2>/dev/null || true")
            } catch (e: Exception) {
                logInfo("Cloud packages may not be installed")
            }
        }

        if (config.removeDdnsPackage) {
            try {
                runCommand("opkg remove gl-ddns luci-app-ddns ddns-scripts --force-removal-of-dependent-packages 2>/dev/null || true")
            } catch (e: Exception) {
                logInfo("DDNS packages may not be installed")
            }
        }

        if (config.removeMqttPackage) {
            try {
                runCommand("opkg remove gl-mqtt --force-removal-of-dependent-packages 2>/dev/null || true")
            } catch (e: Exception) {
                logInfo("MQTT packages may not be installed")
            }
        }
    }

    private suspend fun executeLuciStep() {
        logInfo("Installing LuCI web interface...")

        runCommand("opkg update")
        runCommand("opkg install luci luci-ssl")
        runCommand("/etc/init.d/uhttpd enable")
        runCommand("/etc/init.d/uhttpd start")
    }

    private suspend fun executeBlueMerleStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring BlueMerle...")

        if (config.installBlueMerle) {
            runCommand("opkg update")
            try {
                runCommand("opkg install blue-merle")
            } catch (e: Exception) {
                logInfo("BlueMerle may need manual installation")
            }
        }

        if (config.changeImei && config.newImei.isNotEmpty()) {
            runCommand("gl_modem AT AT+EGMR=1,7,\"${config.newImei}\"")
        }
    }

    private suspend fun executeVpnStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring VPN (${config.vpnProtocol})...")

        when (config.vpnProtocol) {
            "WIREGUARD" -> {
                runCommand("opkg update")
                runCommand("opkg install wireguard-tools luci-proto-wireguard")

                if (config.vpnKillSwitch) {
                    runCommand("uci set firewall.@zone[1].masq='1'")
                    runCommand("uci add firewall rule")
                    runCommand("uci set firewall.@rule[-1].name='VPN_Kill_Switch'")
                    runCommand("uci set firewall.@rule[-1].src='lan'")
                    runCommand("uci set firewall.@rule[-1].dest='wan'")
                    runCommand("uci set firewall.@rule[-1].target='REJECT'")
                    runCommand("uci commit firewall")
                }
            }
            "OPENVPN" -> {
                runCommand("opkg update")
                runCommand("opkg install openvpn-openssl luci-app-openvpn")
                runCommand("/etc/init.d/openvpn enable")
            }
        }
    }

    private suspend fun executeFinalizeStep() {
        logInfo("Finalizing configuration...")

        runCommand("/etc/init.d/network restart")
        delay(2000) // Wait for network to restart

        runCommand("/etc/init.d/firewall restart")

        try {
            runCommand("/etc/init.d/dnsmasq restart")
        } catch (e: Exception) {
            logInfo("dnsmasq restart skipped")
        }

        runCommand("wifi reload")
        delay(2000) // Wait for wifi to reload

        // Check for uncommitted changes
        val changes = runCommand("uci changes")
        if (changes.isBlank()) {
            logSuccess("All settings committed successfully")
        } else {
            logInfo("Remaining changes: $changes")
            runCommand("uci commit")
        }
    }

    /**
     * Verification step - checks all configured settings
     */
    private suspend fun executeVerificationStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Verifying configuration changes...")
        logOutput("=" .repeat(50))

        var passCount = 0
        var failCount = 0

        // Verify WiFi settings
        if (config.ssidEnabled) {
            logInfo("Checking WiFi configuration...")

            val ssid = runCommandSilent("uci get wireless.default_radio0.ssid 2>/dev/null || echo ''")
            if (verifyValue("SSID (2.4GHz)", config.ssidName, ssid)) passCount++ else failCount++

            val encryption = runCommandSilent("uci get wireless.default_radio0.encryption 2>/dev/null || echo ''")
            if (encryption.contains("psk2")) {
                logSuccess("[PASS] Encryption: $encryption")
                passCount++
            } else {
                logError("[FAIL] Encryption: expected psk2, got $encryption")
                failCount++
            }
        }

        // Verify MAC addresses
        if (config.macRandomizationEnabled) {
            logInfo("Checking MAC configuration...")

            val wanMac = runCommandSilent("uci get network.wan.macaddr 2>/dev/null || echo ''")
            if (verifyValue("WAN MAC", config.wanMac.lowercase(), wanMac.lowercase())) passCount++ else failCount++
        }

        // Verify hostname
        if (config.hostnameEnabled) {
            logInfo("Checking hostname...")

            val hostname = runCommandSilent("uci get system.@system[0].hostname 2>/dev/null || echo ''")
            if (verifyValue("Hostname (UCI)", config.hostname, hostname)) passCount++ else failCount++

            val activeHostname = runCommandSilent("cat /proc/sys/kernel/hostname")
            if (verifyValue("Active Hostname", config.hostname, activeHostname)) passCount++ else failCount++
        }

        // Verify DNS
        if (config.dnsEnabled) {
            logInfo("Checking DNS configuration...")

            val peerdns = runCommandSilent("uci get network.wan.peerdns 2>/dev/null || echo ''")
            if (verifyValue("Peer DNS disabled", "0", peerdns)) passCount++ else failCount++

            val dns = runCommandSilent("uci get network.wan.dns 2>/dev/null || echo ''")
            if (dns.contains(config.primaryDns)) {
                logSuccess("[PASS] DNS contains: ${config.primaryDns}")
                passCount++
            } else {
                logError("[FAIL] DNS: expected ${config.primaryDns}, got $dns")
                failCount++
            }
        }

        // Verify IPv6
        if (config.disableIpv6) {
            logInfo("Checking IPv6 status...")

            val ipv6 = runCommandSilent("uci get network.wan.ipv6 2>/dev/null || echo ''")
            if (verifyValue("IPv6 (WAN)", "0", ipv6)) passCount++ else failCount++
        }

        // Verify firewall
        if (config.blockInboundWan) {
            logInfo("Checking firewall rules...")

            val input = runCommandSilent("uci get firewall.@zone[1].input 2>/dev/null || echo ''")
            if (input.uppercase() == "DROP") {
                logSuccess("[PASS] WAN Input Policy: DROP")
                passCount++
            } else {
                logError("[FAIL] WAN Input Policy: expected DROP, got $input")
                failCount++
            }
        }

        // Verify packages removed
        if (config.removeCloudPackage) {
            val check = runCommandSilent("opkg list-installed | grep -c gl-cloud || echo '0'")
            if (check.trim() == "0") {
                logSuccess("[PASS] gl-cloud packages removed")
                passCount++
            } else {
                logError("[FAIL] gl-cloud packages still installed")
                failCount++
            }
        }

        // Final summary
        logOutput("=" .repeat(50))
        logInfo("Verification Summary")
        logOutput("=" .repeat(50))

        if (failCount == 0) {
            logSuccess("All $passCount checks PASSED")
            logSuccess("Configuration verified successfully!")
        } else {
            logOutput("Passed: $passCount")
            logError("Failed: $failCount")
            if (failCount > passCount) {
                throw Exception("Verification failed: $failCount checks did not pass")
            } else {
                logInfo("Some checks failed but majority passed - review above for details")
            }
        }
    }

    /**
     * Helper to verify and log a value check
     */
    private fun verifyValue(name: String, expected: String, actual: String): Boolean {
        return if (expected.trim() == actual.trim()) {
            logSuccess("[PASS] $name: $actual")
            true
        } else {
            logError("[FAIL] $name: expected '$expected', got '$actual'")
            false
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
        // Mask passwords in command display
        val maskedCommand = command.replace(Regex("key='[^']*'"), "key='********'")
            .replace(Regex("password='[^']*'"), "password='********'")
        addTerminalLine(maskedCommand, LineType.COMMAND)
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
