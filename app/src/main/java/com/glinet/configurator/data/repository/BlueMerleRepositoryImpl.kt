package com.glinet.configurator.data.repository

import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.datasource.local.file.BlueMerleFileManager
import com.glinet.configurator.data.datasource.remote.github.GitHubDataSource
import com.glinet.configurator.domain.model.BlueMerleRelease
import com.glinet.configurator.domain.repository.BlueMerleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File

/**
 * Implementation of [BlueMerleRepository] that manages Blue-Merle operations.
 *
 * This repository handles Blue-Merle releases, downloads, and local file management,
 * providing a unified interface for all Blue-Merle related operations.
 *
 * @param gitHubDataSource The GitHub data source for fetching Blue-Merle releases
 * @param fileManager The file manager for handling local Blue-Merle files
 */
class BlueMerleRepositoryImpl(
    private val gitHubDataSource: GitHubDataSource,
    private val fileManager: BlueMerleFileManager
) : BlueMerleRepository {

    /**
     * Retrieves list of available Blue-Merle releases from GitHub.
     *
     * @return Flow of Result containing list of BlueMerleRelease objects
     */
    override fun getAvailableReleases(): Flow<Result<List<BlueMerleRelease>>> = flow {
        try {
            emit(Result.Loading)
            val releasesDto = gitHubDataSource.getBlueMerleReleases()
            val releases = releasesDto.map { dto ->
                BlueMerleRelease(
                    id = dto.id,
                    version = dto.version,
                    tagName = dto.tagName,
                    releaseDate = dto.releaseDate,
                    downloadUrl = dto.downloadUrl,
                    fileSize = dto.fileSize,
                    description = dto.description,
                    isPreRelease = dto.isPreRelease
                )
            }
            emit(Result.Success(releases))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Downloads a specific Blue-Merle release with progress tracking.
     *
     * @param downloadUrl The GitHub release URL to download
     * @param onProgress Callback function to report download progress (0-100)
     * @return Flow of Result containing the downloaded File or error
     */
    override fun downloadRelease(
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): Flow<Result<File>> = flow {
        try {
            emit(Result.Loading)
            val file = fileManager.downloadRelease(downloadUrl, onProgress)
            emit(Result.Success(file))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Extracts a Blue-Merle release archive.
     *
     * @param archiveFile The archive file to extract
     * @param outputDirectory The directory to extract to
     * @return Flow of Result indicating extraction success or failure
     */
    override fun extractRelease(archiveFile: File, outputDirectory: File): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            fileManager.extractRelease(archiveFile, outputDirectory)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Verifies the integrity of a downloaded Blue-Merle release.
     *
     * @param file The release file to verify
     * @param expectedChecksum The expected SHA256 checksum
     * @return Flow of Result indicating verification success or failure
     */
    override fun verifyReleaseIntegrity(file: File, expectedChecksum: String): Flow<Result<Boolean>> = flow {
        try {
            emit(Result.Loading)
            val isValid = fileManager.verifyChecksum(file, expectedChecksum)
            emit(Result.Success(isValid))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Clears the local Blue-Merle release cache.
     *
     * @return Flow of Result indicating cache clear success or failure
     */
    override fun clearReleaseCache(): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            fileManager.clearCache()
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Gets information about the latest Blue-Merle release.
     *
     * @return Flow of Result containing the latest BlueMerleRelease
     */
    override fun getLatestRelease(): Flow<Result<BlueMerleRelease>> = flow {
        try {
            emit(Result.Loading)
            val releaseDto = gitHubDataSource.getLatestBlueMerleRelease()
            val release = BlueMerleRelease(
                id = releaseDto.id,
                version = releaseDto.version,
                tagName = releaseDto.tagName,
                releaseDate = releaseDto.releaseDate,
                downloadUrl = releaseDto.downloadUrl,
                fileSize = releaseDto.fileSize,
                description = releaseDto.description,
                isPreRelease = releaseDto.isPreRelease
            )
            emit(Result.Success(release))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Lists all downloaded Blue-Merle releases in local cache.
     *
     * @return Flow of Result containing list of cached release Files
     */
    override fun getDownloadedReleases(): Flow<Result<List<File>>> = flow {
        try {
            emit(Result.Loading)
            val files = fileManager.getDownloadedReleases()
            emit(Result.Success(files))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }

    /**
     * Deletes a downloaded Blue-Merle release from local cache.
     *
     * @param releaseFile The release file to delete
     * @return Flow of Result indicating deletion success or failure
     */
    override fun deleteDownloadedRelease(releaseFile: File): Flow<Result<Unit>> = flow {
        try {
            emit(Result.Loading)
            fileManager.deleteRelease(releaseFile)
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            emit(Result.Error(e))
        }
    }
}
