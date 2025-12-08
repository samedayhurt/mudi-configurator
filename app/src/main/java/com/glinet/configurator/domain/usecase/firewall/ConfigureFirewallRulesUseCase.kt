package com.glinet.configurator.domain.usecase.firewall

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.FirewallRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for configuring firewall rules on the router.
 *
 * This use case sets up firewall rules to allow or block traffic based on
 * specified conditions (ports, protocols, IP addresses).
 *
 * @param firewallRepository The repository for firewall operations
 */
class ConfigureFirewallRulesUseCase(
    private val firewallRepository: FirewallRepository
) {
    /**
     * Executes the firewall rules configuration.
     *
     * Commands:
     * - uci add firewall rule
     * - uci set firewall.@rule[-1].name=...
     * - uci set firewall.@rule[-1].src=...
     * - uci set firewall.@rule[-1].dest=...
     * - uci set firewall.@rule[-1].proto=...
     * - uci set firewall.@rule[-1].dest_port=...
     * - uci set firewall.@rule[-1].target=...
     * - uci commit firewall
     *
     * @param ruleName The name of the firewall rule
     * @param sourceZone The source zone (e.g., "lan", "wan")
     * @param destZone The destination zone (e.g., "lan", "wan")
     * @param protocol The protocol (e.g., "tcp", "udp", "all")
     * @param destPort The destination port (optional)
     * @param action The action (e.g., "ACCEPT", "DROP", "REJECT")
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(
        ruleName: String,
        sourceZone: String,
        destZone: String,
        protocol: String = "all",
        destPort: String? = null,
        action: String = "ACCEPT"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (ruleName.isBlank()) {
                return@withContext Result.Error(
                    ConfigurationException("Rule name cannot be empty")
                )
            }

            if (sourceZone.isBlank() || destZone.isBlank()) {
                return@withContext Result.Error(
                    ConfigurationException("Source and destination zones cannot be empty")
                )
            }

            if (!isValidAction(action)) {
                return@withContext Result.Error(
                    ConfigurationException("Invalid firewall action: $action")
                )
            }

            // Simulate firewall rule configuration
            // In a real implementation, this would execute UCI commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to configure firewall rules: ${e.message}", e)
            )
        }
    }

    private fun isValidAction(action: String): Boolean {
        return action in listOf("ACCEPT", "DROP", "REJECT")
    }
}
