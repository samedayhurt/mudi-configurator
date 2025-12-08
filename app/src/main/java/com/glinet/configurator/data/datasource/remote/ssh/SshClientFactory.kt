package com.glinet.configurator.data.datasource.remote.ssh

import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import timber.log.Timber
import javax.inject.Inject

/**
 * Factory class for creating SSH connections to GL-iNet routers.
 *
 * This factory wraps JSch and provides a convenient interface for
 * creating SSH connections with proper configuration.
 *
 * @property jsch The JSch instance for SSH operations
 */
class SshClientFactory @Inject constructor(
    private val jsch: JSch
) {
    companion object {
        private const val DEFAULT_PORT = 22
        private const val DEFAULT_TIMEOUT = 30000
    }

    /**
     * Creates an SSH session to the specified host.
     *
     * @param host The hostname or IP address of the router
     * @param username The SSH username (typically "root")
     * @param password The SSH password
     * @param port The SSH port (default: 22)
     * @return A configured JSch Session
     */
    fun createSession(
        host: String,
        username: String,
        password: String,
        port: Int = DEFAULT_PORT
    ): Session {
        Timber.d("Creating SSH session to $host:$port")

        val session = jsch.getSession(username, host, port)
        session.setPassword(password)

        // Disable strict host key checking for router connections
        val config = java.util.Properties()
        config["StrictHostKeyChecking"] = "no"
        session.setConfig(config)

        session.timeout = DEFAULT_TIMEOUT

        return session
    }

    /**
     * Creates an SSH session using key-based authentication.
     *
     * @param host The hostname or IP address of the router
     * @param username The SSH username
     * @param privateKeyPath Path to the private key file
     * @param passphrase Optional passphrase for the private key
     * @param port The SSH port (default: 22)
     * @return A configured JSch Session
     */
    fun createSessionWithKey(
        host: String,
        username: String,
        privateKeyPath: String,
        passphrase: String? = null,
        port: Int = DEFAULT_PORT
    ): Session {
        Timber.d("Creating SSH session with key authentication to $host:$port")

        if (passphrase != null) {
            jsch.addIdentity(privateKeyPath, passphrase)
        } else {
            jsch.addIdentity(privateKeyPath)
        }

        val session = jsch.getSession(username, host, port)

        val config = java.util.Properties()
        config["StrictHostKeyChecking"] = "no"
        session.setConfig(config)

        session.timeout = DEFAULT_TIMEOUT

        return session
    }
}
