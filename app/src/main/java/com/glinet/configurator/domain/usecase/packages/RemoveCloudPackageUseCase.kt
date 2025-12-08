package com.glinet.configurator.domain.usecase.packages

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.PackagesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for removing the cloud package from the router.
 *
 * This use case uninstalls the cloud communication package which may include
 * cloud monitoring or remote management capabilities.
 *
 * @param packagesRepository The repository for package operations
 */
class RemoveCloudPackageUseCase(
    private val packagesRepository: PackagesRepository
) {
    /**
     * Executes the removal of the cloud package.
     *
     * Command: opkg remove glinet-cloud
     *
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Simulate package removal
            // In a real implementation, this would execute: opkg remove glinet-cloud
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to remove cloud package: ${e.message}", e)
            )
        }
    }
}
