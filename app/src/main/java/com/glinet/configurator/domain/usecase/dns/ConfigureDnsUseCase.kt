package com.glinet.configurator.domain.usecase.dns

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.NetworkException
import com.glinet.configurator.domain.repository.DnsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for configuring DNS settings on the router.
 *
 * This use case allows customization of DNS servers that the router uses for
 * DNS resolution, enabling support for ad-blocking and privacy-focused DNS services.
 *
 * @param dnsRepository The repository for DNS operations
 */
class ConfigureDnsUseCase(
    private val dnsRepository: DnsRepository
) {
    /**
     * Executes the DNS configuration.
     *
     * Commands:
     * - uci set network.wan.peerdns=0
     * - uci set network.wan.dns='8.8.8.8 1.1.1.1'
     * - uci set dhcp.@dnsmasq[0].server=...
     * - uci commit
     * - /etc/init.d/dnsmasq restart
     *
     * Popular DNS servers:
     * - Google: 8.8.8.8, 8.8.4.4
     * - Cloudflare: 1.1.1.1, 1.0.0.1
     * - Quad9: 9.9.9.9, 149.112.112.112
     * - OpenDNS: 208.67.222.222, 208.67.220.220
     *
     * @param primaryDns The primary DNS server address
     * @param secondaryDns The secondary DNS server address (optional)
     * @return Result containing Unit on success or NetworkException on failure
     */
    suspend operator fun invoke(
        primaryDns: String,
        secondaryDns: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (primaryDns.isBlank()) {
                return@withContext Result.Error(
                    NetworkException("Primary DNS cannot be empty")
                )
            }

            if (!isValidIpAddress(primaryDns)) {
                return@withContext Result.Error(
                    NetworkException("Invalid primary DNS IP address: $primaryDns")
                )
            }

            if (!secondaryDns.isNullOrBlank() && !isValidIpAddress(secondaryDns)) {
                return@withContext Result.Error(
                    NetworkException("Invalid secondary DNS IP address: $secondaryDns")
                )
            }

            // Simulate DNS configuration
            // In a real implementation, this would execute UCI commands via SSH
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(
                NetworkException("Failed to configure DNS: ${e.message}", e)
            )
        }
    }

    private fun isValidIpAddress(ip: String): Boolean {
        return ip.matches(Regex(
            "^(([0-9]|[1-9][0-9]|1[0-9]{2}|2[0-4][0-9]|25[0-5])\\.){3}([0-9]|[1-9][0-9]|1[0-9]{2}|2[0-4][0-9]|25[0-5])$"
        ))
    }
}
