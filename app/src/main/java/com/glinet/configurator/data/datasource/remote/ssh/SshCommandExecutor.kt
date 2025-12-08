package com.glinet.configurator.data.datasource.remote.ssh

import com.glinet.configurator.core.security.InputValidator
import com.glinet.configurator.domain.exception.SshException
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSchException
import timber.log.Timber
import java.io.BufferedReader
import java.io.InputStreamReader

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
        private const val TAG = "SshCommandExecutor"
        private const val DEFAULT_COMMAND_TIMEOUT = 30000 // 30 seconds
        private const val UTF_8 = "UTF-8"
    }

    /**
     * Executes a shell command via SSH.
     *
     * @param command The command to execute
     * @param timeoutMs Command execution timeout in milliseconds
     * @return The command output as a string
     * @throws SshException if execution fails
     */
    @Throws(SshException::class)
    fun executeCommand(
        command: String,
        timeoutMs: Long = DEFAULT_COMMAND_TIMEOUT.toLong()
    ): String {
        return try {
            Timber.tag(TAG).d("Executing command: $command")

            val session = sshClient.getSession()
            val channel = session.openChannel(CHANNEL_EXEC) as ChannelExec

            channel.apply {
                setCommand(command)
                setInputStream(null)
                connect(timeoutMs.toInt())
            }

            val output = readChannelOutput(channel)
            Timber.tag(TAG).d("Command executed successfully")

            // Disconnect channel
            channel.disconnect()

            output
        } catch (e: JSchException) {
            Timber.tag(TAG).e(e, "Failed to execute command: $command")
            throw SshException("Failed to execute command: ${e.message}", e)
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

    /**
     * Reads the output from an SSH channel.
     *
     * @param channel The SSH channel
     * @return The channel output as a string
     * @throws SshException if reading fails
     */
    @Throws(SshException::class)
    private fun readChannelOutput(channel: ChannelExec): String {
        return try {
            val reader = BufferedReader(InputStreamReader(channel.inputStream, UTF_8))
            val output = StringBuilder()
            var line: String?

            while (reader.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }

            reader.close()
            output.toString()
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error reading channel output")
            throw SshException("Failed to read command output: ${e.message}", e)
        }
    }
}
