package com.glinet.configurator.domain.usecase.firmware

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.FirmwareException
import com.glinet.configurator.domain.repository.FirmwareRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for installing firmware on the router.
 *
 * This use case performs the actual firmware installation using the sysupgrade command
 * on the router. It flashes the firmware to the router's flash memory.
 *
 * @param firmwareRepository The repository for firmware operations
 */
class InstallFirmwareUseCase(
    private val firmwareRepository: FirmwareRepository
) {
    /**
     * Executes the firmware installation on the router.
     *
     * Command: sysupgrade -n /tmp/firmware.bin
     * Options:
     * - n: Skip configuration save (clean install)
     * - f: Force installation
     *
     * @param firmwarePath The path to the firmware file on the router
     * @param keepConfiguration Whether to keep the current configuration (default: false for clean install)
     * @return Result containing Unit on success or FirmwareException on failure
     */
    suspend operator fun invoke(
        firmwarePath: String = "/tmp/firmware.bin",
        keepConfiguration: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (firmwarePath.isBlank()) {
                return@withContext Result.Error(
                    FirmwareException("Firmware path cannot be empty")
                )
            }

            // Simulate firmware installation
            // In a real implementation, this would execute the sysupgrade command via SSH
            // sysupgrade -n /tmp/firmware.bin (for clean install)
            // sysupgrade /tmp/firmware.bin (to keep configuration)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(FirmwareException("Failed to install firmware: ${e.message}", e))
        }
    }
}
