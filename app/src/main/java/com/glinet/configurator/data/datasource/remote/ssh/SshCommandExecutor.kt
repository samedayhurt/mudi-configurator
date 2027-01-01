package com.glinet.configurator.data.datasource.remote.ssh

import com.glinet.configurator.core.security.InputValidator
import com.glinet.configurator.domain.exception.SshException
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSchException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Executes UCI commands and other shell commands via SSH.
 *
 * Supports executing UCI configuration commands, package operations,
 * and arbitrary shell commands on the GL-iNet router.
 *
 * SECURITY: All user-supplied input is validated and escaped to prevent
 * command injection attacks.
 *
 * @property sshClient The SSH client connection
 */
class SshCommandExecutor(
    private val sshClient: SshClient
) {
    companion object {
        private const val CHANNEL_EXEC = "exec"
        private const val CHANNEL_CONNECT_TIMEOUT = 15000
        private const val POLL_INTERVAL_MS = 20L
        private const val DEFAULT_COMMAND_TIMEOUT = 30000 // 30 seconds
        private const val UTF_8 = "UTF-8"
    }

    /**
     * Runs a shell command and waits for it to finish. Blocks the calling thread
     * and stops early if that thread is interrupted.
     *
     * Commands are not logged: they can contain passwords.
     *
     * @param command The command to execute
     * @param timeoutMs How long the command may take in total
     * @param stdin Sent to the command's standard input
     * @param onLine Called with each line of output as it arrives
     * @return The command's standard output
     * @throws SshException if it cannot run, times out or exits with an error
     */
    @Throws(SshException::class)
    fun executeCommand(
        command: String,
        timeoutMs: Long = DEFAULT_COMMAND_TIMEOUT.toLong(),
        stdin: InputStream = ByteArrayInputStream(ByteArray(0)),
        onLine: ((String) -> Unit)? = null
    ): String {
        val channel = try {
            sshClient.getSession().openChannel(CHANNEL_EXEC) as ChannelExec
        } catch (e: JSchException) {
            throw SshException("Lost the connection to the router: ${e.message}", e)
        }
        val errors = ByteArrayOutputStream()
        val output = StringBuilder()
        val pending = ByteArrayOutputStream()

        fun endLine() {
            val line = pending.toString(UTF_8).trimEnd('\r')
            pending.reset()
            output.append(line).append('\n')
            onLine?.invoke(line)
        }

        try {
            channel.setCommand(command)
            channel.setInputStream(stdin)
            channel.setErrStream(errors)
            val input = channel.inputStream
            channel.connect(CHANNEL_CONNECT_TIMEOUT)

            val deadline = System.nanoTime() + timeoutMs * 1_000_000
            val buffer = ByteArray(8192)
            while (true) {
                val closed = channel.isClosed
                while (input.available() > 0) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    for (i in 0 until count) {
                        if (buffer[i] == '\n'.code.toByte()) endLine() else pending.write(buffer[i].toInt())
                    }
                }
                if (closed) break
                if (System.nanoTime() > deadline) throw SshException("The router took too long to answer")
                Thread.sleep(POLL_INTERVAL_MS)
            }
            if (pending.size() > 0) endLine()
        } catch (e: JSchException) {
            throw SshException("Could not run a command on the router: ${e.message}", e)
        } catch (e: IOException) {
            throw SshException("Lost the connection to the router: ${e.message}", e)
        } finally {
            channel.disconnect()
        }

        when (channel.exitStatus) {
            0 -> return output.toString()
            -1 -> throw SshException("Lost the connection to the router")
            else -> {
                val reason = output.lines().lastOrNull { it.startsWith("[fail] ") && !it.startsWith("[fail] Stopped") }
                    ?.removePrefix("[fail] ")
                    ?: errors.toString(UTF_8).trim().ifEmpty { "The command failed (exit code ${channel.exitStatus})" }
                throw SshException(reason)
            }
        }
    }

    /**
     * Sets a UCI configuration value.
     *
     * SECURITY: All parameters are validated to prevent command injection.
     *
     * @param config The configuration section (e.g., "network")
     * @param section The configuration section name
     * @param option The option name
     * @param value The value to set
     * @return The command output
     * @throws SshException if operation fails
     * @throws SecurityException if input validation fails
     */
    @Throws(SshException::class, SecurityException::class)
    fun uciSet(config: String, section: String, option: String, value: String): String {
        // Validate UCI identifiers
        val safeConfig = InputValidator.validateUciIdentifier(config, "config")
        val safeSection = InputValidator.validateUciIdentifier(section, "section")
        val safeOption = InputValidator.validateUciIdentifier(option, "option")
        // Escape value for safe shell use
        val safeValue = InputValidator.escapeShellValue(value)

        val command = "uci set $safeConfig.$safeSection.$safeOption='$safeValue'"
        return executeCommand(command)
    }

    /**
     * Gets a UCI configuration value.
     *
     * SECURITY: All parameters are validated to prevent command injection.
     *
     * @param config The configuration section
     * @param section The configuration section name
     * @param option The option name
     * @return The configuration value
     * @throws SshException if operation fails
     * @throws SecurityException if input validation fails
     */
    @Throws(SshException::class, SecurityException::class)
    fun uciGet(config: String, section: String, option: String): String {
        val safeConfig = InputValidator.validateUciIdentifier(config, "config")
        val safeSection = InputValidator.validateUciIdentifier(section, "section")
        val safeOption = InputValidator.validateUciIdentifier(option, "option")

        val command = "uci get $safeConfig.$safeSection.$safeOption"
        return executeCommand(command).trim()
    }

    /**
     * Deletes a UCI configuration value.
     *
     * SECURITY: All parameters are validated to prevent command injection.
     *
     * @param config The configuration section
     * @param section The configuration section name
     * @param option The option name
     * @return The command output
     * @throws SshException if operation fails
     * @throws SecurityException if input validation fails
     */
    @Throws(SshException::class, SecurityException::class)
    fun uciDelete(config: String, section: String, option: String): String {
        val safeConfig = InputValidator.validateUciIdentifier(config, "config")
        val safeSection = InputValidator.validateUciIdentifier(section, "section")
        val safeOption = InputValidator.validateUciIdentifier(option, "option")

        val command = "uci delete $safeConfig.$safeSection.$safeOption"
        return executeCommand(command)
    }

    /**
     * Commits UCI changes.
     *
     * @return The command output
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun uciCommit(): String {
        val command = "uci commit"
        return executeCommand(command)
    }

    /**
     * Installs a package using opkg.
     *
     * SECURITY: Package name is validated to prevent command injection.
     *
     * @param packageName The package name to install
     * @return The command output
     * @throws SshException if operation fails
     * @throws SecurityException if package name is invalid
     */
    @Throws(SshException::class, SecurityException::class)
    fun opkgInstall(packageName: String): String {
        val safePackageName = InputValidator.validatePackageName(packageName)
        val command = "opkg install $safePackageName"
        return executeCommand(command, timeoutMs = 60000) // Longer timeout for package install
    }

    /**
     * Removes a package using opkg.
     *
     * SECURITY: Package name is validated to prevent command injection.
     *
     * @param packageName The package name to remove
     * @return The command output
     * @throws SshException if operation fails
     * @throws SecurityException if package name is invalid
     */
    @Throws(SshException::class, SecurityException::class)
    fun opkgRemove(packageName: String): String {
        val safePackageName = InputValidator.validatePackageName(packageName)
        val command = "opkg remove $safePackageName"
        return executeCommand(command)
    }

    /**
     * Updates package lists using opkg.
     *
     * @return The command output
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun opkgUpdate(): String {
        val command = "opkg update"
        return executeCommand(command, timeoutMs = 60000)
    }

    /**
     * Gets package information using opkg.
     *
     * SECURITY: Package name is validated to prevent command injection.
     *
     * @param packageName The package name to query
     * @return The package information
     * @throws SshException if operation fails
     * @throws SecurityException if package name is invalid
     */
    @Throws(SshException::class, SecurityException::class)
    fun opkgInfo(packageName: String): String {
        val safePackageName = InputValidator.validatePackageName(packageName)
        val command = "opkg info $safePackageName"
        return executeCommand(command)
    }

    /**
     * Lists installed packages using opkg.
     *
     * @return The list of installed packages
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun opkgList(): String {
        val command = "opkg list-installed"
        return executeCommand(command, timeoutMs = 60000)
    }

    /**
     * Executes a reboot command on the router.
     *
     * @return The command output
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun reboot(): String {
        val command = "reboot"
        return executeCommand(command)
    }

    /**
     * Gets system information using uname.
     *
     * @return System information
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun getSystemInfo(): String {
        val command = "uname -a"
        return executeCommand(command).trim()
    }

    /**
     * Gets disk usage information.
     *
     * @return Disk usage information
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun getDiskUsage(): String {
        val command = "df -h"
        return executeCommand(command)
    }

    /**
     * Gets system uptime.
     *
     * @return Uptime information
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun getUptime(): String {
        val command = "uptime"
        return executeCommand(command).trim()
    }
}
