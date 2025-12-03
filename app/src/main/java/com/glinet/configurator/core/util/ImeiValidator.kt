package com.glinet.configurator.core.util

/**
 * Validates IMEI (International Mobile Equipment Identity) numbers.
 *
 * This utility provides methods to validate IMEI numbers using the Luhn algorithm
 * and other IMEI standards.
 */
object ImeiValidator {

    private const val MIN_IMEI_LENGTH = 14
    private const val MAX_IMEI_LENGTH = 16

    /**
     * Validates an IMEI number using the Luhn algorithm.
     *
     * @param imei The IMEI number to validate (15-16 digits typically)
     * @return True if the IMEI is valid, false otherwise
     */
    fun isValidImei(imei: String): Boolean {
        // Remove any non-digit characters
        val cleanImei = imei.replace(Regex("[^0-9]"), "")

        // Check length
        if (cleanImei.length < MIN_IMEI_LENGTH || cleanImei.length > MAX_IMEI_LENGTH) {
            return false
        }

        // Validate using Luhn algorithm
        return validateLuhn(cleanImei)
    }

    /**
     * Validates an IMEI number and returns detailed validation result.
     *
     * @param imei The IMEI number to validate
     * @return ImeiValidationResult containing validation details
     */
    fun validateImeiDetailed(imei: String): ImeiValidationResult {
        val cleanImei = imei.replace(Regex("[^0-9]"), "")

        return when {
            cleanImei.isEmpty() -> ImeiValidationResult(
                isValid = false,
                reason = "IMEI cannot be empty"
            )
            cleanImei.length < MIN_IMEI_LENGTH -> ImeiValidationResult(
                isValid = false,
                reason = "IMEI too short (minimum $MIN_IMEI_LENGTH digits)"
            )
            cleanImei.length > MAX_IMEI_LENGTH -> ImeiValidationResult(
                isValid = false,
                reason = "IMEI too long (maximum $MAX_IMEI_LENGTH digits)"
            )
            !cleanImei.all { it.isDigit() } -> ImeiValidationResult(
                isValid = false,
                reason = "IMEI contains non-digit characters"
            )
            !validateLuhn(cleanImei) -> ImeiValidationResult(
                isValid = false,
                reason = "IMEI failed Luhn checksum validation"
            )
            else -> ImeiValidationResult(
                isValid = true,
                reason = "Valid IMEI",
                imei = cleanImei,
                tac = cleanImei.take(8),
                serialNumber = cleanImei.substring(8, 14),
                checkDigit = cleanImei.last().digitToInt()
            )
        }
    }

    /**
     * Generates a valid IMEI number (for testing purposes).
     *
     * @param tac Optional TAC (Type Allocation Code) to use (8 digits)
     * @return A valid IMEI number
     */
    fun generateValidImei(tac: String? = null): String {
        val tacValue = tac ?: "35" + (10000 until 100000).random().toString()

        if (tacValue.length != 8) {
            throw IllegalArgumentException("TAC must be 8 digits")
        }

        // Generate random serial number (6 digits)
        val serialNumber = (100000 until 1000000).random().toString()

        // Combine TAC + Serial Number (14 digits)
        val imei14 = tacValue + serialNumber

        // Calculate check digit using Luhn algorithm
        val checkDigit = calculateLuhnCheckDigit(imei14)

        return imei14 + checkDigit
    }

    /**
     * Extracts TAC (Type Allocation Code) from an IMEI number.
     *
     * @param imei The IMEI number
     * @return The TAC (first 8 digits) or null if IMEI is invalid
     */
    fun extractTac(imei: String): String? {
        if (!isValidImei(imei)) {
            return null
        }

        val cleanImei = imei.replace(Regex("[^0-9]"), "")
        return cleanImei.take(8)
    }

    /**
     * Extracts serial number from an IMEI number.
     *
     * @param imei The IMEI number
     * @return The serial number (digits 8-14) or null if IMEI is invalid
     */
    fun extractSerialNumber(imei: String): String? {
        if (!isValidImei(imei)) {
            return null
        }

        val cleanImei = imei.replace(Regex("[^0-9]"), "")
        return cleanImei.substring(8, minOf(14, cleanImei.length))
    }

    /**
     * Extracts check digit from an IMEI number.
     *
     * @param imei The IMEI number
     * @return The check digit or null if IMEI is invalid
     */
    fun extractCheckDigit(imei: String): Int? {
        if (!isValidImei(imei)) {
            return null
        }

        val cleanImei = imei.replace(Regex("[^0-9]"), "")
        return cleanImei.last().digitToInt()
    }

    /**
     * Formats an IMEI number for display.
     *
     * @param imei The IMEI number
     * @param format The format pattern: "standard" (15 digits), "extended" (16 digits with check digit)
     * @return The formatted IMEI or null if input is invalid
     */
    fun formatImei(imei: String, format: String = "standard"): String? {
        if (!isValidImei(imei)) {
            return null
        }

        val cleanImei = imei.replace(Regex("[^0-9]"), "")

        return when (format.lowercase()) {
            "standard" -> cleanImei.take(15) // IMEI-15
            "extended" -> cleanImei.take(16) // IMEI-16
            "grouped" -> cleanImei.take(15).chunked(5).joinToString(" ")
            else -> null
        }
    }

    /**
     * Validates that an IMEI matches a specific TAC (vendor).
     *
     * @param imei The IMEI number
     * @param expectedTac The expected TAC value
     * @return True if IMEI is valid and matches the TAC
     */
    fun validateImeiForTac(imei: String, expectedTac: String): Boolean {
        if (!isValidImei(imei)) {
            return false
        }

        val cleanExpectedTac = expectedTac.replace(Regex("[^0-9]"), "")
        val extractedTac = extractTac(imei)

        return extractedTac == cleanExpectedTac
    }

    /**
     * Checks if an IMEI number matches a range (for batch validation).
     *
     * @param imei The IMEI number
     * @param minTac Minimum TAC value (inclusive)
     * @param maxTac Maximum TAC value (inclusive)
     * @return True if IMEI is valid and TAC is in range
     */
    fun isImeiInTacRange(imei: String, minTac: String, maxTac: String): Boolean {
        if (!isValidImei(imei)) {
            return false
        }

        val extractedTac = extractTac(imei) ?: return false
        val cleanMinTac = minTac.replace(Regex("[^0-9]"), "")
        val cleanMaxTac = maxTac.replace(Regex("[^0-9]"), "")

        return extractedTac.toLongOrNull() ?: 0 in cleanMinTac.toLong()..cleanMaxTac.toLong()
    }

    /**
     * Converts IMEI to check digit format.
     *
     * @param imei14 The 14-digit IMEI (without check digit)
     * @return The full 15-digit IMEI with check digit
     * @throws IllegalArgumentException if input is not 14 digits
     */
    fun addCheckDigitToImei(imei14: String): String {
        val cleanImei = imei14.replace(Regex("[^0-9]"), "")

        if (cleanImei.length != 14) {
            throw IllegalArgumentException("IMEI must be exactly 14 digits (without check digit)")
        }

        val checkDigit = calculateLuhnCheckDigit(cleanImei)
        return cleanImei + checkDigit
    }

    // Private helper methods

    private fun validateLuhn(number: String): Boolean {
        if (!number.all { it.isDigit() }) {
            return false
        }

        var sum = 0
        var isEven = false

        for (i in number.length - 1 downTo 0) {
            var digit = number[i].digitToInt()

            if (isEven) {
                digit *= 2
                if (digit > 9) {
                    digit -= 9
                }
            }

            sum += digit
            isEven = !isEven
        }

        return sum % 10 == 0
    }

    private fun calculateLuhnCheckDigit(number: String): Int {
        val digits = number.map { it.digitToInt() }
        var sum = 0
        var isEven = false

        for (i in digits.size - 1 downTo 0) {
            var digit = digits[i]

            if (isEven) {
                digit *= 2
                if (digit > 9) {
                    digit -= 9
                }
            }

            sum += digit
            isEven = !isEven
        }

        return (10 - (sum % 10)) % 10
    }

    /**
     * Data class for detailed IMEI validation result.
     */
    data class ImeiValidationResult(
        val isValid: Boolean,
        val reason: String,
        val imei: String? = null,
        val tac: String? = null,
        val serialNumber: String? = null,
        val checkDigit: Int? = null
    )
}
