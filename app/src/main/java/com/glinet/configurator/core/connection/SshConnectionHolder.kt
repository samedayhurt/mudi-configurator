package com.glinet.configurator.core.connection

import com.glinet.configurator.data.datasource.remote.ssh.SshClient
import com.glinet.configurator.data.datasource.remote.ssh.SshCommandExecutor
import com.glinet.configurator.data.datasource.remote.ssh.SshFileTransfer
import com.glinet.configurator.domain.exception.SshException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    val host: String get() = _host

    /**
     * Connection states
     */
    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        data class Connected(val host: String) : ConnectionState()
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
            connect(_host, _password)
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
    fun executeCommand(command: String): String {
        val executor = getCommandExecutor()
        return executor.executeCommand(command)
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
}
