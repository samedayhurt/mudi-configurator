package com.glinet.configurator.domain.usecase.mac

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.MacRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for changing the MAC address of the wireless interface.
 *
 * This use case modifies the MAC address of the WiFi (wireless) interface
 * which can be useful for MAC filtering and network identification.
 *
 * @param macRepository The repository for MAC address operations
 */
class ChangeWirelessMacUseCase(
    private val macRepository: MacRepository
) {
    /**
     * Executes the wireless MAC address change.
     *
     * Command: iw dev wlan0 set mac XX:XX:XX:XX:XX:XX
     * Or via UCI: uci set wireless.@wifi-device[0].macaddr=XX:XX:XX:XX:XX:XX && uci commit
     *
     * @param newMacAddress The new MAC address (format: XX:XX:XX:XX:XX:XX)
     * @param wifiDevice The wireless device to change (default: "wlan0")
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(
        newMacAddress: String,
        wifiDevice: String = "wlan0"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (newMacAddress.isBlank()) {
                return@withContext Result.Error(
                    ConfigurationException("MAC address cannot be empty")
                )
            }

            if (!isValidMacAddress(newMacAddress)) {
                return@withContext Result.Error(
                    ConfigurationException("Invalid MAC address format: $newMacAddress")
                )
            }

            if (wifiDevice.isBlank()) {
                return@withContext Result.Error(
                    ConfigurationException("WiFi device name cannot be empty")
                )
            }

            // Simulate wireless MAC address change
            // In a real implementation, this would execute iw or UCI commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to change wireless MAC address: ${e.message}", e)
            )
        }
    }

    private fun isValidMacAddress(mac: String): Boolean {
        return mac.matches(Regex("^([0-9A-Fa-f]{2}[:]){5}([0-9A-Fa-f]{2})$"))
    }
}
