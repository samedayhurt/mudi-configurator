package com.glinet.configurator.presentation.ui.orchestrator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
class ConfigurationOrchestratorViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigurationOrchestratorState())
    val uiState: StateFlow<ConfigurationOrchestratorState> = _uiState.asStateFlow()

    init {
        initializeSteps()
    }

    /**
     * Initializes the configuration steps
     */
    private fun initializeSteps() {
        val steps = listOf(
            ConfigurationStep(
                id = "connection",
                title = "Establish Connection",
                description = "Connecting to router..."
            ),
            ConfigurationStep(
                id = "firmware",
                title = "Check Firmware",
                description = "Verifying firmware version..."
            ),
            ConfigurationStep(
                id = "network",
                title = "Configure Network",
                description = "Setting up network configuration..."
            ),
            ConfigurationStep(
                id = "dns",
                title = "Configure DNS",
                description = "Setting up DNS servers..."
            ),
            ConfigurationStep(
                id = "firewall",
                title = "Configure Firewall",
                description = "Applying firewall rules..."
            ),
            ConfigurationStep(
                id = "finalize",
                title = "Finalize",
                description = "Saving configuration and rebooting..."
            )
        )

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
        logCommand("ssh root@192.168.8.1")
        logOutput("Connected to GL-MUDI (OpenWrt)")

        viewModelScope.launch {
            executeOrchestration()
        }
    }

    /**
     * Executes the orchestration process step by step
     */
    private suspend fun executeOrchestration() {
        val currentState = _uiState.value
        val steps = currentState.steps

        for ((index, step) in steps.withIndex()) {
            if (currentState.orchestrationResult?.isError() == true) {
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

            // Log step-specific commands
            logStepCommands(step)

            try {
                // Simulate step execution
                delay(2000)

                // Simulate occasional failure for demo purposes (10% chance of failure)
                if (index == 4 && Math.random() < 0.1) {
                    logError("Error: Failed to apply firewall rules")
                    throw Exception("Firewall configuration failed")
                }

                logSuccess("${step.title} completed successfully")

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
            logInfo("All configuration steps completed!")
            logCommand("reboot")
            logOutput("System is rebooting...")
            _uiState.update { state ->
                state.copy(
                    orchestrationResult = Result.Success(Unit)
                )
            }
        }
    }

    /**
     * Logs commands specific to each configuration step
     */
    private fun logStepCommands(step: ConfigurationStep) {
        when (step.id) {
            "connection" -> {
                logInfo("Establishing SSH connection...")
                logCommand("ping -c 1 192.168.8.1")
                logOutput("PING 192.168.8.1: 64 bytes from 192.168.8.1: icmp_seq=1 ttl=64 time=1.2ms")
            }
            "firmware" -> {
                logInfo("Checking firmware version...")
                logCommand("cat /etc/openwrt_release")
                logOutput("DISTRIB_ID='OpenWrt'")
                logOutput("DISTRIB_RELEASE='4.3.7'")
                logOutput("DISTRIB_REVISION='r16847'")
            }
            "network" -> {
                logInfo("Configuring network settings...")
                logCommand("uci set wireless.default_radio0.ssid='MUDI_Secure'")
                logOutput("OK")
                logCommand("uci set wireless.default_radio0.encryption='psk2'")
                logOutput("OK")
                logCommand("uci set network.lan.macaddr='AC:64:17:XX:XX:XX'")
                logOutput("OK")
                logCommand("uci commit wireless")
                logOutput("Configuration saved")
            }
            "dns" -> {
                logInfo("Configuring DNS servers...")
                logCommand("uci set network.wan.peerdns='0'")
                logOutput("OK")
                logCommand("uci set network.wan.dns='1.1.1.1 1.0.0.1'")
                logOutput("OK")
                logCommand("uci commit network")
                logOutput("DNS configuration applied")
            }
            "firewall" -> {
                logInfo("Applying firewall rules...")
                logCommand("uci set firewall.@defaults[0].input='DROP'")
                logOutput("OK")
                logCommand("uci set firewall.@defaults[0].forward='DROP'")
                logOutput("OK")
                logCommand("uci set firewall.@zone[1].input='DROP'")
                logOutput("OK")
                logCommand("uci commit firewall")
                logOutput("Firewall rules applied")
            }
            "finalize" -> {
                logInfo("Finalizing configuration...")
                logCommand("/etc/init.d/network restart")
                logOutput("Restarting network services...")
                logCommand("/etc/init.d/firewall restart")
                logOutput("Restarting firewall...")
                logCommand("uci changes")
                logOutput("No uncommitted changes")
            }
        }
    }

    /**
     * Retries the orchestration from the beginning
     */
    fun retryOrchestration() {
        startOrchestration()
    }

    /**
     * Retries a specific failed step
     */
    fun retryStep(stepId: String) {
        val currentState = _uiState.value
        val failedIndex = currentState.steps.indexOfFirst { it.id == stepId }

        if (failedIndex == -1) {
            return
        }

        _uiState.update { state ->
            state.copy(
                currentStepIndex = failedIndex,
                orchestrationResult = Result.Loading,
                errorMessage = null,
                steps = state.steps.mapIndexed { i, s ->
                    if (i == failedIndex) s.copy(status = StepStatus.PENDING) else s
                }
            )
        }

        viewModelScope.launch {
            executeStepFromIndex(failedIndex)
        }
    }

    /**
     * Executes steps starting from a specific index
     */
    private suspend fun executeStepFromIndex(startIndex: Int) {
        val steps = _uiState.value.steps

        for (index in startIndex until steps.size) {
            if (_uiState.value.orchestrationResult?.isError() == true) {
                break
            }

            val step = steps[index]

            _uiState.update { state ->
                state.copy(
                    currentStepIndex = index,
                    steps = state.steps.mapIndexed { i, s ->
                        if (i == index) s.copy(status = StepStatus.IN_PROGRESS) else s
                    }
                )
            }

            try {
                // Simulate step execution
                delay(2000)

                _uiState.update { state ->
                    state.copy(
                        steps = state.steps.mapIndexed { i, s ->
                            if (i == index) s.copy(status = StepStatus.COMPLETED) else s
                        },
                        completedStepsCount = state.completedStepsCount + 1
                    )
                }
            } catch (e: Exception) {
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
            _uiState.update { state ->
                state.copy(
                    orchestrationResult = Result.Success(Unit)
                )
            }
        }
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
