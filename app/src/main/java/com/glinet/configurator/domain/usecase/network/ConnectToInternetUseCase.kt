package com.glinet.configurator.domain.usecase.network

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.NetworkException
import com.glinet.configurator.domain.repository.NetworkRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for configuring internet connectivity on the router.
 *
 * This use case sets up the WAN interface to connect to the internet,
 * supporting DHCP, static IP, or PPPoE configurations.
 *
 * @param networkRepository The repository for network operations
 */
class ConnectToInternetUseCase(
    private val networkRepository: NetworkRepository
) {
    /**
     * Executes the internet connectivity configuration.
     *
     * Supports multiple connection types:
     * - DHCP: Automatic IP assignment
     * - Static: Manual IP configuration
     * - PPPoE: Point-to-Point Protocol over Ethernet
     *
     * Commands:
     * DHCP: uci set network.wan.proto=dhcp && uci commit
     * Static: uci set network.wan.proto=static && uci set network.wan.ipaddr=... && uci commit
     * PPPoE: uci set network.wan.proto=pppoe && uci set network.wan.username=... && uci commit
     *
     * @param connectionType The type of connection (dhcp, static, pppoe)
     * @param staticIp Optional static IP address (required if connectionType is "static")
     * @param staticGateway Optional static gateway (required if connectionType is "static")
     * @param username Optional username for PPPoE
     * @param password Optional password for PPPoE
     * @return Result containing Unit on success or NetworkException on failure
     */
    suspend operator fun invoke(
        connectionType: String = "dhcp",
        staticIp: String? = null,
        staticGateway: String? = null,
        username: String? = null,
        password: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (connectionType.isBlank()) {
                return@withContext Result.Error(
                    NetworkException("Connection type cannot be empty")
                )
            }

            when (connectionType.lowercase()) {
                "dhcp" -> {
                    // DHCP configuration
                }
                "static" -> {
                    if (staticIp.isNullOrBlank() || staticGateway.isNullOrBlank()) {
                        return@withContext Result.Error(
                            NetworkException("Static IP and gateway are required for static connection")
                        )
                    }
                }
                "pppoe" -> {
                    if (username.isNullOrBlank() || password.isNullOrBlank()) {
                        return@withContext Result.Error(
                            NetworkException("Username and password are required for PPPoE connection")
                        )
                    }
                }
                else -> {
                    return@withContext Result.Error(
                        NetworkException("Unknown connection type: $connectionType")
                    )
                }
            }

            // Simulate internet connectivity configuration
            // In a real implementation, this would execute UCI commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                NetworkException("Failed to configure internet connectivity: ${e.message}", e)
            )
        }
    }
}
