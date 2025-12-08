package com.glinet.configurator.domain.repository

import com.glinet.configurator.core.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for firmware operations.
 */
interface FirmwareRepository {
    fun downloadFirmware(url: String, onProgress: (Int) -> Unit): Flow<Result<String>>
    fun uploadFirmware(localPath: String): Flow<Result<Unit>>
    fun installFirmware(remotePath: String): Flow<Result<Unit>>
    fun getCurrentVersion(): Flow<Result<String>>
    fun verifyChecksum(filePath: String, expectedChecksum: String): Flow<Result<Boolean>>
}
