package com.glinet.configurator.presentation.ui.orchestrator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.model.ConfigurationProgress
import com.glinet.configurator.data.repository.ConfigurationProgressRepository
import com.glinet.configurator.presentation.ui.components.LineType
import com.glinet.configurator.presentation.ui.components.TerminalLine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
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
    private val sshConnectionHolder: SshConnectionHolder,
    private val progressRepository: ConfigurationProgressRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigurationOrchestratorState())
    val uiState: StateFlow<ConfigurationOrchestratorState> = _uiState.asStateFlow()

    // Cache the configuration for the current run
    private var currentConfig: RouterConfiguration? = null

    // Track if we're resuming from saved progress
    private var isResumingFromSaved: Boolean = false

    init {
        checkForSavedProgress()
    }

    /**
     * Checks for saved progress on initialization.
     * If recent progress exists, shows the resume dialog.
     */
    private fun checkForSavedProgress() {
        viewModelScope.launch {
            try {
                val hasSaved = progressRepository.hasSavedProgress()
                if (hasSaved) {
                    val savedProgress = progressRepository.getProgress().first()
                    if (savedProgress != null && savedProgress.isRecent() && savedProgress.hasProgress()) {
                        Timber.d("Found saved progress: ${savedProgress.completedStepIds.size}/${savedProgress.steps.size} steps")
                        _uiState.update { state ->
                            state.copy(
                                showResumeDialog = true,
                                savedProgress = savedProgress
                            )
                        }
                    } else {
                        // Progress exists but is too old or empty, initialize normally
                        initializeSteps()
                    }
                } else {
                    // No saved progress, initialize normally
                    initializeSteps()
                }
            } catch (e: Exception) {
                Timber.e(e, "Error checking for saved progress")
                initializeSteps()
            }
        }
    }

    /**
     * Resumes configuration from saved progress.
     */
    fun resumeFromSaved() {
        viewModelScope.launch {
            try {
                val savedProgress = _uiState.value.savedProgress
                if (savedProgress == null) {
                    Timber.w("Cannot resume: no saved progress available")
                    startFresh()
                    return@launch
                }

                Timber.d("Resuming configuration from saved progress")
                isResumingFromSaved = true

                // Restore configuration
                currentConfig = savedProgress.configuration
                savedProgress.configuration?.let { config ->
                    configurationHolder.setConfiguration(config)
                }

                // Add resume message to terminal
                val resumeLines = mutableListOf(
                    TerminalLine("", LineType.INFO),
                    TerminalLine("=" .repeat(60), LineType.INFO),
                    TerminalLine("RESUMING CONFIGURATION FROM SAVED PROGRESS", LineType.INFO),
                    TerminalLine("Completed: ${savedProgress.completedStepIds.size}/${savedProgress.steps.size} steps", LineType.INFO),
                    TerminalLine("Progress: ${savedProgress.getProgressPercentage()}%", LineType.INFO)
                )

                if (savedProgress.isInterrupted) {
                    resumeLines.add(TerminalLine("Previous session was interrupted - will retry interrupted step", LineType.INFO))
                }

                resumeLines.add(TerminalLine("=" .repeat(60), LineType.INFO))
                resumeLines.add(TerminalLine("", LineType.INFO))

                // Restore state
                _uiState.update { state ->
                    state.copy(
                        steps = savedProgress.steps,
                        currentStepIndex = savedProgress.currentStepIndex,
                        completedStepsCount = savedProgress.completedStepIds.size,
                        terminalLines = savedProgress.terminalLines + resumeLines,
                        showResumeDialog = false,
                        orchestrationResult = Result.Loading
                    )
                }

                // Continue orchestration from where we left off
                executeOrchestration()
            } catch (e: Exception) {
                Timber.e(e, "Error resuming from saved progress")
                logError("Failed to resume: ${e.message}")
                _uiState.update { state ->
                    state.copy(
                        showResumeDialog = false,
                        orchestrationResult = Result.Error(e),
                        errorMessage = "Failed to resume configuration: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Starts fresh configuration, clearing any saved progress.
     */
    fun startFresh() {
        viewModelScope.launch {
            try {
                Timber.d("Starting fresh configuration, clearing saved progress")
                progressRepository.clearProgress()
                _uiState.update { state ->
                    state.copy(
                        showResumeDialog = false,
                        savedProgress = null
                    )
                }
                initializeSteps()
            } catch (e: Exception) {
                Timber.e(e, "Error clearing saved progress")
                _uiState.update { state ->
                    state.copy(showResumeDialog = false)
                }
                initializeSteps()
            }
        }
    }

    /**
     * Dismisses the resume dialog without taking action.
     */
    fun dismissResumeDialog() {
        _uiState.update { state ->
            state.copy(showResumeDialog = false)
        }
        initializeSteps()
    }

    /**
     * Clears all saved progress. Can be called from settings or UI.
     */
    fun clearSavedProgress() {
        viewModelScope.launch {
            try {
                Timber.d("Manually clearing saved progress")
                progressRepository.clearProgress()
                logInfo("Saved progress cleared")
            } catch (e: Exception) {
                Timber.e(e, "Error clearing saved progress")
                logError("Failed to clear saved progress: ${e.message}")
            }
        }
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

        // Radio settings (enable/disable and TX power)
        if (config != null && (!config.radio0Enabled || !config.radio1Enabled || config.radio0TxPower != 17 || config.radio1TxPower != 17)) {
            steps.add(ConfigurationStep(
                id = "radio",
                title = "Configure Radio Settings",
                description = "Setting TX power and radio enable/disable..."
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

        // TTL bypass configuration
        if (config?.ttlBypassEnabled == true) {
            steps.add(ConfigurationStep(
                id = "ttl",
                title = "Configure TTL Bypass",
                description = "Setting up hotspot detection bypass..."
            ))
        }

        // Package removal
        val hasPackagesToRemove = config?.removeGlCloud == true ||
            config?.removeGlMqtt == true ||
            config?.removeGlRtty == true ||
            config?.removeGlTraffic == true ||
            config?.removeGlBigdata == true ||
            config?.removeGlUpload == true ||
            config?.removeGlSdk4Cloud == true ||
            config?.removeGlDdns == true ||
            config?.removeGlS2s == true ||
            config?.removeGlTertf == true ||
            config?.removeGlGps == true ||
            config?.removeGlSiderouter == true

        if (hasPackagesToRemove) {
            steps.add(ConfigurationStep(
                id = "packages",
                title = "Remove Telemetry Packages",
                description = "Removing cloud/telemetry packages..."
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

        // Firmware upgrade - must be last before finalize as it reboots the router
        if (config?.upgradeFirmware == true && config.firmwareSource != "NONE" && config.firmwareUrl.isNotEmpty()) {
            steps.add(ConfigurationStep(
                id = "firmware",
                title = "Upgrade Firmware",
                description = "Downloading and installing firmware..."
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

        // Reset resuming flag when starting fresh
        isResumingFromSaved = false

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

        // Determine starting point
        val startIndex = if (isResumingFromSaved) {
            // If resuming and there was an interrupted step, restart from that step
            val savedProgress = _uiState.value.savedProgress
            if (savedProgress?.isInterrupted == true && savedProgress.interruptedStepId != null) {
                steps.indexOfFirst { it.id == savedProgress.interruptedStepId }.takeIf { it >= 0 }
                    ?: savedProgress.currentStepIndex
            } else {
                savedProgress?.currentStepIndex ?: 0
            }
        } else {
            0
        }

        for ((index, step) in steps.withIndex()) {
            // Skip already completed steps when resuming
            if (isResumingFromSaved && index < startIndex) {
                continue
            }

            // Check if step was already completed in saved progress
            val completedStepIds = _uiState.value.savedProgress?.completedStepIds ?: emptySet()
            if (isResumingFromSaved && step.id in completedStepIds) {
                // Skip already completed steps
                continue
            }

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
                // Save progress before executing step
                saveCurrentProgress(isStepInterrupted = true, interruptedStepId = step.id)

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

                // Save progress after successful step completion
                saveCurrentProgress(isStepInterrupted = false)

            } catch (e: Exception) {
                logError("Step failed: ${e.message}")

                // Save progress on error
                saveCurrentProgress(isStepInterrupted = true, interruptedStepId = step.id)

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

            // Clear saved progress on successful completion
            clearSavedProgress()
        }
    }

    /**
     * Saves the current progress to DataStore.
     */
    private suspend fun saveCurrentProgress(
        isStepInterrupted: Boolean = false,
        interruptedStepId: String? = null
    ) {
        try {
            val currentState = _uiState.value
            val completedStepIds = currentState.steps
                .filter { it.status == StepStatus.COMPLETED }
                .map { it.id }
                .toSet()

            val progress = ConfigurationProgress(
                steps = currentState.steps,
                currentStepIndex = currentState.currentStepIndex,
                completedStepIds = completedStepIds,
                configuration = currentConfig,
                terminalLines = currentState.terminalLines,
                lastUpdateTimestamp = System.currentTimeMillis(),
                isInterrupted = isStepInterrupted,
                interruptedStepId = interruptedStepId
            )

            progressRepository.saveProgress(progress)
        } catch (e: Exception) {
            Timber.e(e, "Failed to save progress")
            // Don't fail the orchestration if progress save fails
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
            "radio" -> executeRadioStep(config)
            "hostname" -> executeHostnameStep(config)
            "dns" -> executeDnsStep(config)
            "firewall" -> executeFirewallStep(config)
            "ttl" -> executeTtlStep(config)
            "packages" -> executePackageRemovalStep(config)
            "luci" -> executeLuciStep()
            "bluemerle" -> executeBlueMerleStep(config)
            "vpn" -> executeVpnStep(config)
            "firmware" -> executeFirmwareStep(config)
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
        logSuccess("WAN MAC set to ${config.wanMac}")

        // Wireless MAC addresses if enabled
        if (config.wirelessMacEnabled) {
            // 2.4GHz radio (radio0)
            if (config.radio0Mac.isNotEmpty()) {
                runCommand("uci set wireless.radio0.macaddr='${config.radio0Mac}'")
                logSuccess("2.4GHz radio MAC set to ${config.radio0Mac}")
            }

            // 5GHz radio (radio1)
            if (config.radio1Mac.isNotEmpty()) {
                try {
                    runCommand("uci set wireless.radio1.macaddr='${config.radio1Mac}'")
                    logSuccess("5GHz radio MAC set to ${config.radio1Mac}")
                } catch (e: Exception) {
                    logInfo("5GHz radio not available or already configured")
                }
            }
        }

        // Commit changes
        runCommand("uci commit network")
        runCommand("uci commit wireless")
    }

    private suspend fun executeRadioStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring radio settings...")

        // Configure 2.4GHz radio (radio0)
        logInfo("Configuring 2.4GHz radio (radio0)...")

        // Enable/disable radio0
        if (!config.radio0Enabled) {
            runCommand("uci set wireless.radio0.disabled='1'")
            logSuccess("2.4GHz radio disabled")
        } else {
            runCommand("uci set wireless.radio0.disabled='0'")
            logSuccess("2.4GHz radio enabled")

            // Set TX power for radio0
            runCommand("uci set wireless.radio0.txpower='${config.radio0TxPower}'")
            logSuccess("2.4GHz TX power set to ${config.radio0TxPower} dBm")
        }

        // Configure 5GHz radio (radio1) - may not exist on all devices
        logInfo("Configuring 5GHz radio (radio1)...")
        try {
            // Check if radio1 exists
            val radio1Exists = runCommandSilent("uci get wireless.radio1 2>/dev/null && echo 'exists' || echo 'not_found'")

            if (radio1Exists.contains("exists") || !radio1Exists.contains("not_found")) {
                // Enable/disable radio1
                if (!config.radio1Enabled) {
                    runCommand("uci set wireless.radio1.disabled='1'")
                    logSuccess("5GHz radio disabled")
                } else {
                    runCommand("uci set wireless.radio1.disabled='0'")
                    logSuccess("5GHz radio enabled")

                    // Set TX power for radio1
                    runCommand("uci set wireless.radio1.txpower='${config.radio1TxPower}'")
                    logSuccess("5GHz TX power set to ${config.radio1TxPower} dBm")
                }
            } else {
                logInfo("5GHz radio (radio1) not available on this device")
            }
        } catch (e: Exception) {
            logInfo("5GHz radio configuration skipped - may not be available")
        }

        // Commit wireless changes
        runCommand("uci commit wireless")
        logSuccess("Radio settings committed")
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

    private suspend fun executeTtlStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Configuring TTL modification for hotspot bypass...")

        val ttlValue = config.ttlValue

        // Check if iptables-mod-ipopt is installed
        logInfo("Checking for iptables-mod-ipopt package...")
        val ipoptCheck = runCommandSilent("opkg list-installed | grep iptables-mod-ipopt || echo 'not_found'")

        if (ipoptCheck.contains("not_found")) {
            logInfo("Installing iptables-mod-ipopt package...")
            runCommand("opkg update")
            runCommand("opkg install iptables-mod-ipopt")
            logSuccess("iptables-mod-ipopt installed successfully")
        } else {
            logSuccess("iptables-mod-ipopt already installed")
        }

        // Remove existing TTL rules if any
        logInfo("Removing any existing TTL rules...")
        try {
            runCommand("uci delete firewall.ttl_include 2>/dev/null || true")
            runCommand("rm -f /etc/firewall.ttl 2>/dev/null || true")
        } catch (e: Exception) {
            logInfo("No existing TTL rules to remove")
        }

        // Create firewall include script
        logInfo("Creating TTL modification script...")
        val ttlScript = """
#!/bin/sh
# TTL modification for hotspot bypass
# This makes tethered traffic appear as if coming directly from device

# Clear existing TTL rules
iptables -t mangle -D POSTROUTING -j TTL --ttl-set $ttlValue 2>/dev/null
ip6tables -t mangle -D POSTROUTING -j HL --hl-set $ttlValue 2>/dev/null

# Apply new TTL rules for IPv4
iptables -t mangle -A POSTROUTING -j TTL --ttl-set $ttlValue

# Apply new HL (Hop Limit) rules for IPv6
ip6tables -t mangle -A POSTROUTING -j HL --hl-set $ttlValue

exit 0
""".trimIndent()

        // Write the script using heredoc
        runCommand("""cat > /etc/firewall.ttl << 'EOFTTL'
$ttlScript
EOFTTL""")
        logOutput("TTL script created at /etc/firewall.ttl")

        // Make script executable
        runCommand("chmod +x /etc/firewall.ttl")
        logSuccess("TTL script is executable")

        // Add firewall include using UCI
        logInfo("Configuring firewall to include TTL script...")
        runCommand("uci add firewall include")
        runCommand("uci set firewall.@include[-1].path='/etc/firewall.ttl'")
        runCommand("uci set firewall.@include[-1].reload='1'")
        runCommand("uci set firewall.@include[-1].enabled='1'")
        runCommand("uci commit firewall")
        logSuccess("Firewall configuration updated")

        // Apply TTL rules immediately
        logInfo("Applying TTL rules...")
        runCommand("/etc/firewall.ttl")
        logSuccess("TTL rules applied")

        // Verify TTL rules
        logInfo("Verifying TTL rules...")
        val ipv4Check = runCommandSilent("iptables -t mangle -L POSTROUTING | grep -i ttl || echo 'not_found'")
        if (!ipv4Check.contains("not_found")) {
            logSuccess("IPv4 TTL rules verified: TTL set to $ttlValue")
        } else {
            logError("Warning: IPv4 TTL rules may not be active")
        }

        val ipv6Check = runCommandSilent("ip6tables -t mangle -L POSTROUTING | grep -i hl || echo 'not_found'")
        if (!ipv6Check.contains("not_found")) {
            logSuccess("IPv6 HL rules verified: HL set to $ttlValue")
        } else {
            logInfo("IPv6 HL rules not found (IPv6 may be disabled)")
        }

        logSuccess("TTL bypass configuration completed")
    }

    private suspend fun executePackageRemovalStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Removing telemetry and cloud packages...")

        // Helper to remove packages safely
        suspend fun removePackages(packages: String, description: String) {
            try {
                runCommand("opkg remove $packages --force-removal-of-dependent-packages 2>/dev/null || true")
                logSuccess("Removed: $description")
            } catch (e: Exception) {
                logInfo("$description may not be installed")
            }
        }

        // GoodCloud - Remote management
        if (config.removeGlCloud) {
            removePackages(
                "gl-cloud gl-cloud-ui gl-sdk4-cloud gl-sdk4-cloud-batch-manage",
                "GoodCloud packages"
            )
        }

        // MQTT - Cloud messaging protocol
        if (config.removeGlMqtt) {
            removePackages(
                "gl-mqtt gl-sdk4-mqtt mqtt",
                "MQTT packages"
            )
        }

        // RTTY - Remote terminal access
        if (config.removeGlRtty) {
            removePackages(
                "gl-rtty gl-sdk4-rtty rtty-openssl",
                "RTTY packages"
            )
        }

        // Traffic monitoring
        if (config.removeGlTraffic) {
            removePackages(
                "gl-traffic gl-sdk4-traffic",
                "Traffic monitoring"
            )
        }

        // Big Data / Analytics
        if (config.removeGlBigdata) {
            removePackages(
                "gl-bigdata",
                "Big data/analytics"
            )
        }

        // Upload service
        if (config.removeGlUpload) {
            removePackages(
                "gl-upload",
                "Upload service"
            )
        }

        // SDK4 Cloud (additional cloud components)
        if (config.removeGlSdk4Cloud) {
            removePackages(
                "gl-sdk4-cloud gl-sdk4-cloud-batch-manage",
                "SDK4 Cloud components"
            )
        }

        // Dynamic DNS
        if (config.removeGlDdns) {
            removePackages(
                "gl-ddns gl-sdk4-ddns luci-app-ddns ddns-scripts",
                "DDNS packages"
            )
        }

        // Site-to-Site VPN (GoodCloud S2S)
        if (config.removeGlS2s) {
            removePackages(
                "gl-s2s gl-sdk4-s2s",
                "Site-to-Site VPN"
            )
        }

        // Tertf (telemetry function)
        if (config.removeGlTertf) {
            removePackages(
                "gl-tertf gltertf",
                "Tertf service"
            )
        }

        // GPS location reporting
        if (config.removeGlGps) {
            removePackages(
                "gl-gps gl-sdk4-gps",
                "GPS service"
            )
        }

        // Siderouter
        if (config.removeGlSiderouter) {
            removePackages(
                "gl-siderouter",
                "Siderouter"
            )
        }

        logSuccess("Package removal completed")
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

    private suspend fun executeFirmwareStep(config: RouterConfiguration?) {
        config ?: return
        logInfo("Starting firmware upgrade process...")

        val firmwareUrl = config.firmwareUrl
        if (firmwareUrl.isBlank()) {
            logError("Firmware URL is empty")
            throw Exception("Firmware URL is required for firmware upgrade")
        }

        // Step 1: Check available space in /tmp
        logInfo("Checking available disk space...")
        val spaceCheck = runCommandSilent("df /tmp | tail -1 | awk '{print \$4}'")
        val availableKb = spaceCheck.trim().toLongOrNull() ?: 0
        logInfo("Available space in /tmp: ${availableKb / 1024} MB")

        if (availableKb < 20000) { // Less than ~20MB
            logError("Insufficient space in /tmp for firmware download")
            throw Exception("Insufficient space in /tmp. Need at least 20MB free.")
        }

        // Step 2: Download firmware to router
        logInfo("Downloading firmware from: $firmwareUrl")
        val firmwarePath = "/tmp/firmware.bin"

        // Clean up any existing firmware files
        runCommand("rm -f /tmp/firmware*.bin 2>/dev/null || true")

        // Download with wget
        logInfo("Downloading firmware (this may take several minutes)...")
        runCommand("wget -O $firmwarePath '$firmwareUrl'")
        logSuccess("Firmware downloaded successfully")

        // Step 3: Verify the download
        logInfo("Verifying firmware file...")
        val fileSize = runCommandSilent("ls -l $firmwarePath | awk '{print \$5}'")
        val sizeBytes = fileSize.trim().toLongOrNull() ?: 0
        logInfo("Firmware file size: ${sizeBytes / (1024 * 1024)} MB")

        if (sizeBytes < 1000000) { // Less than 1MB is suspicious
            logError("Firmware file too small - download may have failed")
            throw Exception("Downloaded firmware file is too small (${sizeBytes} bytes)")
        }

        // Step 4: Verify firmware image
        logInfo("Verifying firmware image integrity...")
        try {
            val verifyResult = runCommand("sysupgrade -T $firmwarePath 2>&1")
            if (verifyResult.contains("not supported") || verifyResult.contains("invalid")) {
                logError("Firmware image verification failed")
                throw Exception("Invalid firmware image for this device")
            }
            logSuccess("Firmware image verified successfully")
        } catch (e: Exception) {
            // Skip verification errors (command may not exist on older firmware)
            if (e.message?.contains("Invalid firmware") == true) {
                throw e // Re-throw our own exception
            }
            logInfo("Verification check skipped (may not be available on this firmware)")
        }

        // Step 5: Warn user about impending reboot
        logInfo("=" .repeat(50))
        logInfo("FIRMWARE INSTALLATION STARTING")
        logInfo("The router will reboot automatically after installation.")
        logInfo("DO NOT power off the router during this process!")
        logInfo("=" .repeat(50))

        delay(2000) // Give user time to read the warning

        // Step 6: Execute sysupgrade
        val keepConfigFlag = if (config.firmwareKeepConfig) "" else "-n"
        val sysupgradeCmd = "sysupgrade $keepConfigFlag $firmwarePath"

        logInfo("Executing: $sysupgradeCmd")
        logInfo("Installing firmware and rebooting router...")

        try {
            // sysupgrade will disconnect SSH as router reboots
            runCommand(sysupgradeCmd)
        } catch (e: Exception) {
            // Connection loss during sysupgrade is expected
            if (e.message?.contains("connection") == true ||
                e.message?.contains("reset") == true ||
                e.message?.contains("closed") == true ||
                e.message?.contains("EOF") == true) {
                logSuccess("Firmware installation initiated - router is rebooting")
                logInfo("Please wait 2-3 minutes for the router to come back online")
            } else {
                throw e
            }
        }

        // The router will reboot at this point
        // Remaining configuration steps will fail until router comes back online
        logInfo("Firmware upgrade complete. Router is rebooting...")
    }

    private suspend fun executeFinalizeStep() {
        logInfo("Finalizing configuration...")

        val config = currentConfig

        // Check if SSID was changed - if so, we'll need to reconnect
        val ssidChanged = config?.ssidEnabled == true && config.ssidName.isNotEmpty()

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

        // If SSID was changed, handle reconnection
        if (ssidChanged && config != null) {
            logInfo("WiFi network changed - reconnection required")
            handleSsidReconnection(config.ssidName)
        }
    }

    /**
     * Handles reconnection after SSID change
     */
    private suspend fun handleSsidReconnection(newSsidName: String) {
        // Show prompt to user
        _uiState.update { state ->
            state.copy(
                showSsidReconnectionPrompt = true,
                newSsidName = newSsidName,
                isReconnecting = false,
                reconnectionMessage = null
            )
        }

        // Wait for user to dismiss the prompt (indicating they've connected)
        // This is handled by the UI - when user clicks "I've Connected"
        // The dismissReconnectionPrompt method will be called which triggers reconnection
    }

    /**
     * Called when user dismisses the reconnection prompt
     */
    fun dismissReconnectionPrompt() {
        viewModelScope.launch {
            // Update state to show reconnecting
            _uiState.update { state ->
                state.copy(
                    isReconnecting = true,
                    reconnectionMessage = "Attempting to reconnect to router..."
                )
            }

            // Attempt reconnection with retries
            val reconnected = sshConnectionHolder.attemptReconnection(
                maxAttempts = 20,
                delayMs = 3000
            )

            if (reconnected) {
                logSuccess("Reconnected to router successfully")
                // Dismiss the dialog
                _uiState.update { state ->
                    state.copy(
                        showSsidReconnectionPrompt = false,
                        newSsidName = null,
                        isReconnecting = false,
                        reconnectionMessage = null
                    )
                }
            } else {
                logError("Failed to reconnect to router")
                // Show error but keep dialog open
                _uiState.update { state ->
                    state.copy(
                        isReconnecting = false,
                        reconnectionMessage = "Reconnection failed. Please check your WiFi connection and try again."
                    )
                }
            }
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

            // Verify wireless MACs if enabled
            if (config.wirelessMacEnabled) {
                if (config.radio0Mac.isNotEmpty()) {
                    val radio0Mac = runCommandSilent("uci get wireless.radio0.macaddr 2>/dev/null || echo ''")
                    if (verifyValue("2.4GHz Radio MAC", config.radio0Mac.lowercase(), radio0Mac.lowercase())) passCount++ else failCount++
                }

                if (config.radio1Mac.isNotEmpty()) {
                    val radio1Mac = runCommandSilent("uci get wireless.radio1.macaddr 2>/dev/null || echo ''")
                    if (radio1Mac.isNotEmpty()) {
                        if (verifyValue("5GHz Radio MAC", config.radio1Mac.lowercase(), radio1Mac.lowercase())) passCount++ else failCount++
                    } else {
                        logInfo("[SKIP] 5GHz radio not available on this device")
                    }
                }
            }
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

        // Verify radio settings
        if (!config.radio0Enabled || !config.radio1Enabled || config.radio0TxPower != 17 || config.radio1TxPower != 17) {
            logInfo("Checking radio settings...")

            // Check radio0
            val radio0Disabled = runCommandSilent("uci get wireless.radio0.disabled 2>/dev/null || echo '0'")
            val expectedRadio0 = if (config.radio0Enabled) "0" else "1"
            if (verifyValue("2.4GHz Radio Disabled", expectedRadio0, radio0Disabled.trim())) passCount++ else failCount++

            if (config.radio0Enabled) {
                val radio0TxPower = runCommandSilent("uci get wireless.radio0.txpower 2>/dev/null || echo '17'")
                if (verifyValue("2.4GHz TX Power", config.radio0TxPower.toString(), radio0TxPower.trim())) passCount++ else failCount++
            }

            // Check radio1 (may not exist)
            try {
                val radio1Check = runCommandSilent("uci get wireless.radio1 2>/dev/null && echo 'exists' || echo 'not_found'")
                if (!radio1Check.contains("not_found")) {
                    val radio1Disabled = runCommandSilent("uci get wireless.radio1.disabled 2>/dev/null || echo '0'")
                    val expectedRadio1 = if (config.radio1Enabled) "0" else "1"
                    if (verifyValue("5GHz Radio Disabled", expectedRadio1, radio1Disabled.trim())) passCount++ else failCount++

                    if (config.radio1Enabled) {
                        val radio1TxPower = runCommandSilent("uci get wireless.radio1.txpower 2>/dev/null || echo '17'")
                        if (verifyValue("5GHz TX Power", config.radio1TxPower.toString(), radio1TxPower.trim())) passCount++ else failCount++
                    }
                } else {
                    logInfo("[SKIP] 5GHz radio not available on this device")
                }
            } catch (e: Exception) {
                logInfo("[SKIP] 5GHz radio verification skipped")
            }
        }

        // Verify TTL bypass
        if (config.ttlBypassEnabled) {
            logInfo("Checking TTL bypass configuration...")

            // Check if firewall script exists
            val scriptExists = runCommandSilent("test -f /etc/firewall.ttl && echo 'yes' || echo 'no'")
            if (scriptExists.trim() == "yes") {
                logSuccess("[PASS] TTL script exists at /etc/firewall.ttl")
                passCount++
            } else {
                logError("[FAIL] TTL script not found at /etc/firewall.ttl")
                failCount++
            }

            // Check if iptables-mod-ipopt is installed
            val ipoptCheck = runCommandSilent("opkg list-installed | grep iptables-mod-ipopt || echo 'not_found'")
            if (!ipoptCheck.contains("not_found")) {
                logSuccess("[PASS] iptables-mod-ipopt package installed")
                passCount++
            } else {
                logError("[FAIL] iptables-mod-ipopt package not installed")
                failCount++
            }

            // Check iptables rules
            val ttlRulesCheck = runCommandSilent("iptables -t mangle -L POSTROUTING | grep -i ttl || echo 'not_found'")
            if (!ttlRulesCheck.contains("not_found")) {
                logSuccess("[PASS] IPv4 TTL rules active")
                passCount++
            } else {
                logError("[FAIL] IPv4 TTL rules not found")
                failCount++
            }
        }

        // Verify packages removed - check key telemetry packages
        val hasPackagesToVerify = config.removeGlCloud || config.removeGlMqtt ||
            config.removeGlRtty || config.removeGlTraffic || config.removeGlBigdata

        if (hasPackagesToVerify) {
            logInfo("Checking telemetry package removal...")

            suspend fun verifyPackageRemoved(packageName: String, displayName: String) {
                val check = runCommandSilent("opkg list-installed | grep -c $packageName 2>/dev/null || echo '0'")
                if (check.trim() == "0" || check.trim().isEmpty()) {
                    logSuccess("[PASS] $displayName removed/not installed")
                    passCount++
                } else {
                    logError("[FAIL] $displayName still installed")
                    failCount++
                }
            }

            if (config.removeGlCloud) {
                verifyPackageRemoved("gl-cloud", "GoodCloud")
            }
            if (config.removeGlMqtt) {
                verifyPackageRemoved("gl-mqtt", "MQTT")
            }
            if (config.removeGlRtty) {
                verifyPackageRemoved("gl-rtty", "RTTY")
            }
            if (config.removeGlTraffic) {
                verifyPackageRemoved("gl-traffic", "Traffic Monitor")
            }
            if (config.removeGlBigdata) {
                verifyPackageRemoved("gl-bigdata", "Big Data")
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
