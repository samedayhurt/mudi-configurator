package com.glinet.configurator

import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.router.ConfigurationPlan
import com.glinet.configurator.core.router.EsimAction
import com.glinet.configurator.core.router.EsimCard
import com.glinet.configurator.core.router.RouterScript
import com.glinet.configurator.presentation.ui.components.LineType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RouterScriptTest {

    private fun settings(config: RouterConfiguration) = RouterScript.renderConfig(config).lines()

    @Test
    fun `values cannot break out of their quotes`() {
        assertEquals("'plain'", RouterScript.shellQuote("plain"))
        assertEquals("""'a'\''; reboot; '\'''""", RouterScript.shellQuote("a'; reboot; '"))
        assertEquals("'\$(reboot) `id` \"'", RouterScript.shellQuote("\$(reboot) `id` \""))
    }

    @Test
    fun `settings that are switched off are left out`() {
        assertEquals(
            listOf("RADIO_24='on'", "RADIO_5='on'", ""),
            settings(
                RouterConfiguration(
                    ssidName = "x", ssidPassword = "password", wanMac = "02:00:00:00:00:01",
                    hostname = "x", primaryDns = "1.1.1.1", newImei = "1", changeImei = true
                )
            )
        )
    }

    @Test
    fun `turning hidden off is sent, so a hidden network can be shown again`() {
        val config = RouterConfiguration(ssidEnabled = true, ssidName = "n", ssidPassword = "password1")
        assertTrue("WIFI_HIDDEN='0'" in settings(config))
        assertTrue("WIFI_HIDDEN='1'" in settings(config.copy(hideSSID = true)))
    }

    @Test
    fun `power is only sent for radios that stay on`() {
        val lines = settings(RouterConfiguration(radio0TxPower = 17, radio1Enabled = false, radio1TxPower = 20))
        assertTrue("TXPOWER_24='17'" in lines)
        assertTrue("RADIO_5='off'" in lines)
        assertFalse(lines.any { it.startsWith("TXPOWER_5") })
    }

    @Test
    fun `dump is read back`() {
        val config = RouterScript.parseDump(
            """
            model=GL.iNet GL-E750
            firmware=4.3.26
            radio_24=on
            radio_5=off
            ssid_24=a=b 'c'
            wan_mac=94:83:c4:00:00:01
            dns=9.9.9.9 149.112.112.112
            ipv6_disabled=1
            ttl=65
            vendor_packages=cloud rtty
            vpn=
            """.trimIndent()
        )
        assertEquals("GL.iNet GL-E750", config.routerModel)
        assertEquals("a=b 'c'", config.ssidName)
        assertEquals("94:83:C4:00:00:01", config.wanMac)
        assertEquals("149.112.112.112", config.secondaryDns)
        assertEquals("NONE", config.vpnProtocol)
        assertEquals(65, config.ttlValue)
        assertTrue(config.disableIpv6 && config.ttlBypassEnabled && !config.radio1Enabled)
        assertFalse(config.removeGlCloud)
        assertTrue(config.removeGlMqtt)
    }

    @Test
    fun `script output is classified`() {
        assertEquals("done" to LineType.SUCCESS, RouterScript.classify("[ok] done"))
        assertEquals("bad" to LineType.ERROR, RouterScript.classify("[fail] bad"))
        assertEquals("uci commit" to LineType.COMMAND, RouterScript.classify("$ uci commit"))
        assertEquals("plain" to LineType.OUTPUT, RouterScript.classify("plain"))
    }

    @Test
    fun `a factory-resetting upgrade runs nothing else`() {
        val config = RouterConfiguration(upgradeFirmware = true, ssidEnabled = true, dnsEnabled = true)
        assertEquals(listOf("connection", "firmware"), ConfigurationPlan.steps(config).map { it.id })
    }

    @Test
    fun `firmware that keeps settings goes before them`() {
        val config = RouterConfiguration(upgradeFirmware = true, firmwareKeepConfig = true, dnsEnabled = true)
        assertEquals(
            listOf("connection", "firmware", "radio", "dns", "restart", "verify"),
            ConfigurationPlan.steps(config).map { it.id }
        )
    }

    @Test
    fun `every planned step exists in the script, in the same order`() {
        val script = File("../scripts/mudi-configure.sh").readText()
        val scriptSteps = Regex("(?m)^STEPS=\"(.*)\"$").find(script)!!.groupValues[1].split(" ")
        val everything = RouterConfiguration(
            ssidEnabled = true, macRandomizationEnabled = true, hostnameEnabled = true, dnsEnabled = true,
            disableIpv6 = true, ttlBypassEnabled = true, removeGlCloud = true, installLuci = true,
            vpnProtocol = "WIREGUARD", installBlueMerle = true
        )
        val appOnly = setOf("connection", "restart", "verify")
        assertEquals(scriptSteps, ConfigurationPlan.steps(everything).map { it.id } - appOnly)
    }

    @Test
    fun `eSIM card is read back`() {
        val card = EsimCard.parse(
            "eid=89049032\nfree=400000\nprofile=8944501\ton\tOld Carrier\tPlan A=1\t\n" +
                "profile=8949000\toff\tT\u00ebst\tTest\tHolidays\nprofile=8949001\toff\t\t\t\npending=2\n"
        )
        assertEquals("89049032", card.eid)
        assertEquals(400_000, card.freeBytes)
        assertEquals(2, card.pendingMessages)
        assertEquals(listOf("Old Carrier, Plan A=1", "Holidays", "8949001"), card.profiles.map { it.title })
        assertEquals(listOf(true, false, false), card.profiles.map { it.enabled })
    }

    @Test
    fun `every eSIM action and setting exists in the script`() {
        val script = File("../scripts/mudi-configure.sh").readText()
        fun words(name: String) = Regex("(?m)^$name=\"(.*)\"$").find(script)!!.groupValues[1].split(" ").toSet()
        val actions = listOf(
            EsimAction.Add(" LPA:1\$a.b\$c ", "1", true), EsimAction.Enable("1"), EsimAction.Disable("1"),
            EsimAction.Delete("1"), EsimAction.Rename("1", "n"), EsimAction.Sync(false)
        )
        assertEquals(words("ESIM_ACTIONS"), actions.map { it.name }.toSet() + "list")
        assertEquals(words("ESIM_SETTINGS"), actions.flatMap { it.settings.keys }.toSet())
        assertEquals("ESIM_CODE='LPA:1\$a.b\$c'", RouterScript.renderSettings(actions[0].settings).lines()[0])
    }

    @Test
    fun `script has no Windows line endings`() {
        assertFalse(File("../scripts/mudi-configure.sh").readText().contains('\r'))
    }
}
