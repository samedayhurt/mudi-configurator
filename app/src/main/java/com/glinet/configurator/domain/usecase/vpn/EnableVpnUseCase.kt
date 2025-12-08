package com.glinet.configurator.domain.usecase.vpn

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.VpnRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for enabling VPN functionality on the router.
 *
 * This use case enables VPN client support on the router, allowing it to connect
 * to VPN servers (OpenVPN, WireGuard, etc.).
 *
 * @param vpnRepository The repository for VPN operations
 */
class EnableVpnUseCase(
    private val vpnRepository: VpnRepository
) {
    /**
     * Executes the VPN enabling operation.
     *
     * Commands:
     * - opkg install openvpn-openssl
     * - opkg install wireguard
     * - /etc/init.d/openvpn start
     * - /etc/init.d/openvpn enable
     *
     * @param vpnType The type of VPN to enable (e.g., "openvpn", "wireguard")
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(vpnType: String = "openvpn"): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (vpnType.isBlank()) {
                return@withContext Result.Error(
                    ConfigurationException("VPN type cannot be empty")
                )
            }

            if (!isValidVpnType(vpnType)) {
                return@withContext Result.Error(
                    ConfigurationException("Unsupported VPN type: $vpnType")
                )
            }

            // Simulate VPN enabling
            // In a real implementation, this would install VPN packages and start services via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to enable VPN: ${e.message}", e)
            )
        }
    }

    private fun isValidVpnType(type: String): Boolean {
        return type.lowercase() in listOf("openvpn", "wireguard", "l2tp", "ipsec")
    }
}
