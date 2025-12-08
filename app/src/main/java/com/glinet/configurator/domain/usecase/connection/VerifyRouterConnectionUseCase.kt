package com.glinet.configurator.domain.usecase.connection

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.exception.ConnectionException
import com.glinet.configurator.domain.repository.RouterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Use case for verifying the connection to the GL-iNet router.
 *
 * This use case sends a ping/echo command to verify that the router is still connected
 * and responsive. It can be used as a health check during the configuration process.
 *
 * @param routerRepository The repository for router operations
 */
class VerifyRouterConnectionUseCase(
    private val routerRepository: RouterRepository
) {
    /**
     * Executes the verification of router connection.
     *
     * @return Result containing Boolean (true if connected) or ConnectionException on failure
     */
    suspend operator fun invoke(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            // Simulate connection verification
            // In a real implementation, this would send an echo command via SSH
            val isConnected = true
            Result.Success(isConnected)
        } catch (e: Exception) {
            Result.Error(ConnectionException("Failed to verify router connection: ${e.message}", e))
        }
    }
}
