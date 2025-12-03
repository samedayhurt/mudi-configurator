package com.glinet.configurator.domain.model

/**
 * Represents a MAC (Media Access Control) address with validation.
 *
 * MAC addresses are validated to ensure they follow the standard format:
 * - 48 bits represented as six groups of two hexadecimal digits
 * - Can be formatted with colons, hyphens, or no separators
 *
 * @param value The MAC address string
 * @throws IllegalArgumentException if the MAC address format is invalid
 */
data class MacAddress(val value: String) {
    init {
        validate(value)
    }

    companion object {
        /**
         * Regular expression pattern for validating MAC addresses.
         * Accepts formats like:
         * - AA:BB:CC:DD:EE:FF (colon-separated)
         * - AA-BB-CC-DD-EE-FF (hyphen-separated)
         * - AABBCCDDEEFF (no separator)
         */
        private val MAC_ADDRESS_PATTERN = Regex("^([0-9A-Fa-f]{2}[:-]?){5}([0-9A-Fa-f]{2})$")

        /**
         * Validates a MAC address string.
         *
         * @param address The MAC address to validate
         * @throws IllegalArgumentException if the address is invalid
         */
        private fun validate(address: String) {
            require(address.isNotEmpty()) { "MAC address cannot be empty" }
            require(MAC_ADDRESS_PATTERN.matches(address)) {
                "Invalid MAC address format: $address. Expected format: AA:BB:CC:DD:EE:FF or AA-BB-CC-DD-EE-FF"
            }
        }

        /**
         * Creates a MacAddress from a string, returning null if invalid.
         *
         * @param address The MAC address string
         * @return A MacAddress instance or null if invalid
         */
        fun fromString(address: String): MacAddress? = try {
            MacAddress(address)
        } catch (e: IllegalArgumentException) {
            null
        }

        /**
         * Generates a random MAC address.
         *
         * @return A randomly generated MAC address
         */
        fun random(): MacAddress {
            val bytes = ByteArray(6)
            bytes[0] = (bytes[0].toInt() and 0xfe).toByte() // Clear multicast bit
            bytes[0] = (bytes[0].toInt() or 0x02).toByte() // Set locally administered bit
            val address = bytes.joinToString(":") { "%02x".format(it) }
            return MacAddress(address)
        }
    }

    /**
     * Normalizes the MAC address to colon-separated format.
     *
     * @return The MAC address in AA:BB:CC:DD:EE:FF format
     */
    fun normalize(): String {
        val cleanAddress = value.replace("[:-]".toRegex(), "")
        return cleanAddress.chunked(2).joinToString(":")
    }

    /**
     * Returns the MAC address in colon-separated format.
     */
    override fun toString(): String = normalize()

    /**
     * Returns the normalized MAC address.
     */
    fun toHyphenSeparated(): String = normalize().replace(":", "-")

    /**
     * Returns the MAC address without any separators.
     */
    fun toNoSeparator(): String = value.replace("[:-]".toRegex(), "")

    /**
     * Checks if this MAC address is a broadcast address (FF:FF:FF:FF:FF:FF).
     */
    fun isBroadcast(): Boolean = normalize().uppercase() == "FF:FF:FF:FF:FF:FF"

    /**
     * Checks if this MAC address is a multicast address (least significant bit of first byte is 1).
     */
    fun isMulticast(): Boolean {
        val firstByte = normalize().substring(0, 2).toInt(16)
        return (firstByte and 0x01) != 0
    }

    /**
     * Checks if this MAC address is locally administered (second least significant bit of first byte is 1).
     */
    fun isLocallyAdministered(): Boolean {
        val firstByte = normalize().substring(0, 2).toInt(16)
        return (firstByte and 0x02) != 0
    }
}
