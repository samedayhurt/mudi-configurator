package com.glinet.configurator.domain.usecase.firmware

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.FirmwareException
import com.glinet.configurator.domain.repository.FirmwareRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for downloading firmware from the official GL-iNet repository.
 *
 * This use case handles downloading the appropriate firmware file for the router model
 * from the GL-iNet GitHub repository or CDN.
 *
 * @param firmwareRepository The repository for firmware operations
 */
class DownloadFirmwareUseCase(
    private val firmwareRepository: FirmwareRepository
) {
    /**
     * Executes the firmware download.
     *
     * Command: wget -O /tmp/firmware.bin https://github.com/gl-inet/...
     *
     * @param firmwareUrl The URL to download the firmware from
     * @param destinationPath The local path to save the firmware (default: /tmp/firmware.bin)
     * @return Result containing the downloaded firmware path or FirmwareException on failure
     */
    suspend operator fun invoke(
        firmwareUrl: String,
        destinationPath: String = "/tmp/firmware.bin"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (firmwareUrl.isBlank()) {
                return@withContext Result.Error(
                    FirmwareException("Firmware URL cannot be empty")
                )
            }

            // Simulate firmware download
            // In a real implementation, this would download the file using wget or HTTP client
            Result.Success(destinationPath)
        } catch (e: Exception) {
            Result.Error(FirmwareException("Failed to download firmware: ${e.message}", e))
        }
    }
}
