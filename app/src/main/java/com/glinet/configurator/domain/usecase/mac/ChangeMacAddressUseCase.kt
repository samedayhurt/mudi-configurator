package com.glinet.configurator.domain.usecase.mac

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.MacRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for changing the MAC address of the router's WAN interface.
 *
 * This use case modifies the MAC address of the ethernet interface used for
 * WAN (Wide Area Network) connectivity.
 *
 * @param macRepository The repository for MAC address operations
 */
class ChangeMacAddressUseCase(
    private val macRepository: MacRepository
) {
    /**
     * Executes the MAC address change for the WAN interface.
     *
     * Command: uci set network.wan.macaddr=XX:XX:XX:XX:XX:XX && uci commit
     * Restart interface: ifdown wan && ifup wan
     *
     * @param newMacAddress The new MAC address (format: XX:XX:XX:XX:XX:XX)
     * @param interface The network interface to change (default: "wan")
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(
        newMacAddress: String,
        networkInterface: String = "wan"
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

            // Simulate MAC address change
            // In a real implementation, this would execute UCI commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to change MAC address: ${e.message}", e)
            )
        }
    }

    private fun isValidMacAddress(mac: String): Boolean {
        return mac.matches(Regex("^([0-9A-Fa-f]{2}[:]){5}([0-9A-Fa-f]{2})$"))
    }
}
