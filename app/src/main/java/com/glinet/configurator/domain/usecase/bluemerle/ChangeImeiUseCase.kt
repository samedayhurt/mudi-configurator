package com.glinet.configurator.domain.usecase.bluemerle

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.BlueMerleException
import com.glinet.configurator.domain.repository.BlueMerleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for changing the IMEI (International Mobile Equipment Identity) of the 5G modem.
 *
 * This use case modifies the IMEI number of the cellular modem, which is used for
 * cellular network identification. This feature is available through BlueMerle.
 *
 * @param blueMerleRepository The repository for BlueMerle operations
 */
class ChangeImeiUseCase(
    private val blueMerleRepository: BlueMerleRepository
) {
    /**
     * Executes the IMEI change operation.
     *
     * Commands:
     * - bluemerle --imei set <NEW_IMEI>
     * - Or direct modem commands via AT commands
     *
     * IMEI format: 15 digits
     *
     * @param newImei The new IMEI number (15 digits)
     * @param modemDevice The modem device path (optional, auto-detected if not provided)
     * @return Result containing Unit on success or BlueMerleException on failure
     */
    suspend operator fun invoke(
        newImei: String,
        modemDevice: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (newImei.isBlank()) {
                return@withContext Result.Error(
                    BlueMerleException("IMEI cannot be empty")
                )
            }

            if (!isValidImei(newImei)) {
                return@withContext Result.Error(
                    BlueMerleException("Invalid IMEI format: $newImei (must be 15 digits)")
                )
            }

            // Simulate IMEI change
            // In a real implementation, this would execute BlueMerle commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                BlueMerleException("Failed to change IMEI: ${e.message}", e)
            )
        }
    }

    private fun isValidImei(imei: String): Boolean {
        return imei.matches(Regex("^\\d{15}$"))
    }
}
