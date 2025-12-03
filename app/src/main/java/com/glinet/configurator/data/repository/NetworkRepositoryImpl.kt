package com.glinet.configurator.data.repository

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.datasource.remote.http.NetworkHttpDataSource
import com.glinet.configurator.domain.model.NetworkInterface
import com.glinet.configurator.domain.repository.NetworkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Implementation of [NetworkRepository] that manages network configuration.
 *
 * This repository provides operations for managing network interfaces,
 * connectivity settings, and network statistics.
 *
 * @param httpDataSource The remote HTTP data source for network operations
 */
class NetworkRepositoryImpl(
    private val httpDataSource: NetworkHttpDataSource
) : NetworkRepository {

    /**
     * Retrieves list of network interfaces.
     *
     * @return Flow of Result containing list of NetworkInterfaces
     */
    override fun getNetworkInterfaces(): Flow<Result<List<NetworkInterface>>> = flow {
        try {
            emit(Result.Loading)
            val interfacesDto = httpDataSource.getNetworkInterfaces()
            val interfaces = interfacesDto.map { dto ->
                NetworkInterface(
                    name = dto.name,
                    ipAddress = dto.ipAddress,
                    netmask = dto.netmask,
                    gateway = dto.gateway,
                    dns = dto.dns,
                    macAddress = dto.macAddress,
                    isEnabled = dto.isEnabled
                )
            }
            emit(Result.Success(interfaces))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Configures a network interface with new settings.
     *
     * @param interfaceName The name of the network interface to configure
     * @param ipAddress The new IP address
     * @param netmask The subnet mask
     * @param gateway The default gateway
     * @return Flow of Result indicating configuration success or failure
     */
    override fun configureInterface(
        interfaceName: String,
        ipAddress: String,
        netmask: String,
        gateway: String
    ): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.configureInterface(interfaceName, ipAddress, netmask, gateway)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Enables or disables a network interface.
     *
     * @param interfaceName The name of the network interface
     * @param enabled True to enable, false to disable
     * @return Flow of Result indicating operation success or failure
     */
    override fun setInterfaceEnabled(interfaceName: String, enabled: Boolean): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.setInterfaceEnabled(interfaceName, enabled)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Retrieves network connectivity status.
     *
     * @return Flow of Result containing network status information
     */
    override fun getNetworkStatus(): Flow<Result<String>> = flow {
        try {
            emit(Result.Loading)
            val status = httpDataSource.getNetworkStatus()
            emit(Result.Success(status))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Performs a network diagnostic ping.
     *
     * @param host The host to ping
     * @return Flow of Result containing ping result as string
     */
    override fun pingHost(host: String): Flow<Result<String>> = flow {
        try {
            emit(Result.Loading)
            val result = httpDataSource.pingHost(host)
            emit(Result.Success(result))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }
}
