package com.glinet.configurator.data.datasource.remote.ssh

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
     * @param config The configuration section (e.g., "network")
     * @param section The configuration section name
     * @param option The option name
     * @param value The value to set
     * @return The command output
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun uciSet(config: String, section: String, option: String, value: String): String {
        val command = "uci set $config.$section.$option='$value'"
        return executeCommand(command)
    }

    /**
     * Gets a UCI configuration value.
     *
     * @param config The configuration section
     * @param section The configuration section name
     * @param option The option name
     * @return The configuration value
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun uciGet(config: String, section: String, option: String): String {
        val command = "uci get $config.$section.$option"
        return executeCommand(command).trim()
    }

    /**
     * Deletes a UCI configuration value.
     *
     * @param config The configuration section
     * @param section The configuration section name
     * @param option The option name
     * @return The command output
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun uciDelete(config: String, section: String, option: String): String {
        val command = "uci delete $config.$section.$option"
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
     * @param packageName The package name to install
     * @return The command output
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun opkgInstall(packageName: String): String {
        val command = "opkg install $packageName"
        return executeCommand(command, timeout = 60000) // Longer timeout for package install
    }

    /**
     * Removes a package using opkg.
     *
     * @param packageName The package name to remove
     * @return The command output
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun opkgRemove(packageName: String): String {
        val command = "opkg remove $packageName"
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
        return executeCommand(command, timeout = 60000)
    }

    /**
     * Gets package information using opkg.
     *
     * @param packageName The package name to query
     * @return The package information
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun opkgInfo(packageName: String): String {
        val command = "opkg info $packageName"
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
        return executeCommand(command, timeout = 60000)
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
     */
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
            ""
        }
    }
}
