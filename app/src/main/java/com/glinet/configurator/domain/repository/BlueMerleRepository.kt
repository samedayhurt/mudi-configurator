package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for Blue-Merle operations.
 */
interface BlueMerleRepository {
    fun downloadRelease(version: String): Flow<Result<String>>
    fun installPackage(packagePath: String): Flow<Result<Unit>>
    fun changeImei(imei: String): Flow<Result<Unit>>
    fun getInstalledVersion(): Flow<Result<String?>>
    fun isInstalled(): Flow<Result<Boolean>>
}
