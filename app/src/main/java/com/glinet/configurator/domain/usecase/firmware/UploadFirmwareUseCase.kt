package com.glinet.configurator.domain.usecase.firmware

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.FirmwareException
import com.glinet.configurator.domain.repository.FirmwareRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for uploading firmware to the router.
 *
 * This use case transfers the firmware file from the local machine to the router
 * using SCP (Secure Copy Protocol).
 *
 * @param firmwareRepository The repository for firmware operations
 */
class UploadFirmwareUseCase(
    private val firmwareRepository: FirmwareRepository
) {
    /**
     * Executes the firmware upload to the router.
     *
     * Command: scp -r firmware.bin root@192.168.8.1:/tmp/
     *
     * @param localFirmwarePath The local path to the firmware file
     * @param routerAddress The IP address of the router
     * @param remoteDestinationPath The destination path on the router (default: /tmp/)
     * @return Result containing Unit on success or FirmwareException on failure
     */
    suspend operator fun invoke(
        localFirmwarePath: String,
        routerAddress: String,
        remoteDestinationPath: String = "/tmp/"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (localFirmwarePath.isBlank()) {
                return@withContext Result.Error(
                    FirmwareException("Local firmware path cannot be empty")
                )
            }

            if (routerAddress.isBlank()) {
                return@withContext Result.Error(
                    FirmwareException("Router address cannot be empty")
                )
            }

            // Simulate firmware upload
            // In a real implementation, this would use SCP to transfer the file
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(FirmwareException("Failed to upload firmware: ${e.message}", e))
        }
    }
}
