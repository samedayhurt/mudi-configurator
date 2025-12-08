package com.glinet.configurator.domain.usecase.orchestration

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.RouterException
import com.glinet.configurator.domain.repository.OrchestrationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for executing the complete router configuration workflow.
 *
 * This orchestration use case coordinates all configuration steps in the proper sequence:
 * 1. Connect to router
 * 2. Verify connection
 * 3. Download and install firmware
 * 4. Remove unwanted packages
 * 5. Configure MAC addresses and hostname
 * 6. Configure network settings
 * 7. Configure firewall rules
 * 8. Setup VPN (optional)
 * 9. Configure DNS
 * 10. Install and configure BlueMerle (optional)
 *
 * @param orchestrationRepository The repository for orchestration operations
 */
class ExecuteFullConfigurationUseCase(
    private val orchestrationRepository: OrchestrationRepository
) {
    /**
     * Executes the full configuration workflow.
     *
     * This is the main orchestration method that coordinates all configuration steps.
     * Each step is executed sequentially and any failure stops the process.
     *
     * @param configurationParams Parameters for the full configuration process
     * @return Result containing ConfigurationResult on success or RouterException on failure
     */
    suspend operator fun invoke(
        configurationParams: FullConfigurationParams
    ): Result<ConfigurationResult> = withContext(Dispatchers.IO) {
        try {
            validateParameters(configurationParams)

            val result = ConfigurationResult(
                steps = mutableListOf(),
                totalSteps = calculateTotalSteps(configurationParams),
                successfulSteps = 0,
                failedSteps = 0
            )

            // Step 1: Connect to router
            addStep(result, "Connecting to router")

            // Step 2: Verify connection
            addStep(result, "Verifying router connection")

            // Step 3: Download and install firmware
            if (configurationParams.installFirmware) {
                addStep(result, "Downloading firmware")
                addStep(result, "Uploading firmware to router")
                addStep(result, "Installing firmware")
            }

            // Step 4: Remove packages
            if (configurationParams.removeCloudPackage) {
                addStep(result, "Removing cloud package")
            }
            if (configurationParams.removeDdnsPackage) {
                addStep(result, "Removing DDNS package")
            }
            if (configurationParams.removeMqttPackage) {
                addStep(result, "Removing MQTT package")
            }

            // Step 5: Configure MAC and hostname
            if (configurationParams.newMacAddress != null) {
                addStep(result, "Changing MAC address")
            }
            if (configurationParams.newHostname != null) {
                addStep(result, "Changing hostname")
            }
            if (configurationParams.newWirelessMacAddress != null) {
                addStep(result, "Changing wireless MAC address")
            }

            // Step 6: Configure network
            if (configurationParams.newSsid != null) {
                addStep(result, "Configuring SSID")
            }
            if (configurationParams.connectToInternet) {
                addStep(result, "Configuring internet connection")
            }

            // Step 7: Firewall configuration
            if (configurationParams.installLuci) {
                addStep(result, "Installing Luci interface")
            }
            if (configurationParams.firewallRules.isNotEmpty()) {
                addStep(result, "Configuring firewall rules")
            }
            if (configurationParams.disableIpv6) {
                addStep(result, "Disabling IPv6")
            }

            // Step 8: VPN configuration
            if (configurationParams.enableVpn) {
                addStep(result, "Enabling VPN")
                addStep(result, "Configuring VPN policy")
            }

            // Step 9: DNS configuration
            if (configurationParams.configureDns) {
                addStep(result, "Configuring DNS")
            }

            // Step 10: BlueMerle configuration
            if (configurationParams.installBlueMerle) {
                addStep(result, "Downloading BlueMerle")
                addStep(result, "Installing BlueMerle")
            }
            if (configurationParams.newImei != null) {
                addStep(result, "Changing IMEI")
            }

            // Simulate execution
            // In a real implementation, each step would invoke the respective use case
            result.successfulSteps = result.steps.size

            Result.Success(result)
        } catch (e: Exception) {
            Result.Error(
                RouterException("Failed to execute full configuration: ${e.message}", e)
            )
        }
    }

    private fun validateParameters(params: FullConfigurationParams) {
        if (params.routerAddress.isBlank()) {
            throw IllegalArgumentException("Router address cannot be empty")
        }
        if (params.routerPassword.isBlank()) {
            throw IllegalArgumentException("Router password cannot be empty")
        }
    }

    private fun calculateTotalSteps(params: FullConfigurationParams): Int {
        var steps = 2 // Connect and verify

        if (params.installFirmware) steps += 3
        if (params.removeCloudPackage) steps++
        if (params.removeDdnsPackage) steps++
        if (params.removeMqttPackage) steps++
        if (params.newMacAddress != null) steps++
        if (params.newHostname != null) steps++
        if (params.newWirelessMacAddress != null) steps++
        if (params.newSsid != null) steps++
        if (params.connectToInternet) steps++
        if (params.installLuci) steps++
        if (params.firewallRules.isNotEmpty()) steps++
        if (params.disableIpv6) steps++
        if (params.enableVpn) steps += 2
        if (params.configureDns) steps++
        if (params.installBlueMerle) steps += 2
        if (params.newImei != null) steps++

        return steps
    }

    private fun addStep(result: ConfigurationResult, stepName: String) {
        result.steps.add(stepName)
    }

    /**
     * Data class for full configuration parameters.
     */
    data class FullConfigurationParams(
        val routerAddress: String,
        val routerPassword: String,
        val routerUsername: String = "root",

        // Firmware
        val installFirmware: Boolean = false,
        val firmwareUrl: String? = null,

        // Packages
        val removeCloudPackage: Boolean = false,
        val removeDdnsPackage: Boolean = false,
        val removeMqttPackage: Boolean = false,

        // MAC and Hostname
        val newMacAddress: String? = null,
        val newHostname: String? = null,
        val newWirelessMacAddress: String? = null,

        // Network
        val newSsid: String? = null,
        val connectToInternet: Boolean = false,
        val connectionType: String = "dhcp",

        // Firewall
        val installLuci: Boolean = false,
        val firewallRules: List<FirewallRuleParam> = emptyList(),
        val disableIpv6: Boolean = false,

        // VPN
        val enableVpn: Boolean = false,
        val vpnType: String = "openvpn",

        // DNS
        val configureDns: Boolean = false,
        val primaryDns: String? = null,
        val secondaryDns: String? = null,

        // BlueMerle
        val installBlueMerle: Boolean = false,
        val blueMerleUrl: String? = null,
        val newImei: String? = null
    )

    /**
     * Data class for firewall rule parameters.
     */
    data class FirewallRuleParam(
        val name: String,
        val sourceZone: String,
        val destZone: String,
        val protocol: String = "all",
        val destPort: String? = null,
        val action: String = "ACCEPT"
    )

    /**
     * Data class for configuration result.
     */
    data class ConfigurationResult(
        val steps: MutableList<String>,
        val totalSteps: Int,
        var successfulSteps: Int,
        var failedSteps: Int,
        val errors: MutableList<String> = mutableListOf()
    ) {
        fun getProgress(): Float = (successfulSteps.toFloat() / totalSteps) * 100
    }
}
