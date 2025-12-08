package com.glinet.configurator.domain.usecase.packages

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.PackagesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for removing the DDNS (Dynamic DNS) package from the router.
 *
 * This use case uninstalls the DDNS package which handles dynamic DNS updates
 * for the router on dynamic IP networks.
 *
 * @param packagesRepository The repository for package operations
 */
class RemoveDdnsPackageUseCase(
    private val packagesRepository: PackagesRepository
) {
    /**
     * Executes the removal of the DDNS package.
     *
     * Command: opkg remove luci-app-ddns
     *
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Simulate package removal
            // In a real implementation, this would execute: opkg remove luci-app-ddns
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to remove DDNS package: ${e.message}", e)
            )
        }
    }
}
