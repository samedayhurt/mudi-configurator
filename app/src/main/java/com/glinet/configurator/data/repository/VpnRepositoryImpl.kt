package com.glinet.configurator.data.repository

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.datasource.local.file.VpnConfigFileManager
import com.glinet.configurator.data.datasource.remote.http.VpnHttpDataSource
import com.glinet.configurator.domain.model.VpnConfig
import com.glinet.configurator.domain.repository.VpnRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File

/**
 * Implementation of [VpnRepository] that manages VPN configuration.
 *
 * This repository handles VPN connections, configuration management,
 * and local VPN profile storage.
 *
 * @param httpDataSource The remote HTTP data source for VPN operations
 * @param fileManager The file manager for handling local VPN configurations
 */
class VpnRepositoryImpl(
    private val httpDataSource: VpnHttpDataSource,
    private val fileManager: VpnConfigFileManager
) : VpnRepository {

    /**
     * Retrieves list of configured VPN connections.
     *
     * @return Flow of Result containing list of VpnConfigs
     */
    override fun getVpnConfigurations(): Flow<Result<List<VpnConfig>>> = flow {
        try {
            emit(Result.Loading)
            val configsDto = httpDataSource.getVpnConfigurations()
            val configs = configsDto.map { dto ->
                VpnConfig(
                    id = dto.id,
                    name = dto.name,
                    protocol = dto.protocol,
                    serverAddress = dto.serverAddress,
                    username = dto.username,
                    password = dto.password,
                    isConnected = dto.isConnected
                )
            }
            emit(Result.Success(configs))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Adds a new VPN configuration.
     *
     * @param config The VPN configuration to add
     * @return Flow of Result indicating add success or failure
     */
    override fun addVpnConfiguration(config: VpnConfig): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            val savedFile = fileManager.saveVpnConfig(config)
            httpDataSource.addVpnConfiguration(config)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Updates an existing VPN configuration.
     *
     * @param config The VPN configuration to update
     * @return Flow of Result indicating update success or failure
     */
    override fun updateVpnConfiguration(config: VpnConfig): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            fileManager.updateVpnConfig(config)
            httpDataSource.updateVpnConfiguration(config)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Deletes a VPN configuration.
     *
     * @param configId The ID of the configuration to delete
     * @return Flow of Result indicating delete success or failure
     */
    override fun deleteVpnConfiguration(configId: String): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            fileManager.deleteVpnConfig(configId)
            httpDataSource.deleteVpnConfiguration(configId)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Connects to a VPN configuration.
     *
     * @param configId The ID of the configuration to connect to
     * @return Flow of Result indicating connection success or failure
     */
    override fun connectVpn(configId: String): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.connectVpn(configId)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Disconnects from the current VPN connection.
     *
     * @return Flow of Result indicating disconnection success or failure
     */
    override fun disconnectVpn(): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.disconnectVpn()
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Imports a VPN configuration from a file.
     *
     * @param configFile The configuration file to import
     * @return Flow of Result indicating import success or failure
     */
    override fun importVpnConfig(configFile: File): Flow<Result<VpnConfig>> = flow {
        try {
            emit(Result.Loading)
            val config = fileManager.parseVpnConfig(configFile)
            emit(Result.Success(config))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Exports a VPN configuration to a file.
     *
     * @param configId The ID of the configuration to export
     * @param outputFile The file to export to
     * @return Flow of Result indicating export success or failure
     */
    override fun exportVpnConfig(configId: String, outputFile: File): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            fileManager.exportVpnConfig(configId, outputFile)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Retrieves VPN connection status.
     *
     * @return Flow of Result containing VPN status information
     */
    override fun getVpnStatus(): Flow<Result<String>> = flow {
        try {
            emit(Result.Loading)
            val status = httpDataSource.getVpnStatus()
            emit(Result.Success(status))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }
}
