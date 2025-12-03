package com.glinet.configurator.presentation.ui.orchestrator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.result.Result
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
                completedStepsCount = 0
            )
        }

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

            try {
                // Simulate step execution
                delay(2000)

                // Simulate occasional failure for demo purposes (10% chance of failure)
                if (index == 4 && Math.random() < 0.1) {
                    throw Exception("Firewall configuration failed")
                }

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
}
