package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.domain.model.Router
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for router operations.
 */
interface RouterRepository {
    fun getRouterInfo(): Flow<Result<Router>>
    fun rebootRouter(): Flow<Result<Unit>>
    fun factoryReset(): Flow<Result<Unit>>
}
