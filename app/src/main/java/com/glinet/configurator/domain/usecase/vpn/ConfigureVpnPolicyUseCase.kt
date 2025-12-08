package com.glinet.configurator.domain.usecase.vpn

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.VpnRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for configuring VPN routing policies.
 *
 * This use case sets up routing policies to determine which traffic goes through
 * the VPN tunnel (split tunneling) and which traffic uses the normal connection.
 *
 * @param vpnRepository The repository for VPN operations
 */
class ConfigureVpnPolicyUseCase(
    private val vpnRepository: VpnRepository
) {
    /**
     * Executes the VPN policy configuration.
     *
     * Policies can be configured for:
     * - All traffic through VPN (Full tunnel)
     * - Specific IPs/subnets through VPN
     * - Specific ports through VPN
     * - Specific devices through VPN
     *
     * Commands:
     * - uci set vpn.policy.enabled=1
     * - uci set vpn.policy.mode=all (or custom)
     * - uci add_list vpn.policy.whitelist=...
     * - uci commit vpn
     *
     * @param policyMode The routing policy mode (all, custom, none)
     * @param allowedIps List of IP addresses or subnets to route through VPN (for custom mode)
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(
        policyMode: String = "all",
        allowedIps: List<String> = emptyList()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (policyMode.isBlank()) {
                return@withContext Result.Error(
                    ConfigurationException("Policy mode cannot be empty")
                )
            }

            if (!isValidPolicyMode(policyMode)) {
                return@withContext Result.Error(
                    ConfigurationException("Invalid policy mode: $policyMode")
                )
            }

            if (policyMode == "custom" && allowedIps.isEmpty()) {
                return@withContext Result.Error(
                    ConfigurationException("Allowed IPs required for custom policy mode")
                )
            }

            // Simulate VPN policy configuration
            // In a real implementation, this would execute UCI commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to configure VPN policy: ${e.message}", e)
            )
        }
    }

    private fun isValidPolicyMode(mode: String): Boolean {
        return mode.lowercase() in listOf("all", "custom", "none")
    }
}
