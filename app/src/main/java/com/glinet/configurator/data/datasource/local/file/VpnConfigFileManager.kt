package com.glinet.configurator.data.datasource.local.file

import com.glinet.configurator.domain.model.VpnConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties

/**
 * Manages VPN configuration file operations including save, load, and export.
 *
 * This file manager handles local storage and retrieval of VPN configurations,
 * supporting multiple formats for import and export.
 *
 * @param configDirectory The directory where VPN configs are stored
 */
class VpnConfigFileManager(
    private val configDirectory: File
) {

    init {
        if (!configDirectory.exists()) {
            configDirectory.mkdirs()
        }
    }

    /**
     * Saves a VPN configuration to a file.
     *
     * @param config The VPN configuration to save
     * @return The saved File
     * @throws Exception if save fails
     */
    suspend fun saveVpnConfig(config: VpnConfig): File = withContext(Dispatchers.IO) {
        val fileName = "${config.id}_${System.currentTimeMillis()}.vpn"
        val file = File(configDirectory, fileName)

        val properties = Properties().apply {
            setProperty("id", config.id)
            setProperty("name", config.name)
            setProperty("protocol", config.protocol)
            setProperty("serverAddress", config.serverAddress)
            setProperty("username", config.username)
            setProperty("password", config.password)
            setProperty("isConnected", config.isConnected.toString())
        }

        FileOutputStream(file).use { fos ->
            properties.store(fos, "VPN Configuration")
        }

        file
    }

    /**
     * Updates an existing VPN configuration file.
     *
     * @param config The VPN configuration to update
     * @throws Exception if update fails
     */
    suspend fun updateVpnConfig(config: VpnConfig) = withContext(Dispatchers.IO) {
        val existingFile = findConfigFile(config.id)
        existingFile?.delete()

        saveVpnConfig(config)
    }

    /**
     * Deletes a VPN configuration file.
     *
     * @param configId The ID of the configuration to delete
     * @throws Exception if deletion fails
     */
    suspend fun deleteVpnConfig(configId: String) = withContext(Dispatchers.IO) {
        val file = findConfigFile(configId)
        if (file != null && !file.delete()) {
            throw Exception("Failed to delete VPN config: ${file.path}")
        }
    }

    /**
     * Parses a VPN configuration file.
     *
     * @param file The configuration file to parse
     * @return The parsed VpnConfig
     * @throws Exception if parsing fails
     */
    suspend fun parseVpnConfig(file: File): VpnConfig = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            throw Exception("Configuration file does not exist: ${file.path}")
        }

        when {
            file.name.endsWith(".vpn") -> parsePropertiesFormat(file)
            file.name.endsWith(".ovpn") -> parseOpenVpnFormat(file)
            file.name.endsWith(".conf") -> parseConfFormat(file)
            else -> throw Exception("Unsupported VPN config format: ${file.name}")
        }
    }

    /**
     * Exports a VPN configuration to a file.
     *
     * @param configId The ID of the configuration to export
     * @param outputFile The file to export to
     * @throws Exception if export fails
     */
    suspend fun exportVpnConfig(configId: String, outputFile: File) = withContext(Dispatchers.IO) {
        val sourceFile = findConfigFile(configId)
            ?: throw Exception("Configuration not found: $configId")

        sourceFile.inputStream().use { input ->
            outputFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }

    /**
     * Lists all saved VPN configurations.
     *
     * @return List of VpnConfig objects
     * @throws Exception if listing fails
     */
    suspend fun listAllConfigs(): List<VpnConfig> = withContext(Dispatchers.IO) {
        val configs = mutableListOf<VpnConfig>()
        configDirectory.listFiles()?.forEach { file ->
            try {
                configs.add(parseVpnConfig(file))
            } catch (e: Exception) {
                // Skip unparseable files
            }
        }
        configs
    }

    /**
     * Gets the total size of all VPN configurations.
     *
     * @return The total size in bytes
     */
    suspend fun getTotalConfigSize(): Long = withContext(Dispatchers.IO) {
        var size = 0L
        configDirectory.listFiles()?.forEach { file ->
            if (file.isFile) {
                size += file.length()
            }
        }
        size
    }

    /**
     * Clears all VPN configurations from the config directory.
     *
     * @throws Exception if clearing fails
     */
    suspend fun clearAllConfigs() = withContext(Dispatchers.IO) {
        configDirectory.listFiles()?.forEach { file ->
            if (!file.delete()) {
                throw Exception("Failed to delete config: ${file.path}")
            }
        }
    }

    private fun findConfigFile(configId: String): File? {
        return configDirectory.listFiles()?.find { file ->
            file.name.startsWith(configId)
        }
    }

    private fun parsePropertiesFormat(file: File): VpnConfig {
        val properties = Properties()
        FileInputStream(file).use { fis ->
            properties.load(fis)
        }

        return VpnConfig(
            id = properties.getProperty("id", ""),
            name = properties.getProperty("name", ""),
            protocol = properties.getProperty("protocol", ""),
            serverAddress = properties.getProperty("serverAddress", ""),
            username = properties.getProperty("username", ""),
            password = properties.getProperty("password", ""),
            isConnected = properties.getProperty("isConnected", "false").toBoolean()
        )
    }

    private fun parseOpenVpnFormat(file: File): VpnConfig {
        val content = file.readText()

        return VpnConfig(
            id = file.nameWithoutExtension,
            name = file.nameWithoutExtension,
            protocol = "OpenVPN",
            serverAddress = extractOpenVpnValue(content, "remote"),
            username = extractOpenVpnValue(content, "username"),
            password = extractOpenVpnValue(content, "password"),
            isConnected = false
        )
    }

    private fun parseConfFormat(file: File): VpnConfig {
        val content = file.readText()

        return VpnConfig(
            id = file.nameWithoutExtension,
            name = file.nameWithoutExtension,
            protocol = "WireGuard",
            serverAddress = extractConfValue(content, "Endpoint"),
            username = "",
            password = "",
            isConnected = false
        )
    }

    private fun extractOpenVpnValue(content: String, key: String): String {
        val regex = Regex("""$key\s+(.+?)(?:\s|$)""")
        return regex.find(content)?.groupValues?.get(1) ?: ""
    }

    private fun extractConfValue(content: String, key: String): String {
        val regex = Regex("""$key\s*=\s*(.+?)$""", RegexOption.MULTILINE)
        return regex.find(content)?.groupValues?.get(1)?.trim() ?: ""
    }

    companion object {
        private const val BUFFER_SIZE = 8192
    }
}
