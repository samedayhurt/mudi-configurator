package com.glinet.configurator.core.router

import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.presentation.ui.orchestrator.ConfigurationStep

/** Works out which steps a configuration needs, in the order they have to run. */
object ConfigurationPlan {
    const val CONNECTION = "connection"
    const val FIRMWARE = "firmware"
    const val RESTART = "restart"
    const val VERIFY = "verify"

    /**
     * True when the firmware upgrade will erase the router. Nothing else can be
     * applied in that run: the router comes back without a password or SSH.
     */
    fun isFactoryReset(config: RouterConfiguration): Boolean =
        config.upgradeFirmware && !config.firmwareKeepConfig

    fun steps(config: RouterConfiguration): List<ConfigurationStep> = buildList {
        fun step(id: String, title: String, description: String) =
            add(ConfigurationStep(id = id, title = title, description = description))

        step(CONNECTION, "Check Connection", "Connecting and checking the settings")
        // New firmware goes first, because it can undo everything done before it.
        if (config.upgradeFirmware) step(FIRMWARE, "Upgrade Firmware", "Installing firmware and rebooting")
        if (isFactoryReset(config)) return@buildList

        // The remaining ids are step names in mudi-configure.sh.
        if (RouterScript.packageGroups(config).isNotEmpty()) {
            step("packages", "Remove Packages", "Removing cloud and telemetry packages")
        }
        if (config.ssidEnabled) step("network", "Configure WiFi", "Network name: ${config.ssidName}")
        if (config.macRandomizationEnabled) step("mac", "Change MAC Addresses", "WAN: ${config.wanMac}")
        step("radio", "Configure Radios", "Turning radios on or off and setting power")
        if (config.hostnameEnabled) step("hostname", "Set Hostname", config.hostname)
        if (config.dnsEnabled) step("dns", "Configure DNS", "${config.primaryDns} ${config.secondaryDns}".trim())
        if (config.disableIpv6 || config.blockInboundWan) step("firewall", "Configure Firewall", "Applying security rules")
        if (config.ttlBypassEnabled) step("ttl", "Set TTL", "Outgoing TTL: ${config.ttlValue}")
        if (config.installLuci) step("luci", "Install LuCI", "Installing the web interface")
        if (config.vpnProtocol != "NONE") step("vpn", "Configure VPN", config.vpnProtocol)
        if (config.installBlueMerle) step("bluemerle", "Set Up Blue-merle", "Installing the package")
        step(RESTART, "Restart Network", "Applying the changes")
        step(VERIFY, "Verify", "Checking every setting on the router")
    }
}
