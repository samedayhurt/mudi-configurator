package com.glinet.configurator.core.util

import java.util.Random

/**
 * Generates hostnames following DNS naming conventions.
 *
 * This utility provides methods to generate valid hostnames that comply with
 * RFC 1123 and RFC 952 standards.
 */
object HostnameGenerator {

    private val random = Random()
    private val adjectives = listOf(
        "swift", "bright", "quick", "strong", "smart", "sleek", "agile",
        "keen", "vivid", "bold", "prime", "noble", "fair", "fine"
    )

    private val nouns = listOf(
        "router", "gateway", "nexus", "relay", "bridge", "hub", "mesh",
        "node", "link", "core", "pulse", "surge", "wave", "stream"
    )

    /**
     * Generates a random hostname with adjective-noun format.
     *
     * @param maxLength Maximum length of the hostname (default: 63)
     * @return A randomly generated hostname
     * @throws IllegalArgumentException if maxLength is less than 8
     */
    fun generateRandomHostname(maxLength: Int = 63): String {
        if (maxLength < 8) {
            throw IllegalArgumentException("Maximum length must be at least 8 characters")
        }

        val adjective = adjectives[random.nextInt(adjectives.size)]
        val noun = nouns[random.nextInt(nouns.size)]
        val number = random.nextInt(1000)

        val hostname = "$adjective-$noun-$number"

        return if (hostname.length <= maxLength) {
            hostname
        } else {
            hostname.take(maxLength)
        }
    }

    /**
     * Generates a hostname based on MAC address.
     *
     * @param macAddress The MAC address to use as seed
     * @param prefix Optional prefix for the hostname
     * @param maxLength Maximum length of the hostname (default: 63)
     * @return A hostname derived from the MAC address
     * @throws IllegalArgumentException if MAC address format is invalid
     */
    fun generateHostnameFromMac(
        macAddress: String,
        prefix: String = "router",
        maxLength: Int = 63
    ): String {
        if (!MacAddressGenerator.isValidMacAddress(macAddress)) {
            throw IllegalArgumentException("Invalid MAC address format")
        }

        val cleanMac = macAddress.replace(":", "").replace("-", "")
        val lastFourChars = cleanMac.takeLast(4).lowercase()

        val hostname = if (prefix.isNotEmpty()) {
            "$prefix-$lastFourChars"
        } else {
            lastFourChars
        }

        return if (hostname.length <= maxLength) {
            hostname
        } else {
            hostname.take(maxLength)
        }
    }

    /**
     * Generates a hostname with a specific pattern.
     *
     * @param pattern Pattern to use: "adjective-noun", "descriptor-number", "custom"
     * @param customValue Optional custom value for "custom" pattern
     * @param maxLength Maximum length of the hostname (default: 63)
     * @return A hostname matching the specified pattern
     * @throws IllegalArgumentException if pattern is unsupported or parameters invalid
     */
    fun generateHostnameWithPattern(
        pattern: String = "adjective-noun",
        customValue: String = "",
        maxLength: Int = 63
    ): String {
        if (maxLength < 3) {
            throw IllegalArgumentException("Maximum length must be at least 3 characters")
        }

        val hostname = when (pattern.lowercase()) {
            "adjective-noun" -> generateRandomHostname(maxLength)
            "descriptor-number" -> {
                val descriptor = adjectives[random.nextInt(adjectives.size)]
                val number = random.nextInt(9999)
                "$descriptor$number"
            }
            "custom" -> {
                if (customValue.isEmpty()) {
                    throw IllegalArgumentException("Custom value required for 'custom' pattern")
                }
                customValue
            }
            else -> throw IllegalArgumentException("Unsupported pattern: $pattern")
        }

        return if (hostname.length <= maxLength) {
            hostname
        } else {
            hostname.take(maxLength)
        }
    }

    /**
     * Validates whether a string is a valid hostname.
     *
     * Follows RFC 1123 and RFC 952 standards.
     *
     * @param hostname The hostname to validate
     * @return True if valid, false otherwise
     */
    fun isValidHostname(hostname: String): Boolean {
        if (hostname.isEmpty() || hostname.length > 253) {
            return false
        }

        // Must start and end with alphanumeric
        if (!hostname.first().isLetterOrDigit() || !hostname.last().isLetterOrDigit()) {
            return false
        }

        // Each label must be 1-63 characters
        val labels = hostname.split(".")
        if (labels.isEmpty() || labels.size > 127) {
            return false
        }

        return labels.all { label ->
            label.isNotEmpty() &&
                    label.length <= 63 &&
                    label.all { it.isLetterOrDigit() || it == '-' } &&
                    label.first().isLetterOrDigit() &&
                    label.last().isLetterOrDigit()
        }
    }

    /**
     * Sanitizes a string to make it a valid hostname.
     *
     * @param input The input string to sanitize
     * @param replacement Character to replace invalid chars with (default: '-')
     * @return A valid hostname derived from the input
     */
    fun sanitizeHostname(input: String, replacement: Char = '-'): String {
        if (input.isEmpty()) {
            return "host"
        }

        // Replace invalid characters
        var hostname = input.map { char ->
            when {
                char.isLetterOrDigit() -> char.lowercaseChar()
                char == '-' || char == '.' -> char
                else -> replacement
            }
        }.joinToString("")

        // Remove leading/trailing invalid characters
        hostname = hostname.trim('-', '.')

        // Ensure it starts with alphanumeric
        while (hostname.isNotEmpty() && !hostname.first().isLetterOrDigit()) {
            hostname = hostname.drop(1)
        }

        // Ensure it ends with alphanumeric
        while (hostname.isNotEmpty() && !hostname.last().isLetterOrDigit()) {
            hostname = hostname.dropLast(1)
        }

        // Limit to 63 characters
        return if (hostname.length > 63) {
            hostname.take(63)
        } else if (hostname.isEmpty()) {
            "host"
        } else {
            hostname
        }
    }

    /**
     * Generates a hostname for a specific device type.
     *
     * @param deviceType The type of device: "router", "ap", "repeater", "bridge", "modem"
     * @param index Optional index number to append
     * @return A hostname for the specified device type
     */
    fun generateHostnameForDevice(deviceType: String, index: Int = 1): String {
        val devicePrefix = when (deviceType.lowercase()) {
            "router" -> "router"
            "ap", "access-point" -> "ap"
            "repeater" -> "repeater"
            "bridge" -> "bridge"
            "modem" -> "modem"
            else -> "device"
        }

        val noun = nouns[random.nextInt(nouns.size)]
        return "$devicePrefix-$noun-$index"
    }

    /**
     * Converts a hostname to FQDN format by appending domain.
     *
     * @param hostname The hostname
     * @param domain The domain name (default: "local")
     * @return The FQDN
     * @throws IllegalArgumentException if hostname or domain is invalid
     */
    fun toFqdn(hostname: String, domain: String = "local"): String {
        if (!isValidHostname(hostname)) {
            throw IllegalArgumentException("Invalid hostname: $hostname")
        }

        if (domain.isEmpty()) {
            throw IllegalArgumentException("Domain cannot be empty")
        }

        return "$hostname.$domain"
    }

    /**
     * Gets the hostname from an FQDN.
     *
     * @param fqdn The fully qualified domain name
     * @return The hostname part (first label) of the FQDN
     */
    fun extractHostname(fqdn: String): String? {
        if (fqdn.isEmpty()) {
            return null
        }

        val parts = fqdn.split(".")
        return if (parts.isNotEmpty()) parts[0] else null
    }

    /**
     * Generates a unique hostname by appending a timestamp-based suffix.
     *
     * @param baseHostname The base hostname
     * @param maxLength Maximum length of the final hostname (default: 63)
     * @return A unique hostname
     */
    fun generateUniqueHostname(baseHostname: String, maxLength: Int = 63): String {
        val timestamp = System.currentTimeMillis() % 100000
        val suffix = "-$timestamp"

        val availableLength = maxLength - suffix.length
        if (availableLength < 3) {
            throw IllegalArgumentException("Base hostname too long for max length")
        }

        val truncatedBase = if (baseHostname.length > availableLength) {
            baseHostname.take(availableLength)
        } else {
            baseHostname
        }

        return truncatedBase + suffix
    }
}
