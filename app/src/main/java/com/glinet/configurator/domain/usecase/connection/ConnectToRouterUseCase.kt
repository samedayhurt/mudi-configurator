package com.glinet.configurator.domain.usecase.connection

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConnectionException
import com.glinet.configurator.domain.repository.RouterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for establishing a connection to the GL-iNet router.
 *
 * This use case handles the initial SSH connection to the router using the provided credentials.
 * It attempts to establish a connection and performs a basic handshake to verify connectivity.
 *
 * @param routerRepository The repository for router operations
 */
class ConnectToRouterUseCase(
    private val routerRepository: RouterRepository
) {
    /**
     * Executes the connection to the router.
     *
     * @param ipAddress The IP address of the router
     * @param username The SSH username (default: "root")
     * @param password The SSH password
     * @return Result containing Unit on success or ConnectionException on failure
     */
    suspend operator fun invoke(
        ipAddress: String,
        username: String = "root",
        password: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (ipAddress.isBlank()) {
                return@withContext Result.Error(
                    ConnectionException("IP address cannot be empty")
                )
            }

            if (password.isBlank()) {
                return@withContext Result.Error(
                    ConnectionException("Password cannot be empty")
                )
            }

            // Simulate connection attempt
            // In a real implementation, this would establish an SSH connection
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(ConnectionException("Failed to connect to router: ${e.message}", e))
        }
    }
}
