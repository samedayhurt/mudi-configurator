package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for network configuration operations.
 */
interface NetworkRepository {
    fun connectToInternet(apn: String?): Flow<Result<Unit>>
    fun configureSsid(ssid: String, password: String): Flow<Result<Unit>>
    fun getNetworkStatus(): Flow<Result<Boolean>>
    fun getCurrentSsid(): Flow<Result<String>>
}
