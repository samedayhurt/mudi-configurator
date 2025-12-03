package com.glinet.configurator.data.datasource.remote.ssh

import com.glinet.configurator.domain.exception.AuthenticationException
import com.glinet.configurator.domain.exception.ConnectionException
import com.glinet.configurator.domain.exception.SshException
import com.jcraft.jsch.JSch
import com.jcraft.jsch.JSchException
import com.jcraft.jsch.Session
import timber.log.Timber
import java.io.File

/**
 * SSH client for GL-iNet router connections using JSch library.
 *
 * Supports both password and key-based authentication with configurable
 * connection timeouts and host key verification settings.
 *
 * @property host The router's IP address or hostname
 * @property port The SSH port (default: 22)
 * @property username The SSH username (default: root)
 * @property connectTimeout Connection timeout in milliseconds (default: 10000)
 */
class SshClient(
    private val host: String,
    private val port: Int = DEFAULT_SSH_PORT,
    private val username: String = DEFAULT_USERNAME,
    private val connectTimeout: Int = DEFAULT_CONNECT_TIMEOUT
) {
    private val jsch = JSch()
    private var session: Session? = null

    companion object {
        private const val DEFAULT_SSH_PORT = 22
        private const val DEFAULT_USERNAME = "root"
        private const val DEFAULT_CONNECT_TIMEOUT = 10000
        private const val TAG = "SshClient"
        private const val CHANNEL_TYPE_SHELL = "shell"
        private const val CHANNEL_TYPE_EXEC = "exec"
        private const val SESSION_CONFIG_STRICT_HOST_KEY_CHECKING = "StrictHostKeyChecking"
        private const val SESSION_CONFIG_STRICT_HOST_KEY_VALUE = "no"
        private const val SESSION_CONFIG_PREFERRED_AUTHENTICATIONS = "PreferredAuthentications"
    }

    /**
     * Connects to the router using password authentication.
     *
     * @param password The SSH password for the router
     * @throws AuthenticationException if authentication fails
     * @throws ConnectionException if connection cannot be established
     */
    @Throws(AuthenticationException::class, ConnectionException::class, SshException::class)
    fun connectWithPassword(password: String) {
        try {
            Timber.tag(TAG).d("Connecting to SSH server: $host:$port with password auth")

            session = jsch.getSession(username, host, port).apply {
                setPassword(password)
                setConfig(SESSION_CONFIG_STRICT_HOST_KEY_CHECKING, SESSION_CONFIG_STRICT_HOST_KEY_VALUE)
                setConfig(SESSION_CONFIG_PREFERRED_AUTHENTICATIONS, "password")
                setServerAliveInterval(60000) // Keep-alive every 60 seconds
                setServerAliveCountMax(3)
                connect(connectTimeout)
            }

            Timber.tag(TAG).d("SSH connection established successfully")
        } catch (e: JSchException) {
            when {
                e.message?.contains("Auth fail", ignoreCase = true) == true -> {
                    Timber.tag(TAG).e(e, "SSH authentication failed")
                    throw AuthenticationException("SSH authentication failed: ${e.message}", e)
                }
                e.message?.contains("timeout", ignoreCase = true) == true -> {
                    Timber.tag(TAG).e(e, "SSH connection timeout")
                    throw ConnectionException("SSH connection timeout: ${e.message}", e)
                }
                e.message?.contains("Connection refused", ignoreCase = true) == true -> {
                    Timber.tag(TAG).e(e, "SSH connection refused")
                    throw ConnectionException("SSH connection refused: ${e.message}", e)
                }
                else -> {
                    Timber.tag(TAG).e(e, "SSH connection error")
                    throw SshException("SSH connection error: ${e.message}", e)
                }
            }
        }
    }

    /**
     * Connects to the router using key-based authentication.
     *
     * @param privateKeyPath Path to the private key file
     * @param passphrase Optional passphrase for encrypted keys
     * @throws AuthenticationException if authentication fails
     * @throws ConnectionException if connection cannot be established
     */
    @Throws(AuthenticationException::class, ConnectionException::class, SshException::class)
    fun connectWithKey(privateKeyPath: String, passphrase: String? = null) {
        try {
            Timber.tag(TAG).d("Connecting to SSH server: $host:$port with key auth")

            val keyFile = File(privateKeyPath)
            if (!keyFile.exists()) {
                throw SshException("Private key file not found: $privateKeyPath")
            }

            if (passphrase != null) {
                jsch.addIdentity(privateKeyPath, passphrase)
            } else {
                jsch.addIdentity(privateKeyPath)
            }

            session = jsch.getSession(username, host, port).apply {
                setConfig(SESSION_CONFIG_STRICT_HOST_KEY_CHECKING, SESSION_CONFIG_STRICT_HOST_KEY_VALUE)
                setConfig(SESSION_CONFIG_PREFERRED_AUTHENTICATIONS, "publickey")
                setServerAliveInterval(60000)
                setServerAliveCountMax(3)
                connect(connectTimeout)
            }

            Timber.tag(TAG).d("SSH connection with key established successfully")
        } catch (e: JSchException) {
            when {
                e.message?.contains("Auth fail", ignoreCase = true) == true -> {
                    Timber.tag(TAG).e(e, "SSH key authentication failed")
                    throw AuthenticationException("SSH key authentication failed: ${e.message}", e)
                }
                e.message?.contains("timeout", ignoreCase = true) == true -> {
                    Timber.tag(TAG).e(e, "SSH connection timeout")
                    throw ConnectionException("SSH connection timeout: ${e.message}", e)
                }
                else -> {
                    Timber.tag(TAG).e(e, "SSH connection error")
                    throw SshException("SSH connection error: ${e.message}", e)
                }
            }
        }
    }

    /**
     * Checks if the SSH connection is active.
     *
     * @return true if connected, false otherwise
     */
    fun isConnected(): Boolean = session?.isConnected ?: false

    /**
     * Disconnects the SSH session.
     */
    fun disconnect() {
        try {
            if (isConnected()) {
                session?.disconnect()
                Timber.tag(TAG).d("SSH connection closed")
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error closing SSH connection")
        }
    }

    /**
     * Gets the active session object.
     *
     * @return The JSch Session object or null if not connected
     * @throws SshException if not connected
     */
    @Throws(SshException::class)
    fun getSession(): Session {
        return session ?: throw SshException("SSH session not connected. Call connect() first.")
    }

    /**
     * Verifies the SSH connection is active.
     *
     * @throws SshException if not connected
     */
    @Throws(SshException::class)
    private fun verifyConnection() {
        if (!isConnected()) {
            throw SshException("SSH session not connected")
        }
    }
}
