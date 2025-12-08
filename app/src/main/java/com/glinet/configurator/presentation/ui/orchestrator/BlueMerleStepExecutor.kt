package com.glinet.configurator.presentation.ui.orchestrator

import com.glinet.configurator.core.config.RouterConfiguration
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.data.datasource.remote.bluemerle.BlueMerleInstaller
import com.glinet.configurator.domain.exception.SshException
import timber.log.Timber
import javax.inject.Inject

/**
 * Executes BlueMerle installation step, supporting both opkg and GitHub sources.
 *
 * This class handles:
 * - Downloading .ipk from GitHub releases
 * - Installing via opkg from repository or local file
 * - IMEI configuration
 * - Installation verification
 */
class BlueMerleStepExecutor @Inject constructor(
    private val sshConnectionHolder: SshConnectionHolder,
    private val blueMerleInstaller: BlueMerleInstaller
) {
    companion object {
        private const val TAG = "BlueMerleStepExecutor"
        private const val TMP_IPK_PATH = "/tmp/blue-merle.ipk"
    }

    /**
     * Executes the BlueMerle installation and configuration step.
     *
     * @param config Router configuration containing BlueMerle settings
     * @param logCallback Callback for logging messages
     * @throws SshException if installation fails
     */
    suspend fun execute(
        config: RouterConfiguration,
        logCallback: (message: String, type: LogType) -> Unit
    ) {
        if (!config.installBlueMerle) {
            logCallback("BlueMerle installation skipped", LogType.INFO)
            return
        }

        logCallback("Configuring BlueMerle...", LogType.INFO)

        val source = try {
            BlueMerleInstaller.InstallSource.valueOf(config.blueMerleSource)
        } catch (e: Exception) {
            Timber.w(e, "Invalid BlueMerle source: ${config.blueMerleSource}, defaulting to OPKG")
            BlueMerleInstaller.InstallSource.OPKG
        }

        when (source) {
            BlueMerleInstaller.InstallSource.OPKG -> {
                installFromOpkg(logCallback)
            }
            BlueMerleInstaller.InstallSource.GITHUB_LATEST,
            BlueMerleInstaller.InstallSource.GITHUB_SPECIFIC -> {
                installFromGitHub(source, config.blueMerleVersion, logCallback)
            }
        }

        // Verify installation
        verifyInstallation(logCallback)

        // Configure IMEI if requested
        if (config.changeImei && config.newImei.isNotEmpty()) {
            configureImei(config.newImei, logCallback)
        }
    }

    /**
     * Installs BlueMerle from opkg repository
     */
    private fun installFromOpkg(logCallback: (String, LogType) -> Unit) {
        logCallback("Installing BlueMerle from opkg repository...", LogType.INFO)

        executeCommand("opkg update", logCallback)

        try {
            executeCommand("opkg install blue-merle", logCallback)
            logCallback("BlueMerle installed successfully from opkg", LogType.SUCCESS)
        } catch (e: Exception) {
            logCallback("Warning: opkg install failed - ${e.message}", LogType.WARNING)
            logCallback("BlueMerle may need manual installation or may not be in repository", LogType.INFO)
            throw SshException("Failed to install BlueMerle from opkg: ${e.message}", e)
        }
    }

    /**
     * Installs BlueMerle from GitHub release
     */
    private suspend fun installFromGitHub(
        source: BlueMerleInstaller.InstallSource,
        version: String,
        logCallback: (String, LogType) -> Unit
    ) {
        logCallback("Fetching BlueMerle release from GitHub...", LogType.INFO)

        // Fetch release info
        val releaseInfo = try {
            val versionToFetch = if (source == BlueMerleInstaller.InstallSource.GITHUB_SPECIFIC) {
                version
            } else {
                null
            }
            blueMerleInstaller.fetchReleaseInfo(source, versionToFetch)
                ?: throw SshException("Failed to fetch GitHub release info")
        } catch (e: Exception) {
            logCallback("Error fetching release: ${e.message}", LogType.ERROR)
            throw SshException("Failed to fetch BlueMerle release from GitHub: ${e.message}", e)
        }

        logCallback("Found BlueMerle version ${releaseInfo.version} (${releaseInfo.fileName})", LogType.INFO)
        logCallback("Download URL: ${releaseInfo.downloadUrl}", LogType.INFO)
        logCallback("File size: ${releaseInfo.fileSize / 1024} KB", LogType.INFO)

        // Check internet connectivity on router
        logCallback("Checking router internet connectivity...", LogType.INFO)
        try {
            executeCommand("ping -c 1 -W 5 8.8.8.8 > /dev/null 2>&1", logCallback)
            logCallback("Router has internet connectivity", LogType.SUCCESS)
        } catch (e: Exception) {
            logCallback("Warning: Router may not have internet connectivity", LogType.WARNING)
            logCallback("Attempting download anyway...", LogType.INFO)
        }

        // Download .ipk file
        logCallback("Downloading BlueMerle package...", LogType.INFO)
        val wgetCommand = blueMerleInstaller.generateWgetCommand(releaseInfo, TMP_IPK_PATH)

        try {
            executeCommand(wgetCommand, logCallback, maskUrl = true)
            logCallback("Download completed", LogType.SUCCESS)
        } catch (e: Exception) {
            logCallback("Error downloading: ${e.message}", LogType.ERROR)
            throw SshException("Failed to download BlueMerle from GitHub: ${e.message}", e)
        }

        // Verify download
        logCallback("Verifying downloaded file...", LogType.INFO)
        try {
            val fileSize = executeCommand("stat -c %s $TMP_IPK_PATH 2>/dev/null || echo 0", logCallback).trim()
            if (fileSize == "0" || fileSize.isEmpty()) {
                throw SshException("Downloaded file is empty or doesn't exist")
            }
            logCallback("File size: ${fileSize.toLongOrNull()?.div(1024) ?: "unknown"} KB", LogType.INFO)
        } catch (e: Exception) {
            logCallback("Warning: Could not verify file size - ${e.message}", LogType.WARNING)
        }

        // Install the downloaded .ipk
        logCallback("Installing BlueMerle from downloaded package...", LogType.INFO)
        val installCommand = blueMerleInstaller.generateInstallCommand(TMP_IPK_PATH)

        try {
            executeCommand(installCommand, logCallback)
            logCallback("BlueMerle installed successfully from GitHub", LogType.SUCCESS)
        } catch (e: Exception) {
            logCallback("Error installing package: ${e.message}", LogType.ERROR)
            throw SshException("Failed to install BlueMerle package: ${e.message}", e)
        } finally {
            // Cleanup - remove the downloaded .ipk file
            try {
                logCallback("Cleaning up temporary files...", LogType.INFO)
                val cleanupCommand = blueMerleInstaller.generateCleanupCommand(TMP_IPK_PATH)
                executeCommand(cleanupCommand, logCallback)
                logCallback("Cleanup completed", LogType.INFO)
            } catch (e: Exception) {
                logCallback("Warning: Cleanup failed - ${e.message}", LogType.WARNING)
            }
        }
    }

    /**
     * Verifies BlueMerle installation
     */
    private fun verifyInstallation(logCallback: (String, LogType) -> Unit) {
        logCallback("Verifying BlueMerle installation...", LogType.INFO)

        try {
            val output = executeCommand("opkg list-installed | grep blue-merle", logCallback)
            if (output.isNotBlank()) {
                logCallback("BlueMerle verified: $output", LogType.SUCCESS)
            } else {
                throw SshException("BlueMerle package not found in installed packages")
            }
        } catch (e: Exception) {
            logCallback("Error verifying installation: ${e.message}", LogType.ERROR)
            throw SshException("BlueMerle installation verification failed: ${e.message}", e)
        }
    }

    /**
     * Configures IMEI using gl_modem command
     */
    private fun configureImei(imei: String, logCallback: (String, LogType) -> Unit) {
        logCallback("Configuring IMEI...", LogType.INFO)
        logCallback("New IMEI: $imei", LogType.INFO)

        try {
            executeCommand("gl_modem AT AT+EGMR=1,7,\"$imei\"", logCallback)
            logCallback("IMEI configured successfully", LogType.SUCCESS)
        } catch (e: Exception) {
            logCallback("Error configuring IMEI: ${e.message}", LogType.ERROR)
            throw SshException("Failed to configure IMEI: ${e.message}", e)
        }
    }

    /**
     * Executes a command via SSH
     */
    private fun executeCommand(
        command: String,
        logCallback: (String, LogType) -> Unit,
        maskUrl: Boolean = false
    ): String {
        val displayCommand = if (maskUrl) {
            // Mask URL for security/privacy in logs
            command.replace(Regex("https://[^\\s'\"]+"), "https://***MASKED_URL***")
        } else {
            command
        }

        logCallback(displayCommand, LogType.COMMAND)

        return try {
            val output = sshConnectionHolder.executeCommand(command)
            if (output.isNotBlank()) {
                output.trim().lines().forEach { line ->
                    logCallback(line, LogType.OUTPUT)
                }
            }
            output.trim()
        } catch (e: Exception) {
            logCallback("Command failed: ${e.message}", LogType.ERROR)
            throw e
        }
    }

    /**
     * Log message types
     */
    enum class LogType {
        COMMAND,
        OUTPUT,
        INFO,
        SUCCESS,
        WARNING,
        ERROR
    }
}
