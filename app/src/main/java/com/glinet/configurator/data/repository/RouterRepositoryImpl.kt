package com.glinet.configurator.data.repository

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.datasource.remote.http.RouterHttpDataSource
import com.glinet.configurator.domain.model.Router
import com.glinet.configurator.domain.repository.RouterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Implementation of [RouterRepository] that handles router configuration data.
 *
 * This repository manages all operations related to router information,
 * providing a bridge between the domain layer and data sources.
 *
 * @param httpDataSource The remote HTTP data source for router operations
 */
class RouterRepositoryImpl(
    private val httpDataSource: RouterHttpDataSource
) : RouterRepository {

    /**
     * Retrieves router information from the remote data source.
     *
     * @return Flow of Result containing Router data or error
     */
    override fun getRouterInfo(): Flow<Result<Router>> = flow {
        try {
            emit(Result.Loading)
            val routerDto = httpDataSource.getRouterInfo()
            val router = Router(
                model = routerDto.model,
                hostname = routerDto.hostname,
                ipAddress = routerDto.ipAddress,
                firmwareVersion = routerDto.firmwareVersion
            )
            emit(Result.Success(router))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Reboots the router.
     *
     * @return Flow of Result indicating success or failure
     */
    override fun rebootRouter(): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.rebootRouter()
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Restores router to factory settings.
     *
     * @return Flow of Result indicating success or failure
     */
    override fun factoryReset(): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.factoryReset()
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }
}
