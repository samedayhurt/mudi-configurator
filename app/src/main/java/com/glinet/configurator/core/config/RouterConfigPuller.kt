package com.glinet.configurator.core.config

import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.domain.exception.SshException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service for pulling current router configuration via SSH.
 * Queries the router for its current settings and returns them as a RouterConfiguration object.
 */
@Singleton
class RouterConfigPuller @Inject constructor(
    private val sshConnectionHolder: SshConnectionHolder
) {

    /**
     * Pulls the current configuration from the router.
     * Returns a RouterConfiguration object with the current settings.
     *
     * @throws SshException if not connected or command execution fails
     */
    suspend fun pullCurrentConfiguration(): RouterConfiguration {
        Timber.d("Pulling current router configuration...")

        return RouterConfiguration(
            // Network Settings - WiFi SSID and configuration
            ssidEnabled = true,
            ssidName = pullSsidName(),
            ssidPassword = "", // Can't retrieve password from router
            hideSSID = pullHiddenSsid(),

            // DNS Settings
            dnsEnabled = pullDnsEnabled(),
            primaryDns = pullPrimaryDns(),
            secondaryDns = pullSecondaryDns(),

            // MAC Settings
            macRandomizationEnabled = true,
            wanMac = pullWanMac(),
            radio0Mac = pullWirelessMac(),
            radio1Mac = pullWireless5GHzMac(),
            wirelessMacEnabled = true,

            // Hostname Settings
            hostnameEnabled = true,
            hostname = pullHostname(),

            // Firewall Settings
            disableIpv6 = pullIpv6Status(),
            installLuci = pullLuciInstalled(),
            blockInboundWan = pullInboundWanBlocked(),

            // Package Status - Telemetry & Cloud Services
            removeGlCloud = !pullPackageInstalled("gl-cloud"),
            removeGlMqtt = !pullPackageInstalled("gl-mqtt"),
            removeGlRtty = !pullPackageInstalled("gl-rtty"),
            removeGlTraffic = !pullPackageInstalled("gl-traffic"),
            removeGlBigdata = !pullPackageInstalled("gl-bigdata"),
            removeGlUpload = !pullPackageInstalled("gl-upload"),
            removeGlSdk4Cloud = !pullPackageInstalled("gl-sdk4-cloud"),

            // Package Status - Network Services
            removeGlDdns = !pullPackageInstalled("gl-ddns"),
            removeGlS2s = !pullPackageInstalled("gl-s2s"),
            removeGlTertf = !pullPackageInstalled("gl-tertf"),
            removeGlGps = !pullPackageInstalled("gl-gps"),
            removeGlSiderouter = !pullPackageInstalled("gl-siderouter"),

            // VPN Settings - can't reliably detect, leave as NONE
            vpnProtocol = "NONE",
            vpnConfigPath = "",
            vpnConfigContent = "",
            vpnKillSwitch = false,

            // BlueMerle Settings - can't reliably detect
            installBlueMerle = pullPackageInstalled("blue-merle"),
            blueMerleSource = "GITHUB_LATEST",
            blueMerleVersion = "latest",
            changeImei = false,
            newImei = "",

            // Firmware Settings - not applicable for current config
            upgradeFirmware = false,
            firmwareUrl = ""
        )
    }

    /**
     * Pull the 2.4GHz WiFi SSID name
     */
    private fun pullSsidName(): String {
        return try {
            val ssid = executeCommand("uci get wireless.default_radio0.ssid 2>/dev/null || echo ''")
            ssid.trim().ifEmpty { "MUDI_Router" }
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull SSID name")
            "MUDI_Router"
        }
    }

    /**
     * Pull whether SSID is hidden
     */
    private fun pullHiddenSsid(): Boolean {
        return try {
            val hidden = executeCommand("uci get wireless.default_radio0.hidden 2>/dev/null || echo '0'")
            hidden.trim() == "1"
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull hidden SSID status")
            false
        }
    }

    /**
     * Check if custom DNS is enabled (peerdns disabled)
     */
    private fun pullDnsEnabled(): Boolean {
        return try {
            val peerdns = executeCommand("uci get network.wan.peerdns 2>/dev/null || echo '1'")
            peerdns.trim() == "0" // DNS is enabled if peerdns is disabled
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull DNS enabled status")
            false
        }
    }

    /**
     * Pull primary DNS server
     */
    private fun pullPrimaryDns(): String {
        return try {
            val dns = executeCommand("uci get network.wan.dns 2>/dev/null || echo ''")
            dns.trim().split(" ").firstOrNull()?.trim() ?: ""
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull primary DNS")
            ""
        }
    }

    /**
     * Pull secondary DNS server
     */
    private fun pullSecondaryDns(): String {
        return try {
            val dns = executeCommand("uci get network.wan.dns 2>/dev/null || echo ''")
            val parts = dns.trim().split(" ")
            if (parts.size > 1) parts[1].trim() else ""
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull secondary DNS")
            ""
        }
    }

    /**
     * Pull WAN MAC address
     */
    private fun pullWanMac(): String {
        return try {
            // Try UCI first
            val uciMac = executeCommand("uci get network.wan.macaddr 2>/dev/null || echo ''")
            if (uciMac.trim().isNotEmpty()) {
                return uciMac.trim().uppercase()
            }

            // Fall back to reading from system
            val sysMac = executeCommand("cat /sys/class/net/eth0/address 2>/dev/null || echo ''")
            sysMac.trim().uppercase()
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull WAN MAC")
            ""
        }
    }

    /**
     * Pull wireless MAC address (2.4GHz)
     */
    private fun pullWirelessMac(): String {
        return try {
            val mac = executeCommand("uci get wireless.default_radio0.macaddr 2>/dev/null || echo ''")
            if (mac.trim().isNotEmpty()) {
                return mac.trim().uppercase()
            }

            // Try reading from system
            val sysMac = executeCommand("cat /sys/class/net/wlan0/address 2>/dev/null || echo ''")
            sysMac.trim().uppercase()
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull wireless MAC")
            ""
        }
    }

    /**
     * Pull wireless MAC address (5GHz)
     */
    private fun pullWireless5GHzMac(): String {
        return try {
            val mac = executeCommand("uci get wireless.default_radio1.macaddr 2>/dev/null || echo ''")
            if (mac.trim().isNotEmpty()) {
                return mac.trim().uppercase()
            }

            // Try reading from system
            val sysMac = executeCommand("cat /sys/class/net/wlan1/address 2>/dev/null || echo ''")
            sysMac.trim().uppercase()
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull 5GHz wireless MAC")
            ""
        }
    }

    /**
     * Pull hostname
     */
    private fun pullHostname(): String {
        return try {
            val hostname = executeCommand("uci get system.@system[0].hostname 2>/dev/null || echo ''")
            hostname.trim().ifEmpty {
                // Fall back to reading from proc
                executeCommand("cat /proc/sys/kernel/hostname 2>/dev/null || echo 'GL-MUDI'").trim()
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull hostname")
            "GL-MUDI"
        }
    }

    /**
     * Check if IPv6 is disabled
     */
    private fun pullIpv6Status(): Boolean {
        return try {
            val ipv6Wan = executeCommand("uci get network.wan.ipv6 2>/dev/null || echo '1'")
            ipv6Wan.trim() == "0" // IPv6 is disabled if set to 0
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull IPv6 status")
            false
        }
    }

    /**
     * Check if LuCI is installed
     */
    private fun pullLuciInstalled(): Boolean {
        return pullPackageInstalled("luci")
    }

    /**
     * Check if inbound WAN traffic is blocked
     */
    private fun pullInboundWanBlocked(): Boolean {
        return try {
            val input = executeCommand("uci get firewall.@zone[1].input 2>/dev/null || echo 'ACCEPT'")
            input.trim().uppercase() == "DROP" || input.trim().uppercase() == "REJECT"
        } catch (e: Exception) {
            Timber.e(e, "Failed to pull WAN firewall status")
            false
        }
    }

    /**
     * Check if a package is installed
     */
    private fun pullPackageInstalled(packageName: String): Boolean {
        return try {
            val result = executeCommand("opkg list-installed | grep -c '^$packageName ' || echo '0'")
            result.trim().toIntOrNull() ?: 0 > 0
        } catch (e: Exception) {
            Timber.e(e, "Failed to check if package $packageName is installed")
            false
        }
    }

    /**
     * Execute a command via SSH and return the output
     */
    private fun executeCommand(command: String): String {
        return try {
            sshConnectionHolder.executeCommand(command)
        } catch (e: Exception) {
            Timber.e(e, "Command execution failed: $command")
            throw SshException("Failed to execute command: ${e.message}")
        }
    }
}
