package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for firewall configuration operations.
 */
interface FirewallRepository {
    fun configureRules(blockInbound: Boolean, allowEstablished: Boolean): Flow<Result<Unit>>
    fun disableIpv6(): Flow<Result<Unit>>
    fun enableIpv6(): Flow<Result<Unit>>
    fun installLuci(): Flow<Result<Unit>>
    fun getFirewallStatus(): Flow<Result<Boolean>>
}
