package com.glinet.configurator.core.util

import java.util.Random

/**
 * Generates MAC addresses with various options and validations.
 *
 * This utility provides methods to generate random MAC addresses following
 * IEEE 802 standards and conventions for different vendor OUIs (Organizationally Unique Identifiers).
 */
object MacAddressGenerator {

    private val random = Random()

    /**
     * Generates a random MAC address in standard format (XX:XX:XX:XX:XX:XX).
     *
     * @param separator The separator character to use (default: ':')
     * @return A randomly generated MAC address string
     */
    fun generateRandomMac(separator: String = ":"): String {
        val bytes = ByteArray(6)
        random.nextBytes(bytes)

        // Clear the multicast bit (bit 0) and set the locally administered bit (bit 1)
        bytes[0] = (bytes[0].toInt() and 0xFE or 0x02).toByte()

        return bytes.joinToString(separator) { byte ->
            String.format("%02X", byte)
        }
    }

    /**
     * Generates a MAC address with a specific OUI (Organizationally Unique Identifier).
     *
     * @param oui The OUI as a string (e.g., "00:1A:2B" or "001A2B")
     * @param separator The separator character to use (default: ':')
     * @return A MAC address with the specified OUI and random host identifier
     * @throws IllegalArgumentException if OUI format is invalid
     */
    fun generateMacWithOui(oui: String, separator: String = ":"): String {
        val cleanOui = oui.replace(":", "").replace("-", "").uppercase()

        if (cleanOui.length != 6) {
            throw IllegalArgumentException("OUI must be exactly 3 bytes (6 hex characters)")
        }

        if (!cleanOui.all { it in '0'..'9' || it in 'A'..'F' }) {
            throw IllegalArgumentException("OUI must contain only hexadecimal characters")
        }

        val hostBytes = ByteArray(3)
        random.nextBytes(hostBytes)

        val fullMac = cleanOui + hostBytes.joinToString("") { byte ->
            String.format("%02X", byte)
        }

        return fullMac.chunked(2).joinToString(separator)
    }

    /**
     * Generates a MAC address for common router vendors.
     *
     * @param vendor The vendor name (e.g., "GLiNet", "OpenWrt", "TP-Link")
     * @param separator The separator character to use (default: ':')
     * @return A MAC address with the vendor's OUI prefix and random host identifier
     * @throws IllegalArgumentException if vendor is not recognized
     */
    fun generateMacForVendor(vendor: String, separator: String = ":"): String {
        val oui = when (vendor.uppercase()) {
            "GLINET", "GL.INET" -> "08:89:9D"
            "OPENWRT" -> "00:18:84"
            "TP-LINK" -> "00:1D:73"
            "NETGEAR" -> "00:22:B0"
            "LINKSYS" -> "00:1A:70"
            "DLINK" -> "00:18:F8"
            "ASUS" -> "00:3A:92"
            "UBIQUITI" -> "00:27:0E"
            else -> throw IllegalArgumentException("Unknown vendor: $vendor")
        }

        return generateMacWithOui(oui, separator)
    }

    /**
     * Validates whether a given string is a valid MAC address.
     *
     * @param macAddress The MAC address string to validate
     * @return True if valid, false otherwise
     */
    fun isValidMacAddress(macAddress: String): Boolean {
        val cleanMac = macAddress.replace(":", "").replace("-", "").uppercase()

        if (cleanMac.length != 12) {
            return false
        }

        return cleanMac.all { it in '0'..'9' || it in 'A'..'F' }
    }

    /**
     * Normalizes a MAC address to a standard format.
     *
     * @param macAddress The MAC address to normalize
     * @param separator The separator to use in output (default: ':')
     * @return The normalized MAC address, or null if input is invalid
     */
    fun normalizeMacAddress(macAddress: String, separator: String = ":"): String? {
        if (!isValidMacAddress(macAddress)) {
            return null
        }

        val cleanMac = macAddress.replace(":", "").replace("-", "").uppercase()
        return cleanMac.chunked(2).joinToString(separator)
    }

    /**
     * Checks if a MAC address is locally administered (bit 1 set).
     *
     * @param macAddress The MAC address to check
     * @return True if the address is locally administered, false otherwise
     */
    fun isLocallyAdministered(macAddress: String): Boolean {
        val cleanMac = macAddress.replace(":", "").replace("-", "")

        if (cleanMac.length < 2) {
            return false
        }

        val firstByte = cleanMac.substring(0, 2).toIntOrNull(16) ?: return false
        return (firstByte and 0x02) != 0
    }

    /**
     * Checks if a MAC address is a unicast address (bit 0 clear).
     *
     * @param macAddress The MAC address to check
     * @return True if the address is unicast, false otherwise
     */
    fun isUnicast(macAddress: String): Boolean {
        val cleanMac = macAddress.replace(":", "").replace("-", "")

        if (cleanMac.length < 2) {
            return false
        }

        val firstByte = cleanMac.substring(0, 2).toIntOrNull(16) ?: return false
        return (firstByte and 0x01) == 0
    }

    /**
     * Converts a MAC address to different formats.
     *
     * @param macAddress The MAC address to convert
     * @param format The target format: "colon", "dash", "dot", "none"
     * @return The MAC address in the requested format, or null if input is invalid
     */
    fun formatMacAddress(macAddress: String, format: String = "colon"): String? {
        if (!isValidMacAddress(macAddress)) {
            return null
        }

        val cleanMac = macAddress.replace(":", "").replace("-", "").uppercase()

        return when (format.lowercase()) {
            "colon" -> cleanMac.chunked(2).joinToString(":")
            "dash" -> cleanMac.chunked(2).joinToString("-")
            "dot" -> cleanMac.chunked(4).joinToString(".").let { str ->
                str.replace(".", ".") // Format: XXXX.XXXX.XXXX
            }
            "none" -> cleanMac
            else -> null
        }
    }

    /**
     * Generates a unicast MAC address (bit 0 is clear).
     *
     * @param separator The separator character to use (default: ':')
     * @return A unicast MAC address
     */
    fun generateUnicastMac(separator: String = ":"): String {
        val bytes = ByteArray(6)
        random.nextBytes(bytes)

        // Clear the multicast bit (bit 0) and set the locally administered bit (bit 1)
        bytes[0] = (bytes[0].toInt() and 0xFE or 0x02).toByte()

        return bytes.joinToString(separator) { byte ->
            String.format("%02X", byte)
        }
    }

    /**
     * Generates a multicast MAC address (bit 0 is set).
     *
     * @param separator The separator character to use (default: ':')
     * @return A multicast MAC address
     */
    fun generateMulticastMac(separator: String = ":"): String {
        val bytes = ByteArray(6)
        random.nextBytes(bytes)

        // Set the multicast bit (bit 0)
        bytes[0] = (bytes[0].toInt() or 0x01).toByte()

        return bytes.joinToString(separator) { byte ->
            String.format("%02X", byte)
        }
    }
}
