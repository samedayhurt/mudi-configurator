package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for DNS configuration operations.
 */
interface DnsRepository {
    fun configureDns(primaryDns: String, secondaryDns: String?): Flow<Result<Unit>>
    fun getDnsServers(): Flow<Result<List<String>>>
    fun resetToDefault(): Flow<Result<Unit>>
}
