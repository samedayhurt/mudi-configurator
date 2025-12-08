package com.glinet.configurator.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.data.model.ConfigurationProgress
import com.glinet.configurator.presentation.ui.components.LineType
import com.glinet.configurator.presentation.ui.components.TerminalLine
import com.glinet.configurator.presentation.ui.orchestrator.ConfigurationStep
import com.glinet.configurator.presentation.ui.orchestrator.StepStatus
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

private val Context.configProgressDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "configuration_progress"
)

/**
 * Repository for persisting and retrieving configuration progress.
 *
 * Uses DataStore Preferences to save:
 * - Current step index
 * - Completed step IDs
 * - Configuration being applied (serialized as JSON)
 * - Terminal output log (serialized as JSON)
 * - Timestamp of last activity
 * - Interruption status
 */
@Singleton
class ConfigurationProgressRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gson: Gson
) {
    private val dataStore = context.configProgressDataStore

    companion object {
        private val KEY_STEPS = stringPreferencesKey("steps")
        private val KEY_CURRENT_STEP_INDEX = intPreferencesKey("current_step_index")
        private val KEY_COMPLETED_STEP_IDS = stringSetPreferencesKey("completed_step_ids")
        private val KEY_CONFIGURATION = stringPreferencesKey("configuration")
        private val KEY_TERMINAL_LINES = stringPreferencesKey("terminal_lines")
        private val KEY_LAST_UPDATE_TIMESTAMP = longPreferencesKey("last_update_timestamp")
        private val KEY_IS_INTERRUPTED = booleanPreferencesKey("is_interrupted")
        private val KEY_INTERRUPTED_STEP_ID = stringPreferencesKey("interrupted_step_id")
    }

    /**
     * Saves the current configuration progress to DataStore.
     *
     * @param progress The progress to save
     */
    suspend fun saveProgress(progress: ConfigurationProgress) {
        try {
            Timber.d("Saving configuration progress: step ${progress.currentStepIndex}/${progress.steps.size}")

            dataStore.edit { preferences ->
                // Serialize steps
                val stepsJson = gson.toJson(progress.steps)
                preferences[KEY_STEPS] = stepsJson

                preferences[KEY_CURRENT_STEP_INDEX] = progress.currentStepIndex
                preferences[KEY_COMPLETED_STEP_IDS] = progress.completedStepIds

                // Serialize configuration
                progress.configuration?.let { config ->
                    val configJson = gson.toJson(config)
                    preferences[KEY_CONFIGURATION] = configJson
                }

                // Serialize terminal lines (limit to last 500 lines to avoid size issues)
                val limitedTerminalLines = progress.terminalLines.takeLast(500)
                val terminalJson = gson.toJson(limitedTerminalLines)
                preferences[KEY_TERMINAL_LINES] = terminalJson

                preferences[KEY_LAST_UPDATE_TIMESTAMP] = progress.lastUpdateTimestamp
                preferences[KEY_IS_INTERRUPTED] = progress.isInterrupted

                progress.interruptedStepId?.let { stepId ->
                    preferences[KEY_INTERRUPTED_STEP_ID] = stepId
                }
            }

            Timber.d("Configuration progress saved successfully")
        } catch (e: Exception) {
            Timber.e(e, "Failed to save configuration progress")
        }
    }

    /**
     * Retrieves the saved configuration progress from DataStore.
     *
     * @return Flow of ConfigurationProgress or null if no progress exists
     */
    fun getProgress(): Flow<ConfigurationProgress?> {
        return dataStore.data.map { preferences ->
            try {
                val stepsJson = preferences[KEY_STEPS]
                if (stepsJson.isNullOrEmpty()) {
                    Timber.d("No saved configuration progress found")
                    return@map null
                }

                // Deserialize steps
                val stepsType = object : TypeToken<List<ConfigurationStep>>() {}.type
                val steps: List<ConfigurationStep> = gson.fromJson(stepsJson, stepsType)

                val currentStepIndex = preferences[KEY_CURRENT_STEP_INDEX] ?: 0
                val completedStepIds = preferences[KEY_COMPLETED_STEP_IDS] ?: emptySet()

                // Deserialize configuration
                val configJson = preferences[KEY_CONFIGURATION]
                val configuration: RouterConfiguration? = if (!configJson.isNullOrEmpty()) {
                    gson.fromJson(configJson, RouterConfiguration::class.java)
                } else {
                    null
                }

                // Deserialize terminal lines
                val terminalJson = preferences[KEY_TERMINAL_LINES]
                val terminalLines: List<TerminalLine> = if (!terminalJson.isNullOrEmpty()) {
                    val terminalType = object : TypeToken<List<TerminalLine>>() {}.type
                    gson.fromJson(terminalJson, terminalType)
                } else {
                    emptyList()
                }

                val lastUpdateTimestamp = preferences[KEY_LAST_UPDATE_TIMESTAMP] ?: 0L
                val isInterrupted = preferences[KEY_IS_INTERRUPTED] ?: false
                val interruptedStepId = preferences[KEY_INTERRUPTED_STEP_ID]

                val progress = ConfigurationProgress(
                    steps = steps,
                    currentStepIndex = currentStepIndex,
                    completedStepIds = completedStepIds,
                    configuration = configuration,
                    terminalLines = terminalLines,
                    lastUpdateTimestamp = lastUpdateTimestamp,
                    isInterrupted = isInterrupted,
                    interruptedStepId = interruptedStepId
                )

                Timber.d("Loaded configuration progress: ${progress.completedStepIds.size}/${progress.steps.size} steps completed")
                progress
            } catch (e: Exception) {
                Timber.e(e, "Failed to load configuration progress")
                null
            }
        }
    }

    /**
     * Checks if there is saved progress that can be resumed.
     *
     * @return True if there is recent, non-empty progress to resume
     */
    suspend fun hasSavedProgress(): Boolean {
        return try {
            val progress = getProgress().first()
            progress != null && progress.isRecent() && progress.hasProgress()
        } catch (e: Exception) {
            Timber.e(e, "Failed to check for saved progress")
            false
        }
    }

    /**
     * Clears all saved configuration progress from DataStore.
     */
    suspend fun clearProgress() {
        try {
            Timber.d("Clearing saved configuration progress")
            dataStore.edit { preferences ->
                preferences.clear()
            }
            Timber.d("Configuration progress cleared successfully")
        } catch (e: Exception) {
            Timber.e(e, "Failed to clear configuration progress")
        }
    }

    /**
     * Marks the current session as interrupted.
     * This is useful when connection is lost or app is being killed.
     *
     * @param stepId The ID of the step that was interrupted
     */
    suspend fun markAsInterrupted(stepId: String) {
        try {
            Timber.d("Marking configuration as interrupted at step: $stepId")
            dataStore.edit { preferences ->
                preferences[KEY_IS_INTERRUPTED] = true
                preferences[KEY_INTERRUPTED_STEP_ID] = stepId
                preferences[KEY_LAST_UPDATE_TIMESTAMP] = System.currentTimeMillis()
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to mark configuration as interrupted")
        }
    }
}
