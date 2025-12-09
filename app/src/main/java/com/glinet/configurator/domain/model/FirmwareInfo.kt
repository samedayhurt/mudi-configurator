package com.glinet.configurator.domain.model

/**
 * Represents information about a firmware release.
 *
 * @param version The firmware version string (e.g., "4.3.11")
 * @param model The router model this firmware is for
 * @param releaseDate The release date in ISO format
 * @param downloadUrl The URL to download the firmware
 * @param fileSize The file size in bytes
 * @param sha256Checksum The SHA-256 checksum for verification
 * @param changelog Brief description of changes in this version
 * @param isStable Whether this is a stable release (vs beta/snapshot)
 */
data class FirmwareInfo(
    val version: String,
    val model: RouterModel,
    val releaseDate: String = "",
    val downloadUrl: String,
    val fileSize: Long = 0,
    val sha256Checksum: String = "",
    val changelog: String = "",
    val isStable: Boolean = true
) {
    /**
     * Returns a human-readable file size string.
     */
    fun getFormattedFileSize(): String {
        return when {
            fileSize < 1024 -> "$fileSize B"
            fileSize < 1024 * 1024 -> "${fileSize / 1024} KB"
            else -> "${fileSize / (1024 * 1024)} MB"
        }
    }

    /**
     * Compares versions to check if this firmware is newer than another.
     * Uses semantic versioning comparison.
     */
    fun isNewerThan(otherVersion: String): Boolean {
        val thisParts = version.split(".").mapNotNull { it.toIntOrNull() }
        val otherParts = otherVersion.split(".").mapNotNull { it.toIntOrNull() }

        for (i in 0 until maxOf(thisParts.size, otherParts.size)) {
            val thisNum = thisParts.getOrElse(i) { 0 }
            val otherNum = otherParts.getOrElse(i) { 0 }
            when {
                thisNum > otherNum -> return true
                thisNum < otherNum -> return false
            }
        }
        return false
    }
}

/**
 * Represents the current firmware state of a router.
 */
data class RouterFirmwareState(
    val currentVersion: String,
    val model: RouterModel,
    val modelName: String = "",
    val hardwareVersion: String = "",
    val availableUpdate: FirmwareInfo? = null,
    val isUpdateAvailable: Boolean = availableUpdate != null
)

/**
 * GL.iNet firmware download URLs and model mappings.
 * Based on the official GL.iNet firmware repository.
 */
object GliNetFirmware {
    // Base URL for GL.iNet firmware downloads
    const val FIRMWARE_BASE_URL = "https://dl.gl-inet.com/firmware"

    // GitHub releases for alternative downloads
    const val GITHUB_RELEASES_URL = "https://github.com/gl-inet/firmware/releases"

    /**
     * Model name mappings used in firmware URLs.
     */
    val modelUrlNames: Map<RouterModel, String> = mapOf(
        RouterModel.MT300N_V2 to "mt300n-v2",
        RouterModel.AR150 to "ar150",
        RouterModel.AR750 to "ar750",
        RouterModel.AR750S to "ar750s",
        RouterModel.B1300 to "b1300",
        RouterModel.MT1300 to "mt1300",
        RouterModel.AX1800 to "ax1800",
        RouterModel.X3000 to "x3000",
        RouterModel.XE300 to "xe300",
        RouterModel.S200 to "s200"
    )

    /**
     * Display names for router models.
     */
    val modelDisplayNames: Map<RouterModel, String> = mapOf(
        RouterModel.MT300N_V2 to "GL-MT300N-V2 (Mango)",
        RouterModel.AR150 to "GL-AR150 (White)",
        RouterModel.AR750 to "GL-AR750 (Creta)",
        RouterModel.AR750S to "GL-AR750S (Slate)",
        RouterModel.B1300 to "GL-B1300 (Convexa-B)",
        RouterModel.MT1300 to "GL-MT1300 (Beryl)",
        RouterModel.AX1800 to "GL-AX1800 (Flint)",
        RouterModel.X3000 to "GL-X3000 (Spitz AX)",
        RouterModel.XE300 to "GL-XE300 (Puli)",
        RouterModel.S200 to "GL-S200"
    )

    /**
     * UCI board names that identify each router model.
     * Used to detect router model via SSH command.
     */
    val modelBoardNames: Map<String, RouterModel> = mapOf(
        "gl-mt300n-v2" to RouterModel.MT300N_V2,
        "gl-ar150" to RouterModel.AR150,
        "gl-ar750" to RouterModel.AR750,
        "gl-ar750s" to RouterModel.AR750S,
        "gl-b1300" to RouterModel.B1300,
        "gl-mt1300" to RouterModel.MT1300,
        "gl-ax1800" to RouterModel.AX1800,
        "gl-x3000" to RouterModel.X3000,
        "gl-xe300" to RouterModel.XE300,
        "gl-s200" to RouterModel.S200
    )

    /**
     * Builds a firmware download URL for a given model and version.
     */
    fun buildFirmwareUrl(model: RouterModel, version: String): String {
        val modelName = modelUrlNames[model] ?: return ""
        return "$FIRMWARE_BASE_URL/$modelName/release/openwrt-$modelName-$version.bin"
    }
}
