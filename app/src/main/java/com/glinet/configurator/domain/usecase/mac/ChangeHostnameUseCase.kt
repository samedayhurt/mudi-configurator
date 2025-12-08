package com.glinet.configurator.domain.usecase.mac

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.MacRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for changing the router's hostname.
 *
 * This use case modifies the hostname of the router which appears in network
 * discovery and system identification.
 *
 * @param macRepository The repository for MAC address and system operations
 */
class ChangeHostnameUseCase(
    private val macRepository: MacRepository
) {
    /**
     * Executes the hostname change.
     *
     * Command: uci set system.@system[0].hostname=newname && uci commit
     *
     * @param newHostname The new hostname for the router
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(newHostname: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (newHostname.isBlank()) {
                return@withContext Result.Error(
                    ConfigurationException("Hostname cannot be empty")
                )
            }

            if (!isValidHostname(newHostname)) {
                return@withContext Result.Error(
                    ConfigurationException("Invalid hostname format: $newHostname")
                )
            }

            // Simulate hostname change
            // In a real implementation, this would execute UCI commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to change hostname: ${e.message}", e)
            )
        }
    }

    private fun isValidHostname(hostname: String): Boolean {
        // Hostname should contain only alphanumeric characters, hyphens, and underscores
        // Should not start or end with hyphen, and should be 1-63 characters
        return hostname.matches(Regex("^[a-zA-Z0-9]([a-zA-Z0-9_-]{0,61}[a-zA-Z0-9])?$"))
    }
}
