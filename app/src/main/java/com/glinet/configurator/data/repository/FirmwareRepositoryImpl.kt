package com.glinet.configurator.data.repository

import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.core.result.Result
import com.glinet.configurator.data.datasource.local.file.FirmwareFileManager
import com.glinet.configurator.data.datasource.remote.ssh.SshFileTransfer
import com.glinet.configurator.domain.exception.FirmwareException
import com.glinet.configurator.domain.model.FirmwareInfo
import com.glinet.configurator.domain.model.GliNetFirmware
import com.glinet.configurator.domain.model.RouterFirmwareState
import com.glinet.configurator.domain.model.RouterModel
import com.glinet.configurator.domain.repository.FirmwareRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of FirmwareRepository that handles firmware operations
 * including download, upload, installation, and version checking.
 */
@Singleton
class FirmwareRepositoryImpl @Inject constructor(
    private val firmwareFileManager: FirmwareFileManager,
    private val sshFileTransfer: SshFileTransfer,
    private val sshConnectionHolder: SshConnectionHolder
) : FirmwareRepository {

    companion object {
        private const val TAG = "FirmwareRepository"
        private const val REMOTE_FIRMWARE_PATH = "/tmp/firmware.bin"
    }

    /**
     * Downloads firmware from the specified URL with progress tracking.
     *
     * @param url The firmware download URL
     * @param onProgress Callback for download progress (0-100)
     * @return Flow emitting the local file path on success
     */
    override fun downloadFirmware(url: String, onProgress: (Int) -> Unit): Flow<Result<String>> = flow {
        emit(Result.Loading)
        try {
            Timber.tag(TAG).d("Starting firmware download from: $url")

            val file = firmwareFileManager.downloadFirmware(url, onProgress)

            Timber.tag(TAG).d("Firmware downloaded to: ${file.absolutePath}")
            emit(Result.Success(file.absolutePath))
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Firmware download failed")
            emit(Result.Error(FirmwareException("Download failed: ${e.message}", e)))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Uploads firmware from local storage to the router via SFTP.
     *
     * @param localPath Path to the local firmware file
     * @return Flow emitting Unit on success
     */
    override fun uploadFirmware(localPath: String): Flow<Result<Unit>> = flow {
        emit(Result.Loading)
        try {
            Timber.tag(TAG).d("Uploading firmware from: $localPath")

            sshFileTransfer.uploadFirmware(localPath, object : SshFileTransfer.TransferProgressCallback {
                override fun onProgress(transferred: Long, total: Long) {
                    val progress = (transferred * 100 / total).toInt()
                    Timber.tag(TAG).d("Upload progress: $progress%")
                }
            })

            Timber.tag(TAG).d("Firmware uploaded successfully to router")
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Firmware upload failed")
            emit(Result.Error(FirmwareException("Upload failed: ${e.message}", e)))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Installs firmware on the router using sysupgrade command.
     *
     * @param remotePath Path to the firmware file on the router
     * @return Flow emitting Unit on success
     */
    override fun installFirmware(remotePath: String): Flow<Result<Unit>> = flow {
        emit(Result.Loading)
        try {
            Timber.tag(TAG).d("Installing firmware from: $remotePath")

            // The sysupgrade command will reboot the router
            // Use -n for clean install (don't keep configuration)
            val command = "sysupgrade -n $remotePath"
            sshConnectionHolder.executeCommand(command)

            Timber.tag(TAG).d("Firmware installation initiated")
            emit(Result.Success(Unit))
        } catch (e: Exception) {
            // Note: The SSH connection may be lost during sysupgrade as the router reboots
            // This is expected behavior
            if (e.message?.contains("connection") == true ||
                e.message?.contains("reset") == true ||
                e.message?.contains("closed") == true) {
                Timber.tag(TAG).d("Connection closed during sysupgrade - this is expected")
                emit(Result.Success(Unit))
            } else {
                Timber.tag(TAG).e(e, "Firmware installation failed")
                emit(Result.Error(FirmwareException("Installation failed: ${e.message}", e)))
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Gets the current firmware version from the router.
     *
     * @return Flow emitting the firmware version string
     */
    override fun getCurrentVersion(): Flow<Result<String>> = flow {
        emit(Result.Loading)
        try {
            val output = sshConnectionHolder.executeCommand("cat /etc/glversion 2>/dev/null || cat /etc/openwrt_release | grep DISTRIB_RELEASE | cut -d\"'\" -f2")
            val version = output.trim().lines().firstOrNull { it.isNotBlank() } ?: "unknown"

            Timber.tag(TAG).d("Current firmware version: $version")
            emit(Result.Success(version))
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to get firmware version")
            emit(Result.Error(FirmwareException("Failed to get version: ${e.message}", e)))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Verifies the SHA-256 checksum of a firmware file.
     *
     * @param filePath Path to the firmware file
     * @param expectedChecksum Expected SHA-256 checksum
     * @return Flow emitting true if checksum matches
     */
    override fun verifyChecksum(filePath: String, expectedChecksum: String): Flow<Result<Boolean>> = flow {
        emit(Result.Loading)
        try {
            val file = java.io.File(filePath)
            val isValid = firmwareFileManager.verifyChecksum(file, expectedChecksum)

            Timber.tag(TAG).d("Checksum verification: ${if (isValid) "passed" else "failed"}")
            emit(Result.Success(isValid))
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Checksum verification failed")
            emit(Result.Error(FirmwareException("Checksum verification failed: ${e.message}", e)))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Detects the router model by querying UCI board name.
     *
     * @return The detected RouterModel or UNKNOWN
     */
    suspend fun detectRouterModel(): RouterModel = withContext(Dispatchers.IO) {
        try {
            val output = sshConnectionHolder.executeCommand("uci get system.@system[0].hostname 2>/dev/null; cat /etc/board.json | grep -o '\"id\": \"[^\"]*\"' | head -1 | cut -d'\"' -f4")
            val lines = output.trim().lines()

            // Try to detect from board.json id
            for (line in lines) {
                val normalizedLine = line.lowercase().trim()
                for ((boardName, model) in GliNetFirmware.modelBoardNames) {
                    if (normalizedLine.contains(boardName)) {
                        Timber.tag(TAG).d("Detected router model: $model")
                        return@withContext model
                    }
                }
            }

            // Fallback: try to detect from hostname or other sources
            val hostnameCheck = sshConnectionHolder.executeCommand("cat /etc/openwrt_release | grep DISTRIB_TARGET")
            val target = hostnameCheck.lowercase()

            when {
                target.contains("mt7621") -> RouterModel.MT1300
                target.contains("mt7620") -> RouterModel.MT300N_V2
                target.contains("ipq40xx") -> RouterModel.B1300
                target.contains("ipq807x") || target.contains("ipq60xx") -> RouterModel.AX1800
                target.contains("ar71xx") && target.contains("750") -> RouterModel.AR750
                target.contains("ar71xx") && target.contains("150") -> RouterModel.AR150
                else -> RouterModel.UNKNOWN
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to detect router model")
            RouterModel.UNKNOWN
        }
    }

    /**
     * Gets the current firmware state including version and available updates.
     *
     * @return RouterFirmwareState with current version and update info
     */
    suspend fun getFirmwareState(): RouterFirmwareState = withContext(Dispatchers.IO) {
        try {
            val model = detectRouterModel()
            val versionOutput = sshConnectionHolder.executeCommand("cat /etc/glversion 2>/dev/null || echo 'unknown'")
            val currentVersion = versionOutput.trim()

            val modelName = GliNetFirmware.modelDisplayNames[model] ?: model.name

            RouterFirmwareState(
                currentVersion = currentVersion,
                model = model,
                modelName = modelName
            )
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to get firmware state")
            RouterFirmwareState(
                currentVersion = "unknown",
                model = RouterModel.UNKNOWN
            )
        }
    }

    /**
     * Installs firmware with configuration preservation option.
     *
     * @param remotePath Path to firmware on router
     * @param keepConfig Whether to keep current configuration
     * @return Flow emitting Unit on success
     */
    fun installFirmwareWithOptions(remotePath: String, keepConfig: Boolean): Flow<Result<Unit>> = flow {
        emit(Result.Loading)
        try {
            Timber.tag(TAG).d("Installing firmware (keepConfig=$keepConfig)")

            val flags = if (keepConfig) "" else "-n"
            val command = "sysupgrade $flags $remotePath"

            sshConnectionHolder.executeCommand(command)

            emit(Result.Success(Unit))
        } catch (e: Exception) {
            // Connection loss during sysupgrade is expected
            if (e.message?.contains("connection") == true ||
                e.message?.contains("reset") == true) {
                Timber.tag(TAG).d("Connection closed during sysupgrade - expected")
                emit(Result.Success(Unit))
            } else {
                Timber.tag(TAG).e(e, "Firmware installation failed")
                emit(Result.Error(FirmwareException("Installation failed: ${e.message}", e)))
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Checks available free space in /tmp for firmware upload.
     *
     * @return Available space in bytes, or -1 on error
     */
    suspend fun checkAvailableSpace(): Long = withContext(Dispatchers.IO) {
        try {
            val output = sshConnectionHolder.executeCommand("df /tmp | tail -1 | awk '{print \$4}'")
            val availableKb = output.trim().toLongOrNull() ?: -1
            availableKb * 1024 // Convert KB to bytes
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to check available space")
            -1L
        }
    }

    /**
     * Cleans up firmware files from /tmp directory.
     */
    suspend fun cleanupFirmwareFiles() = withContext(Dispatchers.IO) {
        try {
            sshConnectionHolder.executeCommand("rm -f /tmp/firmware*.bin 2>/dev/null || true")
            Timber.tag(TAG).d("Cleaned up firmware files")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to cleanup firmware files")
        }
    }
}
