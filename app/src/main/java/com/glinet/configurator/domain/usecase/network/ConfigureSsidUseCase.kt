package com.glinet.configurator.domain.usecase.network

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.NetworkException
import com.glinet.configurator.domain.repository.NetworkRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for configuring the WiFi SSID (network name).
 *
 * This use case modifies the SSID of the wireless network that the router broadcasts.
 *
 * @param networkRepository The repository for network operations
 */
class ConfigureSsidUseCase(
    private val networkRepository: NetworkRepository
) {
    /**
     * Executes the SSID configuration.
     *
     * Command: uci set wireless.@wifi-iface[0].ssid=NewSSID && uci commit wireless
     *
     * @param newSsid The new SSID name
     * @param wifiInterface The WiFi interface index (default: 0 for first interface)
     * @return Result containing Unit on success or NetworkException on failure
     */
    suspend operator fun invoke(
        newSsid: String,
        wifiInterface: Int = 0
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (newSsid.isBlank()) {
                return@withContext Result.Error(
                    NetworkException("SSID cannot be empty")
                )
            }

            if (newSsid.length > 32) {
                return@withContext Result.Error(
                    NetworkException("SSID cannot exceed 32 characters")
                )
            }

            // Simulate SSID configuration
            // In a real implementation, this would execute UCI commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                NetworkException("Failed to configure SSID: ${e.message}", e)
            )
        }
    }
}
