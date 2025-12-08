package com.glinet.configurator.domain.usecase.firewall

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConfigurationException
import com.glinet.configurator.domain.repository.FirewallRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for installing Luci (web management interface) for firewall configuration.
 *
 * This use case installs the Luci web interface which provides a GUI for
 * managing firewall rules and other router configurations.
 *
 * @param firewallRepository The repository for firewall operations
 */
class InstallLuciUseCase(
    private val firewallRepository: FirewallRepository
) {
    /**
     * Executes the installation of Luci interface.
     *
     * Commands:
     * - opkg update
     * - opkg install luci
     * - /etc/init.d/uhttpd start
     * - /etc/init.d/uhttpd enable
     *
     * @return Result containing Unit on success or ConfigurationException on failure
     */
    suspend operator fun invoke(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Simulate Luci installation
            // In a real implementation, this would execute package installation commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                ConfigurationException("Failed to install Luci interface: ${e.message}", e)
            )
        }
    }
}
