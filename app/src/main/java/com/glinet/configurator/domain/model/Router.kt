package com.glinet.configurator.domain.model

/**
 * Represents a GL-iNet router model.
 */
enum class RouterModel {
    /**
     * GL-MT300N-V2 Model - A compact portable router
     */
    MT300N_V2,

    /**
     * GL-AR150 Model - A mini travel router
     */
    AR150,

    /**
     * GL-AR750 Model - An AC750 dual-band router
     */
    AR750,

    /**
     * GL-AR750S Model - Enhanced AC750 dual-band router
     */
    AR750S,

    /**
     * GL-B1300 Model - An AC1300 dual-band router
     */
    B1300,

    /**
     * GL-MT1300 Model - A Beryl travel router
     */
    MT1300,

    /**
     * GL-AX1800 Model - An AX1800 WiFi 6 router
     */
    AX1800,

    /**
     * GL-X3000 Model - An AX3000 WiFi 6 router
     */
    X3000,

    /**
     * GL-XE300 Model - A wireless extender
     */
    XE300,

    /**
     * GL-S200 Model - A 4G LTE router
     */
    S200,

    /**
     * Unknown or custom router model
     */
    UNKNOWN
}

/**
 * Represents information about a GL-iNet router.
 *
 * @param model The router model
 * @param ipAddress The IP address of the router (default is 192.168.8.1)
 * @param hostname The hostname of the router
 * @param firmwareVersion The current firmware version installed
 * @param hardwareVersion The hardware version of the router
 * @param serialNumber The serial number of the router
 * @param isOnline Whether the router is currently online and reachable
 * @param isLocked Whether the router requires authentication
 */
data class Router(
    val model: RouterModel,
    val ipAddress: String = "192.168.8.1",
    val hostname: String = "",
    val firmwareVersion: String = "",
    val hardwareVersion: String = "",
    val serialNumber: String = "",
    val isOnline: Boolean = false,
    val isLocked: Boolean = true
) {
    init {
        require(ipAddress.isNotEmpty()) { "IP address must not be empty" }
        require(hostname.isNotEmpty()) { "Hostname must not be empty" }
    }

    /**
     * Returns the router's display name, preferring hostname over model.
     */
    fun getDisplayName(): String = if (hostname.isNotEmpty()) hostname else model.name

    /**
     * Returns a formatted string representation of the router.
     */
    override fun toString(): String = "Router(model=$model, hostname=$hostname, ip=$ipAddress, online=$isOnline)"
}
