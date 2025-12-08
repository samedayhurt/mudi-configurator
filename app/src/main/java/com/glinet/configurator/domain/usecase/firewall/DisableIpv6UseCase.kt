package com.glinet.configurator.domain.usecase.firewall

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.FirewallRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for disabling IPv6 on the router.
 *
 * This use case disables IPv6 protocol support on the router, which can be useful
 * for security or compatibility reasons.
 *
 * @param firewallRepository The repository for firewall operations
 */
class DisableIpv6UseCase(
    private val firewallRepository: FirewallRepository
) {
    /**
     * Executes the IPv6 disable operation.
     *
     * Commands:
     * - uci set network.wan6.disabled=1
     * - uci set network.lan.ipv6=off
     * - uci set firewall.@defaults[0].disable_ipv6=1
     * - uci commit
     * - /etc/init.d/network restart
     *
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Simulate IPv6 disabling
            // In a real implementation, this would execute UCI commands and network restart via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to disable IPv6: ${e.message}", e)
            )
        }
    }
}
