package com.glinet.configurator

import com.glinet.configurator.core.util.RouterMacOui
import com.glinet.configurator.presentation.ui.settings.ConfigurationSettingsState
import com.glinet.configurator.presentation.ui.settings.DnsProvider
import com.glinet.configurator.presentation.ui.settings.FirmwareSource
import com.glinet.configurator.presentation.ui.settings.SettingsValidation
import com.glinet.configurator.presentation.ui.settings.VpnProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsValidationTest {

    private val valid = ConfigurationSettingsState(
        ssidPassword = "password1",
        wanMac = "02:00:00:00:00:01",
        radio0Mac = "02:00:00:00:00:02",
        radio1Mac = "02:00:00:00:00:03"
    )

    @Test
    fun `ssid length is counted in bytes`() {
        assertNull(SettingsValidation.ssidError("a".repeat(32)))
        assertNotNull(SettingsValidation.ssidError("é".repeat(17)))
        assertNotNull(SettingsValidation.ssidError("a\nb"))
    }

    @Test
    fun `password limits`() {
        assertNotNull(SettingsValidation.passwordError("1234567"))
        assertNull(SettingsValidation.passwordError("12345678"))
        assertNotNull(SettingsValidation.passwordError("a".repeat(64)))
        assertNotNull(SettingsValidation.passwordError("pässword1"))
    }

    @Test
    fun `ip addresses`() {
        listOf("1.1.1.1", "255.0.10.199").forEach { assertTrue(it, SettingsValidation.isValidIp(it)) }
        listOf("", "1.1.1", "1.1.1.256", "1.1.1.1.", "1.1.1.1.1", "01.1.1.1", "a.b.c.d")
            .forEach { assertFalse(it, SettingsValidation.isValidIp(it)) }
    }

    @Test
    fun `imei check digit`() {
        assertTrue(SettingsValidation.isValidImei("490154203237518"))
        assertFalse(SettingsValidation.isValidImei("490154203237517"))
        assertFalse(SettingsValidation.isValidImei(""))
    }

    @Test
    fun `multicast mac addresses are refused`() {
        assertTrue(RouterMacOui.isValidMacFormat("02:00:00:00:00:01"))
        assertFalse(RouterMacOui.isValidMacFormat("01:00:00:00:00:01"))
        assertFalse(RouterMacOui.isValidMacFormat("02-00-00-00-00-01"))
    }

    @Test
    fun `generated mac addresses are usable`() {
        repeat(200) {
            assertTrue(RouterMacOui.isValidMacFormat(RouterMacOui.generateClientDeviceMac()))
            assertTrue(RouterMacOui.isValidMacFormat(RouterMacOui.generateRandomMac()))
        }
        RouterMacOui.vendors.forEach { vendor ->
            val macs = RouterMacOui.generateRelatedMacs(vendor, 2)
            assertEquals(vendor, 2, macs.toSet().size)
            assertTrue(vendor, macs.all(RouterMacOui::isValidMacFormat))
        }
    }

    @Test
    fun `vpn kind is recognised`() {
        assertEquals(VpnProtocol.WIREGUARD, SettingsValidation.vpnProtocolOf("# x\n[Interface]\nPrivateKey = a"))
        assertEquals(VpnProtocol.OPENVPN, SettingsValidation.vpnProtocolOf("client\nremote example.com 1194"))
        assertNull(SettingsValidation.vpnProtocolOf("https://example.com"))
    }

    @Test
    fun `vpn cannot be chosen without a configuration`() {
        assertTrue(valid.isValid)
        assertFalse(valid.copy(vpnProtocol = VpnProtocol.WIREGUARD).isValid)
        assertTrue(valid.copy(vpnProtocol = VpnProtocol.WIREGUARD, vpnConfigContent = "[Interface]").isValid)
    }

    @Test
    fun `bad values block the form even when another field is fine`() {
        assertFalse(valid.copy(wanMac = "nonsense").isValid)
        assertFalse(valid.copy(dnsProvider = DnsProvider.CUSTOM, customPrimaryDns = "1.1.1.1", customSecondaryDns = "x").isValid)
        assertFalse(valid.copy(ssidPassword = "").isValid)
    }

    @Test
    fun `a factory-resetting upgrade only needs the firmware`() {
        val upgrade = ConfigurationSettingsState(upgradeFirmware = true, firmwareSource = FirmwareSource.URL)
        assertFalse(upgrade.isValid)
        assertTrue(upgrade.copy(firmwareUrl = "https://example.com/fw.bin").isValid)
        assertFalse(upgrade.copy(firmwareUrl = "https://example.com/fw.bin", firmwareKeepConfig = true).isValid)
    }
}
