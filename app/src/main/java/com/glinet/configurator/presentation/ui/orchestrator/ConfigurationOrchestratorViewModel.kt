package com.glinet.configurator.presentation.ui.orchestrator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.core.result.Result
import com.glinet.configurator.core.router.ConfigurationPlan
import com.glinet.configurator.core.router.RouterScript
import com.glinet.configurator.core.util.LocalFiles
import com.glinet.configurator.domain.exception.RouterException
import com.glinet.configurator.domain.exception.SshException
import com.glinet.configurator.presentation.ui.components.LineType
import com.glinet.configurator.presentation.ui.components.TerminalLine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

/**
 * Runs the configuration steps in order and reports on them.
 *
 * The router-side work is done by the bundled script, see [RouterScript]. Every
 * step can be repeated safely, so a retry simply runs them all again.
 */
@HiltViewModel
class ConfigurationOrchestratorViewModel @Inject constructor(
    private val configurationHolder: ConfigurationHolder,
    private val sshConnectionHolder: SshConnectionHolder,
    private val routerScript: RouterScript,
    private val localFiles: LocalFiles
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigurationOrchestratorState())
    val uiState: StateFlow<ConfigurationOrchestratorState> = _uiState.asStateFlow()

    private var job: Job? = null

    /** Set once the image is being written, so that a retry never flashes twice. */
    private var firmwareFlashed = false

    /** Completed by the user's answer to the "join the new WiFi" dialog. */
    private var wifiAnswer: CompletableDeferred<Boolean>? = null

    init {
        configurationHolder.getConfiguration()?.let { config ->
            _uiState.update { it.copy(steps = ConfigurationPlan.steps(config)) }
        }
    }

    fun startOrchestration() {
        if (job?.isActive == true) return
        val saved = configurationHolder.getConfiguration() ?: return
        val config = if (firmwareFlashed) saved.copy(upgradeFirmware = false) else saved

        _uiState.update {
            it.copy(
                steps = ConfigurationPlan.steps(config),
                currentStepIndex = 0,
                completedStepsCount = 0,
                orchestrationResult = Result.Loading,
                errorMessage = null,
                terminalLines = emptyList()
            )
        }
        job = viewModelScope.launch { runSteps(config) }
    }

    fun retryOrchestration() = startOrchestration()

    fun cancelOrchestration() {
        job?.cancel()
    }

    private suspend fun runSteps(config: RouterConfiguration) {
        try {
            _uiState.value.steps.forEachIndexed { index, step ->
                setStatus(index, StepStatus.IN_PROGRESS)
                log("${step.title}...", LineType.INFO)
                runStep(step.id, config)
                setStatus(index, StepStatus.COMPLETED)
            }
            log("All steps completed", LineType.SUCCESS)
            cleanUp(config)
            _uiState.update { it.copy(orchestrationResult = Result.Success(Unit)) }
        } catch (e: CancellationException) {
            log("Cancelled. Steps that had finished stay applied.", LineType.ERROR)
            _uiState.update { state ->
                state.copy(
                    steps = state.steps.map {
                        if (it.status == StepStatus.IN_PROGRESS) it.copy(status = StepStatus.PENDING) else it
                    },
                    orchestrationResult = null,
                    isAutoStartEnabled = false,
                    showSsidReconnectionPrompt = false,
                    isReconnecting = false
                )
            }
            cleanUp(config)
            throw e
        } catch (e: Exception) {
            val message = e.message ?: "Something went wrong"
            log(message, LineType.ERROR)
            _uiState.update { state ->
                state.copy(
                    steps = state.steps.map {
                        if (it.status == StepStatus.IN_PROGRESS) it.copy(status = StepStatus.FAILED) else it
                    },
                    orchestrationResult = Result.Error(e),
                    errorMessage = message,
                    showSsidReconnectionPrompt = false,
                    isReconnecting = false
                )
            }
            cleanUp(config)
        }
    }

    private suspend fun runStep(id: String, config: RouterConfiguration) {
        when (id) {
            ConfigurationPlan.CONNECTION -> {
                withContext(Dispatchers.IO) { sshConnectionHolder.ensureConnected() }
                blocking { routerScript.upload(config) }
                runScript("validate")
            }
            ConfigurationPlan.FIRMWARE -> flashFirmware(config)
            ConfigurationPlan.RESTART -> restartNetwork(config)
            ConfigurationPlan.VERIFY -> runScript("verify")
            else -> runScript("apply", id)
        }
    }

    private suspend fun flashFirmware(config: RouterConfiguration) {
        if (config.firmwareSource == "LOCAL_FILE") {
            log("Copying the firmware to the router", LineType.INFO)
            blocking { routerScript.uploadFirmware(localFiles.open(config.firmwareUrl)) }
        }
        runScript("firmware")
        firmwareFlashed = true
        disconnect()
        if (ConfigurationPlan.isFactoryReset(config)) return

        log("Waiting for the router to reboot. This takes a few minutes.", LineType.INFO)
        delay(FLASH_TIME_MS)
        if (!reconnect(REBOOT_ATTEMPTS)) {
            throw SshException("The router did not come back after the upgrade. Rejoin its WiFi, then tap Retry")
        }
        // The reboot emptied /tmp, where the script and settings were.
        blocking { routerScript.upload(config.copy(upgradeFirmware = false)) }
    }

    /** Restarts the router's network, which cuts this connection, and logs in again. */
    private suspend fun restartNetwork(config: RouterConfiguration) {
        runScript("restart")
        disconnect()
        delay(RESTART_TIME_MS)

        if (!config.ssidEnabled) {
            if (!reconnect(RESTART_ATTEMPTS)) {
                throw SshException("Cannot reach the router after the restart. Rejoin its WiFi, then tap Retry")
            }
            return
        }

        var problem: String? = null
        while (true) {
            val answer = CompletableDeferred<Boolean>()
            wifiAnswer = answer
            _uiState.update {
                it.copy(
                    showSsidReconnectionPrompt = true,
                    newSsidName = config.ssidName,
                    isReconnecting = false,
                    reconnectionMessage = problem
                )
            }
            if (!answer.await()) {
                throw SshException("The settings were applied but not checked. Join the new WiFi, then tap Retry")
            }
            _uiState.update { it.copy(isReconnecting = true, reconnectionMessage = null) }
            if (reconnect(JOIN_ATTEMPTS)) break
            problem = "Could not reach the router. Check that this phone is on the new network."
        }
        _uiState.update { it.copy(showSsidReconnectionPrompt = false, isReconnecting = false) }
        log("Reconnected", LineType.SUCCESS)
    }

    /** The user says the phone has joined the new WiFi network. */
    fun confirmWifiJoined() {
        wifiAnswer?.complete(true)
    }

    /** The user does not want to join the new network now. */
    fun skipWifiJoin() {
        wifiAnswer?.complete(false)
    }

    private suspend fun runScript(action: String, step: String = "") {
        blocking {
            routerScript.run(action, step) { line ->
                val (text, type) = RouterScript.classify(line)
                log(text, type)
            }
        }
    }

    private suspend fun reconnect(attempts: Int): Boolean = withContext(Dispatchers.IO) {
        sshConnectionHolder.attemptReconnection(maxAttempts = attempts, delayMs = RETRY_DELAY_MS)
    }

    private suspend fun disconnect() = withContext(Dispatchers.IO) { sshConnectionHolder.disconnect() }

    /** Runs blocking SSH work off the main thread; cancelling interrupts it. */
    private suspend fun <T> blocking(block: () -> T): T = runInterruptible(Dispatchers.IO, block)

    /** Removes the settings from the router's /tmp, as they include passwords. */
    private suspend fun cleanUp(config: RouterConfiguration) {
        // The flash is about to start and must not be stopped any more.
        if (firmwareFlashed && ConfigurationPlan.isFactoryReset(config)) return
        withContext(NonCancellable + Dispatchers.IO) {
            try {
                sshConnectionHolder.ensureConnected()
                routerScript.cleanUp()
            } catch (e: RouterException) {
                // After a restart the router removes them itself in the end.
                Timber.w(e, "Could not remove the temporary files from the router")
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun toggleAutoStart() {
        _uiState.update { it.copy(isAutoStartEnabled = !it.isAutoStartEnabled) }
    }

    fun clearTerminal() {
        _uiState.update { it.copy(terminalLines = emptyList()) }
    }

    private fun setStatus(index: Int, status: StepStatus) {
        _uiState.update { state ->
            val steps = state.steps.mapIndexed { i, step -> if (i == index) step.copy(status = status) else step }
            state.copy(
                steps = steps,
                currentStepIndex = index,
                completedStepsCount = steps.count { it.status == StepStatus.COMPLETED }
            )
        }
    }

    private fun log(text: String, type: LineType) {
        _uiState.update {
            it.copy(terminalLines = (it.terminalLines + TerminalLine(text, type)).takeLast(MAX_TERMINAL_LINES))
        }
    }

    private companion object {
        const val MAX_TERMINAL_LINES = 1000
        const val RETRY_DELAY_MS = 3_000L
        const val RESTART_TIME_MS = 8_000L
        const val FLASH_TIME_MS = 60_000L
        const val JOIN_ATTEMPTS = 20
        const val RESTART_ATTEMPTS = 40
        const val REBOOT_ATTEMPTS = 80
    }
}
