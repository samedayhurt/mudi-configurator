package com.glinet.configurator.data.datasource.remote.ssh

import com.glinet.configurator.domain.exception.SshException
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSchException
import com.jcraft.jsch.SftpException
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Handles file transfer operations via SCP/SFTP for firmware uploads
 * and blue-merle package transfer to the GL-iNet router.
 *
 * Supports progress callbacks for monitoring large file transfers.
 *
 * @property sshClient The SSH client connection
 */
class SshFileTransfer(
    private val sshClient: SshClient
) {
    companion object {
        private const val CHANNEL_SFTP = "sftp"
        private const val TAG = "SshFileTransfer"
        private const val DEFAULT_TRANSFER_TIMEOUT = 60000 // 60 seconds
        private const val BUFFER_SIZE = 8192
    }

    /**
     * Callback interface for monitoring file transfer progress.
     */
    interface TransferProgressCallback {
        /**
         * Called during file transfer.
         *
         * @param transferred Number of bytes transferred so far
         * @param total Total number of bytes to transfer
         */
        fun onProgress(transferred: Long, total: Long)
    }

    /**
     * Uploads a file to the router via SFTP with optional progress tracking.
     *
     * @param localFilePath Path to the local file to upload
     * @param remoteFilePath Path on the router where file will be stored
     * @param callback Optional progress callback
     * @throws SshException if transfer fails
     */
    @Throws(SshException::class)
    fun uploadFile(
        localFilePath: String,
        remoteFilePath: String,
        callback: TransferProgressCallback? = null
    ) {
        val localFile = File(localFilePath)
        if (!localFile.exists()) {
            throw SshException("Local file not found: $localFilePath")
        }

        try {
            Timber.tag(TAG).d("Uploading file: $localFilePath to $remoteFilePath")

            val session = sshClient.getSession()
            val channel = session.openChannel(CHANNEL_SFTP) as ChannelSftp
            channel.connect(DEFAULT_TRANSFER_TIMEOUT)

            try {
                // Create remote directory if it doesn't exist
                createRemoteDirectories(channel, remoteFilePath)

                val fileSize = localFile.length()
                var transferred = 0L

                FileInputStream(localFile).use { input ->
                    val outputStream = channel.put(remoteFilePath)

                    val buffer = ByteArray(BUFFER_SIZE)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        transferred += bytesRead

                        callback?.onProgress(transferred, fileSize)
                    }

                    outputStream.close()
                }

                Timber.tag(TAG).d("File uploaded successfully: $remoteFilePath")
            } finally {
                channel.disconnect()
            }
        } catch (e: SftpException) {
            Timber.tag(TAG).e(e, "SFTP upload failed")
            throw SshException("SFTP upload failed: ${e.message}", e)
        } catch (e: JSchException) {
            Timber.tag(TAG).e(e, "SSH channel error during upload")
            throw SshException("SSH channel error: ${e.message}", e)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error during file upload")
            throw SshException("File upload error: ${e.message}", e)
        }
    }

    /**
     * Downloads a file from the router via SFTP with optional progress tracking.
     *
     * @param remoteFilePath Path on the router
     * @param localFilePath Path where the file will be saved locally
     * @param callback Optional progress callback
     * @throws SshException if transfer fails
     */
    @Throws(SshException::class)
    fun downloadFile(
        remoteFilePath: String,
        localFilePath: String,
        callback: TransferProgressCallback? = null
    ) {
        try {
            Timber.tag(TAG).d("Downloading file: $remoteFilePath to $localFilePath")

            val session = sshClient.getSession()
            val channel = session.openChannel(CHANNEL_SFTP) as ChannelSftp
            channel.connect(DEFAULT_TRANSFER_TIMEOUT)

            try {
                // Create local directory if it doesn't exist
                val localFile = File(localFilePath)
                localFile.parentFile?.mkdirs()

                val stat = channel.stat(remoteFilePath)
                val fileSize = stat.size

                var transferred = 0L

                FileOutputStream(localFilePath).use { output ->
                    val inputStream = channel.get(remoteFilePath)

                    val buffer = ByteArray(BUFFER_SIZE)
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        transferred += bytesRead

                        callback?.onProgress(transferred, fileSize)
                    }

                    inputStream.close()
                }

                Timber.tag(TAG).d("File downloaded successfully: $localFilePath")
            } finally {
                channel.disconnect()
            }
        } catch (e: SftpException) {
            Timber.tag(TAG).e(e, "SFTP download failed")
            throw SshException("SFTP download failed: ${e.message}", e)
        } catch (e: JSchException) {
            Timber.tag(TAG).e(e, "SSH channel error during download")
            throw SshException("SSH channel error: ${e.message}", e)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error during file download")
            throw SshException("File download error: ${e.message}", e)
        }
    }

    /**
     * Uploads firmware file to the router.
     *
     * Firmware files are typically uploaded to /tmp directory.
     *
     * @param firmwareFilePath Path to the local firmware file
     * @param callback Optional progress callback
     * @return The remote path where firmware was uploaded
     * @throws SshException if upload fails
     */
    @Throws(SshException::class)
    fun uploadFirmware(
        firmwareFilePath: String,
        callback: TransferProgressCallback? = null
    ): String {
        val file = File(firmwareFilePath)
        val remoteFileName = file.name
        val remotePath = "/tmp/$remoteFileName"

        uploadFile(firmwareFilePath, remotePath, callback)
        return remotePath
    }

    /**
     * Uploads blue-merle package to the router.
     *
     * @param blueMerleFilePath Path to the local blue-merle package file
     * @param callback Optional progress callback
     * @return The remote path where package was uploaded
     * @throws SshException if upload fails
     */
    @Throws(SshException::class)
    fun uploadBlueMerle(
        blueMerleFilePath: String,
        callback: TransferProgressCallback? = null
    ): String {
        val file = File(blueMerleFilePath)
        val remoteFileName = file.name
        val remotePath = "/tmp/$remoteFileName"

        uploadFile(blueMerleFilePath, remotePath, callback)
        return remotePath
    }

    /**
     * Checks if a file exists on the router.
     *
     * @param remoteFilePath Path on the router to check
     * @return true if file exists, false otherwise
     * @throws SshException if check fails
     */
    @Throws(SshException::class)
    fun fileExists(remoteFilePath: String): Boolean {
        return try {
            val session = sshClient.getSession()
            val channel = session.openChannel(CHANNEL_SFTP) as ChannelSftp
            channel.connect(DEFAULT_TRANSFER_TIMEOUT)

            try {
                channel.stat(remoteFilePath)
                true
            } catch (e: SftpException) {
                if (e.id == ChannelSftp.SSH_FX_NO_SUCH_FILE) {
                    false
                } else {
                    throw e
                }
            } finally {
                channel.disconnect()
            }
        } catch (e: SftpException) {
            Timber.tag(TAG).e(e, "Error checking if file exists")
            throw SshException("File check failed: ${e.message}", e)
        } catch (e: JSchException) {
            Timber.tag(TAG).e(e, "SSH channel error")
            throw SshException("SSH channel error: ${e.message}", e)
        }
    }

    /**
     * Gets file size on the router.
     *
     * @param remoteFilePath Path on the router
     * @return File size in bytes
     * @throws SshException if operation fails
     */
    @Throws(SshException::class)
    fun getFileSize(remoteFilePath: String): Long {
        return try {
            val session = sshClient.getSession()
            val channel = session.openChannel(CHANNEL_SFTP) as ChannelSftp
            channel.connect(DEFAULT_TRANSFER_TIMEOUT)

            try {
                channel.stat(remoteFilePath).size
            } finally {
                channel.disconnect()
            }
        } catch (e: SftpException) {
            Timber.tag(TAG).e(e, "Error getting file size")
            throw SshException("Failed to get file size: ${e.message}", e)
        } catch (e: JSchException) {
            Timber.tag(TAG).e(e, "SSH channel error")
            throw SshException("SSH channel error: ${e.message}", e)
        }
    }

    /**
     * Deletes a file on the router.
     *
     * @param remoteFilePath Path on the router
     * @throws SshException if deletion fails
     */
    @Throws(SshException::class)
    fun deleteFile(remoteFilePath: String) {
        try {
            Timber.tag(TAG).d("Deleting file: $remoteFilePath")

            val session = sshClient.getSession()
            val channel = session.openChannel(CHANNEL_SFTP) as ChannelSftp
            channel.connect(DEFAULT_TRANSFER_TIMEOUT)

            try {
                channel.rm(remoteFilePath)
                Timber.tag(TAG).d("File deleted successfully: $remoteFilePath")
            } finally {
                channel.disconnect()
            }
        } catch (e: SftpException) {
            Timber.tag(TAG).e(e, "Error deleting file")
            throw SshException("File deletion failed: ${e.message}", e)
        } catch (e: JSchException) {
            Timber.tag(TAG).e(e, "SSH channel error")
            throw SshException("SSH channel error: ${e.message}", e)
        }
    }

    /**
     * Uploads VPN config content directly to the router.
     *
     * @param configContent The VPN configuration content as string
     * @param remoteFilePath Path on the router where config will be stored
     * @throws SshException if upload fails
     */
    @Throws(SshException::class)
    fun uploadVpnConfig(
        configContent: String,
        remoteFilePath: String
    ) {
        try {
            Timber.tag(TAG).d("Uploading VPN config to: $remoteFilePath")

            val session = sshClient.getSession()
            val channel = session.openChannel(CHANNEL_SFTP) as ChannelSftp
            channel.connect(DEFAULT_TRANSFER_TIMEOUT)

            try {
                // Create remote directory if it doesn't exist
                createRemoteDirectories(channel, remoteFilePath)

                // Write content to remote file
                val outputStream = channel.put(remoteFilePath)
                outputStream.write(configContent.toByteArray(Charsets.UTF_8))
                outputStream.close()

                Timber.tag(TAG).d("VPN config uploaded successfully: $remoteFilePath")
            } finally {
                channel.disconnect()
            }
        } catch (e: SftpException) {
            Timber.tag(TAG).e(e, "SFTP upload failed")
            throw SshException("SFTP upload failed: ${e.message}", e)
        } catch (e: JSchException) {
            Timber.tag(TAG).e(e, "SSH channel error during upload")
            throw SshException("SSH channel error: ${e.message}", e)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error during VPN config upload")
            throw SshException("VPN config upload error: ${e.message}", e)
        }
    }

    /**
     * Creates remote directories recursively.
     *
     * @param channel The SFTP channel
     * @param remotePath The remote file path
     */
    private fun createRemoteDirectories(channel: ChannelSftp, remotePath: String) {
        try {
            val parentPath = remotePath.substringBeforeLast("/")
            if (parentPath.isNotEmpty() && parentPath != remotePath) {
                try {
                    channel.stat(parentPath)
                } catch (e: SftpException) {
                    if (e.id == ChannelSftp.SSH_FX_NO_SUCH_FILE) {
                        // Recursively create parent directories
                        createRemoteDirectories(channel, parentPath)
                        channel.mkdir(parentPath)
                    }
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "Failed to create remote directory")
        }
    }
}
