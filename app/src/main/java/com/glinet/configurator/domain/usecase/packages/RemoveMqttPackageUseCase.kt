package com.glinet.configurator.domain.usecase.packages

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.PackagesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for removing the MQTT package from the router.
 *
 * This use case uninstalls the MQTT package which handles MQTT broker/client functionality
 * for IoT device communication.
 *
 * @param packagesRepository The repository for package operations
 */
class RemoveMqttPackageUseCase(
    private val packagesRepository: PackagesRepository
) {
    /**
     * Executes the removal of the MQTT package.
     *
     * Command: opkg remove mosquitto
     *
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Simulate package removal
            // In a real implementation, this would execute: opkg remove mosquitto
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to remove MQTT package: ${e.message}", e)
            )
        }
    }
}
