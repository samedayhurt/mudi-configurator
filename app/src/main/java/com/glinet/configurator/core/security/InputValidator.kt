package com.glinet.configurator.core.security

/**
 * Security utilities for input validation and sanitization.
 *
 * This class provides methods to validate and sanitize user input
 * before it's used in shell commands or file operations.
 */
object InputValidator {

    // Regex patterns for validation
    private val PACKAGE_NAME_PATTERN = Regex("^[a-zA-Z0-9][a-zA-Z0-9._-]*$")
    private val UCI_IDENTIFIER_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9_]*$")
    private val MAC_ADDRESS_PATTERN = Regex("^([0-9A-Fa-f]{2}[:-]){5}([0-9A-Fa-f]{2})$")
    private val HOSTNAME_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9-]{0,62}$")
    private val SSID_PATTERN = Regex("^[\\x20-\\x7E]{1,32}$") // Printable ASCII, 1-32 chars
    private val IP_ADDRESS_PATTERN = Regex("^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$")
    private val FILENAME_SAFE_PATTERN = Regex("^[a-zA-Z0-9._-]+$")

    // Dangerous shell characters that need escaping
    private val SHELL_METACHARACTERS = setOf(
        '\'', '"', '`', '$', '\\', '!', '&', '|', ';',
        '<', '>', '(', ')', '{', '}', '[', ']', '\n', '\r', '\t'
    )

    /**
     * Validates and returns a safe package name for opkg operations.
     *
     * @param packageName The package name to validate
     * @return The validated package name
     * @throws SecurityException if the package name is invalid
     */
    fun validatePackageName(packageName: String): String {
        if (packageName.isBlank()) {
            throw SecurityException("Package name cannot be empty")
        }
        if (packageName.length > 128) {
            throw SecurityException("Package name too long")
        }
        if (!PACKAGE_NAME_PATTERN.matches(packageName)) {
            throw SecurityException("Invalid package name: contains illegal characters")
        }
        return packageName
    }

    /**
     * Validates a UCI configuration identifier (config, section, or option name).
     *
     * @param identifier The UCI identifier to validate
     * @param fieldName The name of the field for error messages
     * @return The validated identifier
     * @throws SecurityException if the identifier is invalid
     */
    fun validateUciIdentifier(identifier: String, fieldName: String = "identifier"): String {
        if (identifier.isBlank()) {
            throw SecurityException("UCI $fieldName cannot be empty")
        }
        if (identifier.length > 64) {
            throw SecurityException("UCI $fieldName too long")
        }
        if (!UCI_IDENTIFIER_PATTERN.matches(identifier)) {
            throw SecurityException("Invalid UCI $fieldName: must start with letter, contain only letters, numbers, underscores")
        }
        return identifier
    }

    /**
     * Escapes a value for safe use in shell single quotes.
     *
     * Uses the technique: end quote, add escaped quote, start quote
     * 'value' -> 'val'\''ue' for values containing single quotes
     *
     * @param value The value to escape
     * @return The escaped value (without surrounding quotes)
     */
    fun escapeShellValue(value: String): String {
        if (value.isEmpty()) return value

        // Check for null bytes which could truncate strings
        if (value.contains('\u0000')) {
            throw SecurityException("Value contains null bytes")
        }

        // Escape single quotes by ending the quote, adding escaped quote, starting new quote
        return value.replace("'", "'\\''")
    }

    /**
     * Validates a MAC address format.
     *
     * @param macAddress The MAC address to validate
     * @return The validated MAC address (uppercase)
     * @throws SecurityException if invalid
     */
    fun validateMacAddress(macAddress: String): String {
        val normalized = macAddress.uppercase().trim()
        if (!MAC_ADDRESS_PATTERN.matches(normalized)) {
            throw SecurityException("Invalid MAC address format")
        }
        return normalized
    }

    /**
     * Validates a hostname.
     *
     * @param hostname The hostname to validate
     * @return The validated hostname (lowercase)
     * @throws SecurityException if invalid
     */
    fun validateHostname(hostname: String): String {
        val normalized = hostname.lowercase().trim()
        if (!HOSTNAME_PATTERN.matches(normalized)) {
            throw SecurityException("Invalid hostname: must start with letter, contain only letters, numbers, hyphens, max 63 chars")
        }
        return normalized
    }

    /**
     * Validates an SSID (WiFi network name).
     *
     * @param ssid The SSID to validate
     * @return The validated SSID
     * @throws SecurityException if invalid
     */
    fun validateSsid(ssid: String): String {
        if (ssid.isBlank()) {
            throw SecurityException("SSID cannot be empty")
        }
        if (!SSID_PATTERN.matches(ssid)) {
            throw SecurityException("Invalid SSID: must be 1-32 printable ASCII characters")
        }
        return ssid
    }

    /**
     * Validates an IP address and checks it's suitable for router connection.
     *
     * @param ipAddress The IP address to validate
     * @return The validated IP address
     * @throws SecurityException if invalid or dangerous
     */
    fun validateRouterIpAddress(ipAddress: String): String {
        val trimmed = ipAddress.trim()

        if (!IP_ADDRESS_PATTERN.matches(trimmed)) {
            throw SecurityException("Invalid IP address format")
        }

        val octets = trimmed.split(".").map { it.toInt() }

        // Reject localhost
        if (octets[0] == 127) {
            throw SecurityException("Localhost addresses are not allowed")
        }

        // Reject broadcast
        if (octets.all { it == 255 }) {
            throw SecurityException("Broadcast address is not allowed")
        }

        // Reject 0.0.0.0
        if (octets.all { it == 0 }) {
            throw SecurityException("Invalid IP address: 0.0.0.0")
        }

        return trimmed
    }

    /**
     * Sanitizes a filename to prevent path traversal.
     *
     * @param filename The filename to sanitize
     * @return A safe filename
     * @throws SecurityException if the filename cannot be sanitized
     */
    fun sanitizeFilename(filename: String): String {
        if (filename.isBlank()) {
            throw SecurityException("Filename cannot be empty")
        }

        // Extract just the filename, removing any path components
        val baseName = filename
            .replace('\\', '/')
            .substringAfterLast('/')
            .substringBefore('?')
            .substringBefore('#')

        if (baseName.isBlank() || baseName == "." || baseName == "..") {
            throw SecurityException("Invalid filename")
        }

        // Check for path traversal attempts
        if (baseName.contains("..") || baseName.contains("/") || baseName.contains("\\")) {
            throw SecurityException("Path traversal detected in filename")
        }

        // Validate characters
        if (!FILENAME_SAFE_PATTERN.matches(baseName)) {
            // Generate a safe filename using hash
            val hash = baseName.hashCode().toUInt().toString(16)
            val extension = baseName.substringAfterLast('.', "")
            return if (extension.isNotEmpty() && FILENAME_SAFE_PATTERN.matches(extension)) {
                "file_$hash.$extension"
            } else {
                "file_$hash"
            }
        }

        return baseName
    }

    /**
     * Validates that a file path is within an expected directory (prevents path traversal).
     *
     * @param basePath The base directory that should contain the file
     * @param filePath The file path to validate
     * @return true if the path is safe
     */
    fun isPathWithinDirectory(basePath: java.io.File, filePath: java.io.File): Boolean {
        val baseCanonical = basePath.canonicalPath
        val fileCanonical = filePath.canonicalPath
        return fileCanonical.startsWith(baseCanonical + java.io.File.separator) ||
               fileCanonical == baseCanonical
    }

    /**
     * Checks if a string contains any shell metacharacters.
     *
     * @param value The value to check
     * @return true if the value contains dangerous characters
     */
    fun containsShellMetacharacters(value: String): Boolean {
        return value.any { it in SHELL_METACHARACTERS }
    }
}
