package com.glinet.configurator.presentation.ui.orchestrator

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.presentation.ui.components.TerminalLine

/**
 * Represents a configuration step in the orchestration process.
 *
 * @param id Unique identifier for the step
 * @param title Display title of the step
 * @param description Description of what the step does
 * @param status Current status of the step
 */
data class ConfigurationStep(
    val id: String,
    val title: String,
    val description: String,
    val status: StepStatus = StepStatus.PENDING
)

/**
 * Possible statuses for a configuration step.
 */
enum class StepStatus {
    PENDING,    // Not yet started
    IN_PROGRESS, // Currently executing
    COMPLETED,  // Successfully completed
    FAILED      // Failed during execution
}

/**
 * UI State for Configuration Orchestrator screen.
 *
 * @param steps List of configuration steps to execute
 * @param currentStepIndex Index of the currently active step
 * @param overallProgress Overall progress percentage (0-100)
 * @param orchestrationResult Result of the entire orchestration
 * @param errorMessage Error message if any step fails
 * @param isAutoStartEnabled Whether orchestration should auto-start
 * @param completedStepsCount Number of completed steps
 * @param showResumeDialog Whether to show the resume configuration dialog
 * @param savedProgress Saved progress data if available for resume
 * @param showSsidReconnectionPrompt Whether to show the SSID reconnection dialog
 * @param newSsidName The new SSID name to prompt user to connect to
 * @param isReconnecting Whether SSH reconnection is in progress
 * @param reconnectionMessage Status message during reconnection
 */
data class ConfigurationOrchestratorState(
    val steps: List<ConfigurationStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val overallProgress: Int = 0,
    val orchestrationResult: Result<Unit>? = null,
    val errorMessage: String? = null,
    val isAutoStartEnabled: Boolean = false,
    val completedStepsCount: Int = 0,
    val terminalLines: List<TerminalLine> = emptyList(),
    val showResumeDialog: Boolean = false,
    val savedProgress: com.glinet.configurator.data.model.ConfigurationProgress? = null,
    val showSsidReconnectionPrompt: Boolean = false,
    val newSsidName: String? = null,
    val isReconnecting: Boolean = false,
    val reconnectionMessage: String? = null
) {
    /**
     * Gets the currently active step
     */
    val currentStep: ConfigurationStep?
        get() = if (currentStepIndex < steps.size) steps[currentStepIndex] else null

    /**
     * Indicates if orchestration is in progress
     */
    val isOrchestrating: Boolean
        get() = orchestrationResult?.isLoading() == true || steps.any { it.status == StepStatus.IN_PROGRESS }

    /**
     * Indicates if all steps have been completed
     */
    val isComplete: Boolean
        get() = completedStepsCount == steps.size && steps.isNotEmpty()

    /**
     * Indicates if there was an error
     */
    val hasError: Boolean
        get() = orchestrationResult?.isError() == true || steps.any { it.status == StepStatus.FAILED }

    /**
     * Gets the failed step if any
     */
    val failedStep: ConfigurationStep?
        get() = steps.find { it.status == StepStatus.FAILED }

    /**
     * Indicates if orchestration can be retried
     */
    val canRetry: Boolean
        get() = hasError && !isOrchestrating

    /**
     * Calculates the overall progress percentage
     */
    val progressPercentage: Int
        get() = if (steps.isEmpty()) 0 else {
            ((completedStepsCount + if (currentStep?.status == StepStatus.IN_PROGRESS) 0.5 else 0.0) / steps.size * 100).toInt()
        }
}
