package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for VPN configuration operations.
 */
interface VpnRepository {
    fun enableVpn(configPath: String): Flow<Result<Unit>>
    fun disableVpn(): Flow<Result<Unit>>
    fun configurePolicy(killSwitch: Boolean, splitTunnel: Boolean): Flow<Result<Unit>>
    fun getVpnStatus(): Flow<Result<Boolean>>
}
