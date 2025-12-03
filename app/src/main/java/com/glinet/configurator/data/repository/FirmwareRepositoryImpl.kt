package com.glinet.configurator.data.repository

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.datasource.local.file.FirmwareFileManager
import com.glinet.configurator.data.datasource.remote.http.FirmwareHttpDataSource
import com.glinet.configurator.domain.model.Firmware
import com.glinet.configurator.domain.repository.FirmwareRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File

/**
 * Implementation of [FirmwareRepository] that manages firmware operations.
 *
 * This repository handles firmware downloads, updates, and local file management,
 * providing a unified interface for firmware-related operations.
 *
 * @param httpDataSource The remote HTTP data source for firmware information
 * @param fileManager The file manager for handling local firmware files
 */
class FirmwareRepositoryImpl(
    private val httpDataSource: FirmwareHttpDataSource,
    private val fileManager: FirmwareFileManager
) : FirmwareRepository {

    /**
     * Retrieves available firmware versions from the remote source.
     *
     * @return Flow of Result containing list of available Firmware versions
     */
    override fun getAvailableFirmwares(): Flow<Result<List<Firmware>>> = flow {
        try {
            emit(Result.Loading)
            val firmwaresDto = httpDataSource.getAvailableFirmwares()
            val firmwares = firmwaresDto.map { dto ->
                Firmware(
                    version = dto.version,
                    releaseDate = dto.releaseDate,
                    fileSize = dto.fileSize,
                    downloadUrl = dto.downloadUrl,
                    md5Checksum = dto.md5Checksum,
                    changelog = dto.changelog
                )
            }
            emit(Result.Success(firmwares))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Downloads firmware file with progress tracking.
     *
     * @param downloadUrl The URL to download the firmware from
     * @param onProgress Callback function to report download progress (0-100)
     * @return Flow of Result containing the downloaded File or error
     */
    override fun downloadFirmware(
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): Flow<Result<File>> = flow {
        try {
            emit(Result.Loading)
            val file = fileManager.downloadFirmware(downloadUrl, onProgress)
            emit(Result.Success(file))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Verifies the integrity of a firmware file using MD5 checksum.
     *
     * @param file The firmware file to verify
     * @param expectedMd5 The expected MD5 checksum
     * @return Flow of Result indicating verification success or failure
     */
    override fun verifyFirmwareIntegrity(file: File, expectedMd5: String): Flow<Result<Boolean>> = flow {
        try {
            emit(Result.Loading)
            val isValid = fileManager.verifyChecksum(file, expectedMd5)
            emit(Result.Success(isValid))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Uploads firmware file to router for installation.
     *
     * @param file The firmware file to upload
     * @param onProgress Callback function to report upload progress (0-100)
     * @return Flow of Result indicating upload success or failure
     */
    override fun uploadFirmware(
        file: File,
        onProgress: (Int) -> Unit
    ): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            httpDataSource.uploadFirmware(file, onProgress)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Clears the local firmware cache.
     *
     * @return Flow of Result indicating cache clear success or failure
     */
    override fun clearFirmwareCache(): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            fileManager.clearCache()
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }
}
