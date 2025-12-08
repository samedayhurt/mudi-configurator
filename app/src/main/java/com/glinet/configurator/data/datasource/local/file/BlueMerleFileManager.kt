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
import java.util.zip.ZipInputStream

/**
 * Manages Blue-Merle release file operations including downloads and extraction.
 *
 * This file manager handles downloading Blue-Merle releases from GitHub,
 * extracting archives, and managing local cache.
 *
 * SECURITY: All filenames are sanitized to prevent path traversal attacks.
 * ZIP extraction validates paths to prevent Zip Slip vulnerabilities.
 *
 * @param cacheDirectory The directory where Blue-Merle releases are cached
 * @param httpClient The OkHttp client for making HTTP requests
 */
class BlueMerleFileManager(
    private val cacheDirectory: File,
    private val httpClient: OkHttpClient
) {

    init {
        if (!cacheDirectory.exists()) {
            cacheDirectory.mkdirs()
        }
    }

    /**
     * Downloads a Blue-Merle release from GitHub with progress tracking.
     *
     * @param downloadUrl The GitHub release download URL
     * @param onProgress Callback to report download progress (0-100)
     * @return The downloaded File
     * @throws Exception if download fails
     */
    suspend fun downloadRelease(
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(downloadUrl)
            .addHeader("Accept", "application/octet-stream")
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
            val rawFileName = downloadUrl.substringAfterLast("/").substringBefore("?")
            val fileName = InputValidator.sanitizeFilename(rawFileName)
            val file = File(cacheDirectory, fileName)

            // Double-check path is within cache directory
            if (!InputValidator.isPathWithinDirectory(cacheDirectory, file)) {
                throw SecurityException("Path traversal detected in release download")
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
     * Extracts a Blue-Merle release archive to the specified directory.
     *
     * @param archiveFile The archive file to extract
     * @param outputDirectory The directory to extract to
     * @throws Exception if extraction fails
     */
    suspend fun extractRelease(archiveFile: File, outputDirectory: File) = withContext(Dispatchers.IO) {
        if (!archiveFile.exists()) {
            throw Exception("Archive file does not exist: ${archiveFile.path}")
        }

        if (!outputDirectory.exists()) {
            outputDirectory.mkdirs()
        }

        when {
            archiveFile.name.endsWith(".zip") -> extractZip(archiveFile, outputDirectory)
            archiveFile.name.endsWith(".tar.gz") -> extractTarGz(archiveFile, outputDirectory)
            else -> throw Exception("Unsupported archive format: ${archiveFile.name}")
        }
    }

    /**
     * Verifies the SHA256 checksum of a release file.
     *
     * @param file The file to verify
     * @param expectedChecksum The expected SHA256 checksum
     * @return True if checksum matches, false otherwise
     * @throws Exception if verification fails
     */
    suspend fun verifyChecksum(file: File, expectedChecksum: String): Boolean = withContext(Dispatchers.IO) {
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

        val calculatedChecksum = digest.digest().toHexString()
        calculatedChecksum.equals(expectedChecksum, ignoreCase = true)
    }

    /**
     * Clears the Blue-Merle release cache.
     *
     * @throws Exception if cache deletion fails
     */
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        cacheDirectory.listFiles()?.forEach { file ->
            if (!file.deleteRecursively()) {
                throw Exception("Failed to delete cache: ${file.path}")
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
        cacheDirectory.walk().forEach { file ->
            if (file.isFile) {
                size += file.length()
            }
        }
        size
    }

    /**
     * Lists all downloaded Blue-Merle releases in the cache.
     *
     * @return List of Files in the cache
     */
    suspend fun getDownloadedReleases(): List<File> = withContext(Dispatchers.IO) {
        cacheDirectory.listFiles()?.toList() ?: emptyList()
    }

    /**
     * Deletes a downloaded Blue-Merle release.
     *
     * @param releaseFile The release file to delete
     * @throws Exception if deletion fails
     */
    suspend fun deleteRelease(releaseFile: File) = withContext(Dispatchers.IO) {
        if (!releaseFile.deleteRecursively()) {
            throw Exception("Failed to delete release: ${releaseFile.path}")
        }
    }

    /**
     * Extracts a ZIP file with Zip Slip protection.
     *
     * SECURITY: Validates all entry paths to prevent path traversal attacks.
     */
    private fun extractZip(zipFile: File, outputDir: File) {
        ZipInputStream(FileInputStream(zipFile)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                // SECURITY: Sanitize entry name to prevent path traversal
                val sanitizedName = InputValidator.sanitizeFilename(entry.name)
                val newFile = File(outputDir, sanitizedName)

                // SECURITY: Double-check path is within output directory (Zip Slip prevention)
                if (!InputValidator.isPathWithinDirectory(outputDir, newFile)) {
                    throw SecurityException("Path traversal detected in ZIP archive: ${entry.name}")
                }

                if (entry.isDirectory) {
                    newFile.mkdirs()
                } else {
                    newFile.parentFile?.mkdirs()
                    FileOutputStream(newFile).use { fos ->
                        zis.copyTo(fos)
                    }
                }

                entry = zis.nextEntry
            }
        }
    }

    private fun extractTarGz(tarGzFile: File, outputDir: File) {
        // For tar.gz extraction, you would typically use Apache Commons Compress
        // This is a simplified version - in production, use proper library
        throw UnsupportedOperationException("tar.gz extraction requires Apache Commons Compress library")
    }

    companion object {
        private const val BUFFER_SIZE = 8192
    }
}

private fun ByteArray.toHexString(): String = joinToString("") { byte ->
    String.format("%02x", byte)
}
