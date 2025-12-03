package com.glinet.configurator.domain.model

import java.time.LocalDateTime

/**
 * Represents the status of a configuration step.
 */
enum class StepStatus {
    /**
     * The step has not been started yet
     */
    PENDING,

    /**
     * The step is currently in progress
     */
    IN_PROGRESS,

    /**
     * The step has been completed successfully
     */
    COMPLETED,

    /**
     * The step failed during execution
     */
    FAILED,

    /**
     * The step was skipped
     */
    SKIPPED
}

/**
 * Represents the result of a configuration step.
 *
 * @param stepId The ID of the step
 * @param status The current status of the step
 * @param message An optional message describing the step or result
 * @param progress A value between 0 and 100 indicating the progress of the step
 * @param startTime When the step started execution
 * @param endTime When the step ended execution (null if still running)
 */
data class ConfigurationStepResult(
    val stepId: String,
    val status: StepStatus,
    val message: String = "",
    val progress: Int = 0,
    val startTime: LocalDateTime? = null,
    val endTime: LocalDateTime? = null
) {
    init {
        require(progress in 0..100) { "Progress must be between 0 and 100, got $progress" }
        require(stepId.isNotEmpty()) { "Step ID must not be empty" }
    }

    /**
     * Returns the duration of the step in milliseconds, or null if the step is still running.
     */
    fun getDurationMillis(): Long? {
        return if (startTime != null && endTime != null) {
            java.time.temporal.ChronoUnit.MILLIS.between(startTime, endTime)
        } else {
            null
        }
    }

    /**
     * Returns true if the step is still running.
     */
    fun isRunning(): Boolean = status == StepStatus.IN_PROGRESS
}

/**
 * A sealed class representing different configuration steps for router setup.
 *
 * This sealed class provides type-safe configuration steps that can be executed
 * in sequence to configure the router for various purposes.
 */
sealed class ConfigurationStep {
    /**
     * Abstract property for the step ID.
     */
    abstract val stepId: String

    /**
     * Step for connecting to the router via WiFi or Ethernet.
     *
     * @param stepId The unique identifier for this step
     * @param routerIp The IP address of the router to connect to
     * @param connectionType The type of connection (WiFi, Ethernet, SSH)
     * @param timeout The connection timeout in milliseconds
     */
    data class ConnectRouter(
        override val stepId: String = "connect_router",
        val routerIp: String = "192.168.8.1",
        val connectionType: String = "WiFi",
        val timeout: Long = 30000
    ) : ConfigurationStep()

    /**
     * Step for authenticating with the router.
     *
     * @param stepId The unique identifier for this step
     * @param username The username for authentication
     * @param password The password for authentication
     */
    data class AuthenticateRouter(
        override val stepId: String = "authenticate_router",
        val username: String,
        val password: String
    ) : ConfigurationStep()

    /**
     * Step for updating the router's firmware.
     *
     * @param stepId The unique identifier for this step
     * @param firmwareUrl The URL to download the firmware from
     * @param version The version of the firmware to update to
     * @param backupConfig Whether to backup the configuration before updating
     */
    data class UpdateFirmware(
        override val stepId: String = "update_firmware",
        val firmwareUrl: String,
        val version: String,
        val backupConfig: Boolean = true
    ) : ConfigurationStep()

    /**
     * Step for configuring the network settings.
     *
     * @param stepId The unique identifier for this step
     * @param wifiSsid The SSID for the WiFi network
     * @param wifiPassword The password for the WiFi network
     * @param enableDualBand Whether to enable dual-band WiFi
     */
    data class ConfigureNetwork(
        override val stepId: String = "configure_network",
        val wifiSsid: String,
        val wifiPassword: String,
        val enableDualBand: Boolean = true
    ) : ConfigurationStep()

    /**
     * Step for configuring firewall rules.
     *
     * @param stepId The unique identifier for this step
     * @param enableFirewall Whether to enable the firewall
     * @param enableUPnP Whether to enable UPnP
     */
    data class ConfigureFirewall(
        override val stepId: String = "configure_firewall",
        val enableFirewall: Boolean = true,
        val enableUPnP: Boolean = false
    ) : ConfigurationStep()

    /**
     * Step for configuring VPN settings.
     *
     * @param stepId The unique identifier for this step
     * @param vpnType The type of VPN to configure
     * @param vpnServer The VPN server address
     * @param enableVpn Whether to enable VPN
     */
    data class ConfigureVpn(
        override val stepId: String = "configure_vpn",
        val vpnType: String,
        val vpnServer: String,
        val enableVpn: Boolean = false
    ) : ConfigurationStep()

    /**
     * Step for configuring DNS settings.
     *
     * @param stepId The unique identifier for this step
     * @param primaryDns The primary DNS server address
     * @param secondaryDns The secondary DNS server address
     * @param enableDns Whether to enable custom DNS
     */
    data class ConfigureDns(
        override val stepId: String = "configure_dns",
        val primaryDns: String,
        val secondaryDns: String = "",
        val enableDns: Boolean = true
    ) : ConfigurationStep()

    /**
     * Step for configuring BlueMerle modem settings.
     *
     * @param stepId The unique identifier for this step
     * @param imei The International Mobile Equipment Identity
     * @param changeMethod The method to use for changing IMEI
     */
    data class ConfigureBlueMerle(
        override val stepId: String = "configure_bluemerle",
        val imei: String,
        val changeMethod: String = "SHELL"
    ) : ConfigurationStep()

    /**
     * Step for rebooting the router.
     *
     * @param stepId The unique identifier for this step
     * @param waitForReboot Whether to wait for the router to reboot
     * @param timeoutMs The timeout in milliseconds to wait for reboot
     */
    data class RebootRouter(
        override val stepId: String = "reboot_router",
        val waitForReboot: Boolean = true,
        val timeoutMs: Long = 120000
    ) : ConfigurationStep()

    /**
     * Step for collecting device information.
     *
     * @param stepId The unique identifier for this step
     */
    data class CollectDeviceInfo(
        override val stepId: String = "collect_device_info"
    ) : ConfigurationStep()

    /**
     * Step for verifying the configuration.
     *
     * @param stepId The unique identifier for this step
     */
    data class VerifyConfiguration(
        override val stepId: String = "verify_configuration"
    ) : ConfigurationStep()

    /**
     * Step for applying packages or modules to the router.
     *
     * @param stepId The unique identifier for this step
     * @param packages The list of package names to install
     */
    data class ApplyPackages(
        override val stepId: String = "apply_packages",
        val packages: List<String> = emptyList()
    ) : ConfigurationStep()

    /**
     * Step for applying MAC address configurations.
     *
     * @param stepId The unique identifier for this step
     * @param macAddresses Map of interface names to MAC addresses
     */
    data class ApplyMacAddresses(
        override val stepId: String = "apply_mac_addresses",
        val macAddresses: Map<String, MacAddress> = emptyMap()
    ) : ConfigurationStep()
}
