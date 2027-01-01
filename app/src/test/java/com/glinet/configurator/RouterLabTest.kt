package com.glinet.configurator

import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.core.router.ConfigurationPlan
import com.glinet.configurator.core.router.RouterScript
import com.glinet.configurator.domain.exception.SshException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Configures a real router through the app's own code. WARNING: it changes the
 * router's settings, so only point it at one you can reset, such as OpenWrt in
 * a virtual machine.
 *
 * Skipped unless MUDI_TEST_ROUTER (host:port) and MUDI_TEST_PASSWORD are set.
 */
class RouterLabTest {

    private val ssh = SshConnectionHolder()
    private val script = RouterScript(ssh) { File("../scripts/mudi-configure.sh").readBytes() }
    private val config = RouterConfiguration(
        ssidEnabled = true, ssidName = "it's \$(touch /tmp/pwned) `x`", ssidPassword = "p'a\"s\$s;word",
        dnsEnabled = true, primaryDns = "9.9.9.9", secondaryDns = "149.112.112.112",
        macRandomizationEnabled = true, wanMac = "02:11:22:33:44:55",
        wirelessMacEnabled = true, radio0Mac = "02:11:22:33:44:66", radio1Mac = "02:11:22:33:44:77",
        radio0TxPower = 10, hostnameEnabled = true, hostname = "lab-router",
        disableIpv6 = true, blockInboundWan = true, ttlBypassEnabled = true, ttlValue = 66,
        removeGlCloud = true
    )

    @Before
    fun connect() {
        val router = System.getenv("MUDI_TEST_ROUTER")
        assumeTrue("MUDI_TEST_ROUTER is not set", router != null)
        val (host, port) = router!!.split(":")
        runBlocking { ssh.connect(host, System.getenv("MUDI_TEST_PASSWORD").orEmpty(), port.toInt()) }
    }

    @Test
    fun `configures and verifies a router`() {
        script.upload(config)
        script.run("validate")
        val appOnly = setOf(ConfigurationPlan.CONNECTION, ConfigurationPlan.RESTART, ConfigurationPlan.VERIFY)
        ConfigurationPlan.steps(config).map { it.id }.filter { it !in appOnly }.forEach { script.run("apply", it) }
        script.run("restart")
        ssh.disconnect()
        Thread.sleep(8_000)
        assertTrue(runBlocking { ssh.attemptReconnection(40, 2_000) })
        val lines = mutableListOf<String>()
        script.run("verify") { lines += it }
        assertTrue(lines.joinToString("\n"), lines.any { it.startsWith("[ok] ") } && lines.none { it.startsWith("[fail] ") })

        val now = script.readCurrentConfiguration()
        assertEquals(config.ssidName, now.ssidName)
        assertEquals(config.wanMac, now.wanMac)
        assertEquals(config.primaryDns, now.primaryDns)
        assertEquals(config.hostname, now.hostname)
        assertEquals(66, now.ttlValue)
        assertEquals("absent\n", ssh.executeCommand("[ -e /tmp/pwned ] && echo present || echo absent"))
        assertEquals("absent\n", ssh.executeCommand("[ -e /tmp/mudi-configurator ] && echo present || echo absent"))
    }

    @Test
    fun `reports why something failed`() {
        script.upload(config.copy(primaryDns = "not-an-address"))
        val error = assertThrows(SshException::class.java) { script.run("validate") }
        assertTrue(error.message, error.message!!.contains("settings are not valid"))
        script.cleanUp()

        val stderr = assertThrows(SshException::class.java) { ssh.executeCommand("echo broken >&2; exit 3") }
        assertEquals("broken", stderr.message)
        assertThrows(SshException::class.java) { ssh.executeCommand("sleep 20", timeoutMs = 1_000) }
        assertEquals("still works\n", ssh.executeCommand("echo still works"))
    }

    @Test
    fun `cleaning up stops a step that lost its connection`() {
        // A stand-in for a slow step: same command line, but it only waits.
        ssh.executeCommand("mkdir -p /tmp/mudi-configurator && echo 'sleep 60; touch /tmp/not-stopped' > /tmp/mudi-configurator/mudi-configure.sh")
        assertThrows(SshException::class.java) {
            ssh.executeCommand("sh /tmp/mudi-configurator/mudi-configure.sh --on-router /tmp/mudi-configurator apply dns", timeoutMs = 1_000)
        }
        val running = "ps w | grep '[o]n-router.*apply' | wc -l"
        assertEquals("1", ssh.executeCommand(running).trim())
        script.upload(null)
        assertEquals("0", ssh.executeCommand(running).trim())
        script.cleanUp()
    }

    @Test
    fun `uploads large files intact`() {
        val data = ByteArray(8_000_000) { (it * 31 + it / 256).toByte() }
        ssh.upload("/tmp/lab.bin", data.inputStream())
        val expected = java.security.MessageDigest.getInstance("MD5").digest(data).joinToString("") { "%02x".format(it) }
        assertEquals(expected, ssh.executeCommand("md5sum </tmp/lab.bin; rm /tmp/lab.bin").take(32))
    }
}
