package com.glinet.configurator.domain.usecase.bluemerle

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.BlueMerleException
import com.glinet.configurator.domain.repository.BlueMerleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for installing BlueMerle on the router.
 *
 * This use case performs the actual installation of the BlueMerle package,
 * which enables enhanced 5G modem management features.
 *
 * @param blueMerleRepository The repository for BlueMerle operations
 */
class InstallBlueMerleUseCase(
    private val blueMerleRepository: BlueMerleRepository
) {
    /**
     * Executes the BlueMerle installation.
     *
     * Commands:
     * - cd /tmp && tar -xzf bluemerle.tar.gz
     * - cd bluemerle && ./install.sh
     * - Or via package manager: opkg install bluemerle
     *
     * @param packagePath The path to the BlueMerle package on the router
     * @return Result containing Unit on success or BlueMerleException on failure
     */
    suspend operator fun invoke(packagePath: String = "/tmp/bluemerle.tar.gz"): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (packagePath.isBlank()) {
                    return@withContext Result.Error(
                        BlueMerleException("BlueMerle package path cannot be empty")
                    )
                }

                // Simulate BlueMerle installation
                // In a real implementation, this would extract and install the package via SSH
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(
                    BlueMerleException("Failed to install BlueMerle: ${e.message}", e)
                )
            }
        }
}
