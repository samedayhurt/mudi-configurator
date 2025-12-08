package com.glinet.configurator.data.model

import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.presentation.ui.components.TerminalLine
import com.glinet.configurator.presentation.ui.orchestrator.ConfigurationStep

/**
 * Represents the saved progress of a configuration session.
 * This is persisted to DataStore so the user can resume if the app is backgrounded or killed.
 *
 * @param steps List of configuration steps with their current status
 * @param currentStepIndex The index of the current step being executed
 * @param completedStepIds Set of step IDs that have been completed
 * @param configuration The RouterConfiguration being applied
 * @param terminalLines Terminal output log up to this point
 * @param lastUpdateTimestamp Timestamp of the last progress save (for expiration check)
 * @param isInterrupted Whether the last step was interrupted (e.g., connection lost)
 * @param interruptedStepId The ID of the step that was interrupted, if any
 */
data class ConfigurationProgress(
    val steps: List<ConfigurationStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val completedStepIds: Set<String> = emptySet(),
    val configuration: RouterConfiguration? = null,
    val terminalLines: List<TerminalLine> = emptyList(),
    val lastUpdateTimestamp: Long = System.currentTimeMillis(),
    val isInterrupted: Boolean = false,
    val interruptedStepId: String? = null
) {
    /**
     * Checks if the saved progress is recent enough to resume (within 30 minutes)
     */
    fun isRecent(): Boolean {
        val thirtyMinutesInMillis = 30 * 60 * 1000L
        return (System.currentTimeMillis() - lastUpdateTimestamp) < thirtyMinutesInMillis
    }

    /**
     * Checks if there is meaningful progress to resume
     */
    fun hasProgress(): Boolean {
        return completedStepIds.isNotEmpty() || currentStepIndex > 0
    }

    /**
     * Gets the completion percentage
     */
    fun getProgressPercentage(): Int {
        return if (steps.isEmpty()) 0 else {
            (completedStepIds.size.toFloat() / steps.size * 100).toInt()
        }
    }
}
