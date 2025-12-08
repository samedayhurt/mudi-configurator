package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for MAC address and hostname operations.
 */
interface MacRepository {
    fun changeMacAddress(networkInterface: String, macAddress: String): Flow<Result<Unit>>
    fun changeWirelessMac(macAddress: String): Flow<Result<Unit>>
    fun changeHostname(hostname: String): Flow<Result<Unit>>
    fun getCurrentMacAddress(networkInterface: String): Flow<Result<String>>
    fun getCurrentHostname(): Flow<Result<String>>
    fun generateRandomMac(): String
}
