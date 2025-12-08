package com.glinet.configurator.data.datasource.local.file

import com.glinet.configurator.core.security.InputValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Manages firmware file operations including downloads and integrity verification.
 *
 * This file manager handles all local firmware file operations such as downloading,
 * caching, and verifying the integrity of firmware files using SHA-256 checksums.
 *
 * SECURITY: All filenames are sanitized to prevent path traversal attacks.
 * Uses SHA-256 for integrity verification (MD5 is cryptographically broken).
 *
 * @param cacheDirectory The directory where firmware files are cached
 * @param httpClient The OkHttp client for making HTTP requests
 */
class FirmwareFileManager(
    private val cacheDirectory: File,
    private val httpClient: OkHttpClient
) {

    init {
        if (!cacheDirectory.exists()) {
            cacheDirectory.mkdirs()
        }
    }

    /**
     * Downloads a firmware file from the specified URL with progress tracking.
     *
     * @param downloadUrl The URL to download the firmware from
     * @param onProgress Callback to report download progress (0-100)
     * @return The downloaded File
     * @throws Exception if download fails
     */
    suspend fun downloadFirmware(
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(downloadUrl)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("Download failed with code: ${response.code}")
            }

            val body = response.body ?: throw Exception("Empty response body")
            val contentLength = body.contentLength()

            if (contentLength <= 0) {
                throw Exception("Invalid content length: $contentLength")
            }

            // SECURITY: Sanitize filename to prevent path traversal
            val rawFileName = downloadUrl.substringAfterLast("/")
            val fileName = InputValidator.sanitizeFilename(rawFileName)
            val file = File(cacheDirectory, fileName)

            // Double-check path is within cache directory
            if (!InputValidator.isPathWithinDirectory(cacheDirectory, file)) {
                throw SecurityException("Path traversal detected in firmware download")
            }

            body.byteStream().use { inputStream ->
                FileOutputStream(file).use { outputStream ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var bytesRead: Int
                    var totalBytesRead = 0L

                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        totalBytesRead += bytesRead

                        val progress = (totalBytesRead * 100 / contentLength).toInt()
                        onProgress(progress)
                    }

                    outputStream.flush()
                }
            }

            file
        }
    }

    /**
     * Verifies the SHA-256 checksum of a firmware file.
     *
     * SECURITY: Uses SHA-256 instead of MD5, which is cryptographically broken.
     *
     * @param file The file to verify
     * @param expectedChecksum The expected SHA-256 checksum
     * @return True if checksum matches, false otherwise
     * @throws Exception if verification fails
     */
    suspend fun verifyChecksum(file: File, expectedChecksum: String): Boolean = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            throw Exception("File does not exist: ${file.path}")
        }

        // Use SHA-256 for secure integrity verification
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(BUFFER_SIZE)
            var bytesRead: Int

            while (fis.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }

        val calculatedChecksum = digest.digest().toHexString()
        calculatedChecksum.equals(expectedChecksum, ignoreCase = true)
    }

    /**
     * Calculates the SHA-256 checksum of a file.
     *
     * @param file The file to calculate checksum for
     * @return The SHA-256 checksum as a hex string
     * @throws Exception if calculation fails
     */
    suspend fun calculateChecksum(file: File): String = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            throw Exception("File does not exist: ${file.path}")
        }

        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(BUFFER_SIZE)
            var bytesRead: Int

            while (fis.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }

        digest.digest().toHexString()
    }

    /**
     * Clears the firmware cache by deleting all cached files.
     *
     * @throws Exception if cache deletion fails
     */
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        cacheDirectory.listFiles()?.forEach { file ->
            if (file.isFile && !file.delete()) {
                throw Exception("Failed to delete cache file: ${file.path}")
            }
        }
    }

    /**
     * Gets the size of the cache directory in bytes.
     *
     * @return The total cache size in bytes
     */
    suspend fun getCacheSize(): Long = withContext(Dispatchers.IO) {
        var size = 0L
        cacheDirectory.listFiles()?.forEach { file ->
            if (file.isFile) {
                size += file.length()
            }
        }
        size
    }

    /**
     * Retrieves a cached firmware file if it exists.
     *
     * SECURITY: Filename is sanitized to prevent path traversal.
     *
     * @param fileName The name of the firmware file
     * @return The File if it exists, null otherwise
     * @throws SecurityException if path traversal is detected
     */
    fun getCachedFile(fileName: String): File? {
        val safeFileName = InputValidator.sanitizeFilename(fileName)
        val file = File(cacheDirectory, safeFileName)

        // Verify path is within cache directory
        if (!InputValidator.isPathWithinDirectory(cacheDirectory, file)) {
            throw SecurityException("Path traversal detected")
        }

        return if (file.exists()) file else null
    }

    /**
     * Deletes a cached firmware file.
     *
     * @param file The file to delete
     * @return True if deletion succeeded, false otherwise
     */
    suspend fun deleteCachedFile(file: File): Boolean = withContext(Dispatchers.IO) {
        file.delete()
    }

    companion object {
        private const val BUFFER_SIZE = 8192
    }
}

private fun ByteArray.toHexString(): String = joinToString("") { byte ->
    String.format("%02x", byte)
}
