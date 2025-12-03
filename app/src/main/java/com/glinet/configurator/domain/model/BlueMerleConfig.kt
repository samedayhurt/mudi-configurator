package com.glinet.configurator.domain.model

/**
 * Represents the method used to change the IMEI on BlueMerle modem.
 */
enum class ImeiChangeMethod {
    /**
     * Change IMEI using shell commands
     */
    SHELL,

    /**
     * Change IMEI using AT commands
     */
    AT_COMMAND,

    /**
     * Change IMEI using QMI protocol
     */
    QMI,

    /**
     * Change IMEI using MBIM protocol
     */
    MBIM
}

/**
 * Represents the status of the BlueMerle modem.
 */
enum class ModemStatus {
    /**
     * Modem is connected
     */
    CONNECTED,

    /**
     * Modem is disconnected
     */
    DISCONNECTED,

    /**
     * Modem is searching for network
     */
    SEARCHING,

    /**
     * Modem is registering
     */
    REGISTERING,

    /**
     * Modem status is unknown
     */
    UNKNOWN
}

/**
 * Represents the signal strength of the BlueMerle modem.
 */
data class SignalStrength(
    val rssi: Int = -120,
    val rsrq: Int = -20,
    val rsrp: Int = -140,
    val sinr: Int = -20
) {
    init {
        require(rssi in -120..-25) { "RSSI must be between -120 and -25, got $rssi" }
        require(rsrq in -20..0) { "RSRQ must be between -20 and 0, got $rsrq" }
        require(rsrp in -140..-44) { "RSRP must be between -140 and -44, got $rsrp" }
        require(sinr in -20..40) { "SINR must be between -20 and 40, got $sinr" }
    }

    /**
     * Returns the signal strength as a percentage (0-100).
     */
    fun getSignalPercentage(): Int {
        return ((rssi + 120) * 100 / 95).coerceIn(0, 100)
    }

    /**
     * Returns a human-readable description of the signal strength.
     */
    fun getDescription(): String = when (getSignalPercentage()) {
        in 0..20 -> "Very Weak"
        in 21..40 -> "Weak"
        in 41..60 -> "Fair"
        in 61..80 -> "Good"
        in 81..100 -> "Excellent"
        else -> "Unknown"
    }
}

/**
 * Represents network information for the BlueMerle modem.
 *
 * @param mcc Mobile Country Code
 * @param mnc Mobile Network Code
 * @param operatorName Name of the operator
 * @param networkType The type of network (2G, 3G, 4G LTE, 5G, etc.)
 * @param cellId The current cell ID
 * @param trackingAreaCode The tracking area code (for LTE)
 */
data class NetworkInfo(
    val mcc: String = "",
    val mnc: String = "",
    val operatorName: String = "",
    val networkType: String = "Unknown",
    val cellId: String = "",
    val trackingAreaCode: String = ""
)

/**
 * Represents the complete BlueMerle modem configuration.
 *
 * @param imei The International Mobile Equipment Identity
 * @param imsi The International Mobile Subscriber Identity
 * @param phoneNumber The phone number assigned to the SIM
 * @param iccId The Integrated Circuit Card Identity (SIM card ID)
 * @param firmwareVersion The modem firmware version
 * @param hardwareVersion The modem hardware version
 * @param manufacturer The modem manufacturer
 * @param model The modem model
 * @param imeiChangeMethod The method to use for changing IMEI
 * @param allowImeiChange Whether changing IMEI is allowed
 * @param autoConnect Whether to auto-connect the modem
 * @param apnSettings The APN settings for data connection
 * @param signalStrength Current signal strength
 * @param networkInfo Current network information
 * @param modemStatus Current modem status
 */
data class BlueMerleConfig(
    val imei: String = "",
    val imsi: String = "",
    val phoneNumber: String = "",
    val iccId: String = "",
    val firmwareVersion: String = "",
    val hardwareVersion: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val imeiChangeMethod: ImeiChangeMethod = ImeiChangeMethod.SHELL,
    val allowImeiChange: Boolean = false,
    val autoConnect: Boolean = true,
    val apnSettings: String = "internet",
    val signalStrength: SignalStrength = SignalStrength(),
    val networkInfo: NetworkInfo = NetworkInfo(),
    val modemStatus: ModemStatus = ModemStatus.UNKNOWN
) {
    init {
        require(imei.isEmpty() || imei.length == 15) { "IMEI must be 15 digits, got ${imei.length}" }
        require(imsi.isEmpty() || imsi.length == 15) { "IMSI must be 15 digits, got ${imsi.length}" }
    }

    /**
     * Validates that the IMEI is in a valid format.
     *
     * @param imei The IMEI to validate
     * @return true if the IMEI is valid
     */
    fun isValidImei(imei: String): Boolean {
        if (imei.length != 15) return false
        if (!imei.all { it.isDigit() }) return false
        // Luhn algorithm check
        var sum = 0
        var isSecond = false
        for (i in imei.length - 1 downTo 0) {
            var digit = imei[i].digitToInt()
            if (isSecond) {
                digit *= 2
                if (digit > 9) {
                    digit -= 9
                }
            }
            sum += digit
            isSecond = !isSecond
        }
        return sum % 10 == 0
    }

    /**
     * Checks if the modem is currently connected.
     */
    fun isConnected(): Boolean = modemStatus == ModemStatus.CONNECTED

    /**
     * Checks if the modem is currently searching for a network.
     */
    fun isSearching(): Boolean = modemStatus == ModemStatus.SEARCHING

    /**
     * Returns a human-readable description of the current status.
     */
    fun getStatusDescription(): String = when (modemStatus) {
        ModemStatus.CONNECTED -> "Connected - ${networkInfo.networkType} (${networkInfo.operatorName})"
        ModemStatus.DISCONNECTED -> "Disconnected"
        ModemStatus.SEARCHING -> "Searching for network..."
        ModemStatus.REGISTERING -> "Registering to network..."
        ModemStatus.UNKNOWN -> "Unknown status"
    }

    /**
     * Returns the device identifier combining manufacturer and model.
     */
    fun getDeviceIdentifier(): String {
        return if (manufacturer.isNotEmpty() && model.isNotEmpty()) {
            "$manufacturer $model"
        } else {
            "Unknown Device"
        }
    }

    /**
     * Returns a string representation of the BlueMerle configuration.
     */
    override fun toString(): String {
        return "BlueMerleConfig(device=$manufacturer $model, imei=$imei, status=$modemStatus, signal=${signalStrength.getDescription()})"
    }
}
