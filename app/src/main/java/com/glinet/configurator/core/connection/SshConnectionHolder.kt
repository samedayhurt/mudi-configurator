package com.glinet.configurator.core.connection

import com.glinet.configurator.data.datasource.remote.ssh.SshClient
import com.glinet.configurator.data.datasource.remote.ssh.SshCommandExecutor
import com.glinet.configurator.data.datasource.remote.ssh.SshFileTransfer
import com.glinet.configurator.domain.exception.SshException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the active SSH connection to the router.
 * This singleton allows sharing the SSH connection between screens.
 */
@Singleton
class SshConnectionHolder @Inject constructor() {

    private var sshClient: SshClient? = null
    private var commandExecutor: SshCommandExecutor? = null
    private var fileTransfer: SshFileTransfer? = null

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private var _host: String = ""
    private var _password: String = ""
    private var _port: Int = 22

    val host: String get() = _host
    val targetHost: String get() = _host

    /**
     * Connection states
     */
    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        data class Connected(val host: String) : ConnectionState()
        data class Reconnecting(val host: String, val attempt: Int, val maxAttempts: Int) : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    /**
     * Establishes SSH connection with password authentication
     */
    @Throws(SshException::class)
    suspend fun connect(host: String, password: String, port: Int = 22) {
        _connectionState.value = ConnectionState.Connecting
        _host = host
        _password = password
        _port = port

        try {
            // Disconnect existing connection if any
            disconnect()

            // Create new SSH client
            val client = SshClient(host = host, port = port)
            client.connectWithPassword(password)

            sshClient = client
            commandExecutor = SshCommandExecutor(client)
            fileTransfer = SshFileTransfer(client)

            _connectionState.value = ConnectionState.Connected(host)
        } catch (e: Exception) {
            _connectionState.value = ConnectionState.Error(e.message ?: "Connection failed")
            throw e
        }
    }

    /**
     * Check if connected
     */
    fun isConnected(): Boolean {
        return sshClient?.isConnected() == true
    }

    /**
     * Verify connection is still active, reconnect if needed
     */
    @Throws(SshException::class)
    suspend fun ensureConnected() {
        if (!isConnected() && _host.isNotEmpty() && _password.isNotEmpty()) {
            connect(_host, _password, _port)
        }
        if (!isConnected()) {
            throw SshException("Not connected to router")
        }
    }

    /**
     * Get the command executor for running commands
     */
    @Throws(SshException::class)
    fun getCommandExecutor(): SshCommandExecutor {
        return commandExecutor ?: throw SshException("Not connected. Call connect() first.")
    }

    /**
     * Get the file transfer for uploading/downloading files
     */
    @Throws(SshException::class)
    fun getFileTransfer(): SshFileTransfer {
        return fileTransfer ?: throw SshException("Not connected. Call connect() first.")
    }

    /**
     * Execute a command and return output
     */
    @Throws(SshException::class)
    fun executeCommand(
        command: String,
        timeoutMs: Long = 60_000,
        onLine: ((String) -> Unit)? = null
    ): String = getCommandExecutor().executeCommand(command, timeoutMs, onLine = onLine)

    /**
     * Writes a file on the router. Goes through "cat" because OpenWrt's SSH
     * server has no SFTP support unless an extra package is installed.
     *
     * @param remotePath destination; must not contain quotes
     */
    @Throws(SshException::class)
    fun upload(remotePath: String, content: InputStream, timeoutMs: Long = 60_000) {
        content.use { getCommandExecutor().executeCommand("cat > '$remotePath'", timeoutMs, stdin = it) }
    }

    /**
     * Disconnect from the router
     */
    fun disconnect() {
        try {
            sshClient?.disconnect()
        } catch (e: Exception) {
            // Ignore disconnect errors
        }
        sshClient = null
        commandExecutor = null
        fileTransfer = null
        _connectionState.value = ConnectionState.Disconnected
    }

    /**
     * Attempts to reconnect to the router with retry logic
     *
     * @param maxAttempts Maximum number of reconnection attempts
     * @param delayMs Delay between attempts in milliseconds
     * @return true if reconnection successful, false otherwise
     */
    suspend fun attemptReconnection(maxAttempts: Int = 20, delayMs: Long = 3000): Boolean {
        if (_host.isEmpty() || _password.isEmpty()) {
            _connectionState.value = ConnectionState.Error("No previous connection credentials")
            return false
        }

        for (attempt in 1..maxAttempts) {
            _connectionState.value = ConnectionState.Reconnecting(_host, attempt, maxAttempts)

            try {
                // Attempt to reconnect with stored credentials
                connect(_host, _password, _port)
                return true
            } catch (e: Exception) {
                // Connection failed, wait before retry unless it's the last attempt
                if (attempt < maxAttempts) {
                    delay(delayMs)
                }
            }
        }

        _connectionState.value = ConnectionState.Error("Reconnection failed after $maxAttempts attempts")
        return false
    }

    /**
     * Check if connection is currently in reconnecting state
     */
    fun isReconnecting(): Boolean {
        return _connectionState.value is ConnectionState.Reconnecting
    }

    /**
     * Update the target host for reconnection (used when SSID changes)
     */
    fun updateTargetHost(newHost: String) {
        _host = newHost
    }
}
