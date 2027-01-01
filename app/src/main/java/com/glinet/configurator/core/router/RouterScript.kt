package com.glinet.configurator.core.router

import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.presentation.ui.components.LineType
import java.io.InputStream

/**
 * Runs scripts/mudi-configure.sh on the router.
 *
 * That script holds all the router-side logic and also works on its own from a
 * computer. The app only uploads it with the chosen settings and calls its
 * steps, so both always configure a router the same way.
 *
 * All calls block; use them from Dispatchers.IO.
 *
 * @param loadScript reads the bundled copy of the script
 */
class RouterScript(
    private val ssh: SshConnectionHolder,
    private val loadScript: () -> ByteArray
) {
    /** Copies the script and the settings to the router. */
    fun upload(config: RouterConfiguration?) {
        ssh.executeCommand("rm -rf $DIR && umask 077 && mkdir -p $DIR")
        ssh.upload(SCRIPT, loadScript().inputStream())
        run("abort")  // a run that lost its connection may still be going
        if (config != null) {
            ssh.upload("$DIR/config", renderConfig(config).byteInputStream())
            if (config.vpnConfigContent.isNotEmpty()) {
                ssh.upload("$DIR/vpn.conf", config.vpnConfigContent.byteInputStream())
            }
        }
    }

    fun uploadFirmware(image: InputStream) {
        ssh.upload("$DIR/firmware.bin", image, timeoutMs = LONG_TIMEOUT_MS)
    }

    /** Runs one action, passing its output on line by line. Throws if it fails. */
    fun run(action: String, step: String = "", onLine: (String) -> Unit = {}): String =
        ssh.executeCommand(
            "sh $SCRIPT --on-router $DIR $action $step",
            timeoutMs = LONG_TIMEOUT_MS,
            onLine = onLine
        )

    /** Reads the router's current settings. */
    fun readCurrentConfiguration(): RouterConfiguration {
        upload(null)
        return try {
            parseDump(run("dump"))
        } finally {
            cleanUp()
        }
    }

    /** Reads the eSIM card in the router's SIM slot. */
    fun readEsimCard(onLine: (String) -> Unit = {}): EsimCard = EsimCard.parse(runEsim("list", emptyMap(), onLine))

    /** Changes something on the eSIM card. Throws if it fails. */
    fun esim(action: EsimAction, onLine: (String) -> Unit = {}) {
        runEsim(action.name, action.settings, onLine)
    }

    private fun runEsim(action: String, settings: Map<String, String>, onLine: (String) -> Unit): String {
        upload(null)
        return try {
            ssh.upload("$DIR/config", renderSettings(settings).byteInputStream())
            run("esim", action, onLine)
        } finally {
            cleanUp()
        }
    }

    /**
     * Stops whatever is still running on the router, and removes the uploaded
     * files, which include the WiFi password and VPN keys.
     */
    fun cleanUp() {
        ssh.executeCommand("[ ! -e $SCRIPT ] || sh $SCRIPT --on-router $DIR abort; rm -rf $DIR")
    }

    companion object {
        private const val DIR = "/tmp/mudi-configurator"
        private const val SCRIPT = "$DIR/mudi-configure.sh"
        private const val LONG_TIMEOUT_MS = 15 * 60 * 1000L
        const val ASSET_NAME = "mudi-configure.sh"

        /** Quotes a value so that a shell reads it back exactly, whatever it contains. */
        fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

        /** The settings file the script reads. Settings left out are not touched. */
        fun renderConfig(config: RouterConfiguration): String {
            val settings = linkedMapOf<String, String>()
            fun set(name: String, value: String) {
                if (value.isNotEmpty()) settings[name] = value
            }
            fun flag(name: String, value: Boolean) = set(name, if (value) "1" else "")

            if (config.ssidEnabled) {
                set("WIFI_SSID", config.ssidName)
                set("WIFI_PASSWORD", config.ssidPassword)
                set("WIFI_HIDDEN", if (config.hideSSID) "1" else "0")
            }
            if (config.macRandomizationEnabled) {
                set("WAN_MAC", config.wanMac)
                if (config.wirelessMacEnabled) {
                    set("WIFI_MAC_24", config.radio0Mac)
                    set("WIFI_MAC_5", config.radio1Mac)
                }
            }
            set("RADIO_24", if (config.radio0Enabled) "on" else "off")
            set("RADIO_5", if (config.radio1Enabled) "on" else "off")
            if (config.radio0Enabled && config.radio0TxPower > 0) set("TXPOWER_24", "${config.radio0TxPower}")
            if (config.radio1Enabled && config.radio1TxPower > 0) set("TXPOWER_5", "${config.radio1TxPower}")
            if (config.hostnameEnabled) set("ROUTER_NAME", config.hostname)
            if (config.dnsEnabled) set("DNS", "${config.primaryDns} ${config.secondaryDns}".trim())
            flag("DISABLE_IPV6", config.disableIpv6)
            flag("BLOCK_WAN", config.blockInboundWan)
            if (config.ttlBypassEnabled) set("TTL", "${config.ttlValue}")
            set("REMOVE_PACKAGES", packageGroups(config).joinToString(" "))
            flag("INSTALL_LUCI", config.installLuci)
            if (config.vpnProtocol != "NONE") {
                set("VPN_CONFIG", "vpn.conf")
                flag("VPN_KILL_SWITCH", config.vpnKillSwitch)
            }
            if (config.installBlueMerle) {
                set(
                    "BLUE_MERLE",
                    when (config.blueMerleSource) {
                        "OPKG" -> "opkg"
                        "GITHUB_SPECIFIC" -> config.blueMerleVersion
                        else -> "latest"
                    }
                )
                flag("BLUE_MERLE_UNTESTED", config.blueMerleAllowUntested)
                if (config.changeImei) set("IMEI", config.newImei)
            }
            if (config.upgradeFirmware) {
                set("FIRMWARE", if (config.firmwareSource == "LOCAL_FILE") "firmware.bin" else config.firmwareUrl)
                flag("FIRMWARE_KEEP_SETTINGS", config.firmwareKeepConfig)
            }
            return renderSettings(settings)
        }

        fun renderSettings(settings: Map<String, String>): String =
            settings.entries.joinToString("") { (name, value) -> "$name=${shellQuote(value)}\n" }

        /** Names of the script's package groups selected in [config]. */
        fun packageGroups(config: RouterConfiguration): List<String> = listOf(
            "cloud" to config.removeGlCloud,
            "mqtt" to config.removeGlMqtt,
            "rtty" to config.removeGlRtty,
            "traffic" to config.removeGlTraffic,
            "bigdata" to config.removeGlBigdata,
            "upload" to config.removeGlUpload,
            "sdk4cloud" to config.removeGlSdk4Cloud,
            "ddns" to config.removeGlDdns,
            "s2s" to config.removeGlS2s,
            "tertf" to config.removeGlTertf,
            "gps" to config.removeGlGps,
            "siderouter" to config.removeGlSiderouter
        ).filter { it.second }.map { it.first }

        /** Turns the script's key=value report into a configuration. */
        fun parseDump(dump: String): RouterConfiguration {
            val values = dump.lines()
                .filter { '=' in it }
                .associate { it.substringBefore('=') to it.substringAfter('=') }
            fun text(name: String) = values[name].orEmpty().trim()
            val dns = text("dns").split(' ').filter { it.isNotEmpty() }
            val installed = text("vendor_packages").split(' ').toSet()

            return RouterConfiguration(
                ssidEnabled = true,
                ssidName = values["ssid_24"] ?: values["ssid_5"].orEmpty(),
                hideSSID = text("hidden_24") == "1",
                dnsEnabled = dns.isNotEmpty(),
                primaryDns = dns.getOrElse(0) { "" },
                secondaryDns = dns.getOrElse(1) { "" },
                macRandomizationEnabled = true,
                wanMac = text("wan_mac").uppercase(),
                radio0Mac = text("mac_24").uppercase(),
                radio1Mac = text("mac_5").uppercase(),
                wirelessMacEnabled = true,
                radio0Enabled = text("radio_24") != "off",
                radio1Enabled = text("radio_5") != "off",
                radio0TxPower = text("txpower_24").toIntOrNull() ?: 0,
                radio1TxPower = text("txpower_5").toIntOrNull() ?: 0,
                hostnameEnabled = true,
                hostname = text("hostname"),
                disableIpv6 = text("ipv6_disabled") == "1",
                blockInboundWan = text("wan_blocked") == "1",
                installLuci = text("luci") == "1",
                ttlBypassEnabled = text("ttl").isNotEmpty(),
                ttlValue = text("ttl").toIntOrNull() ?: 65,
                removeGlCloud = "cloud" !in installed,
                removeGlMqtt = "mqtt" !in installed,
                removeGlRtty = "rtty" !in installed,
                removeGlTraffic = "traffic" !in installed,
                removeGlBigdata = "bigdata" !in installed,
                removeGlUpload = "upload" !in installed,
                removeGlSdk4Cloud = "sdk4cloud" !in installed,
                removeGlDdns = "ddns" !in installed,
                removeGlS2s = "s2s" !in installed,
                removeGlTertf = "tertf" !in installed,
                removeGlGps = "gps" !in installed,
                removeGlSiderouter = "siderouter" !in installed,
                vpnProtocol = text("vpn").uppercase().ifEmpty { "NONE" },
                installBlueMerle = text("blue_merle") == "1",
                routerModel = text("model"),
                firmwareVersion = text("firmware")
            )
        }

        /** Splits the script's output prefix from the message and picks a colour for it. */
        fun classify(line: String): Pair<String, LineType> = when {
            line.startsWith("$ ") -> line.drop(2) to LineType.COMMAND
            line.startsWith("[info] ") -> line.drop(7) to LineType.INFO
            line.startsWith("[ok] ") -> line.drop(5) to LineType.SUCCESS
            line.startsWith("[warn] ") -> line.drop(7) to LineType.ERROR
            line.startsWith("[fail] ") -> line.drop(7) to LineType.ERROR
            else -> line to LineType.OUTPUT
        }
    }
}
