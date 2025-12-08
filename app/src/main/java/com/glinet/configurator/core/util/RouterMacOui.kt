package com.glinet.configurator.core.util

import kotlin.random.Random

/**
 * Represents a MAC address OUI (Organizationally Unique Identifier) for router/AP manufacturers.
 *
 * @param oui The 3-byte OUI prefix (e.g., "00:1A:2B")
 * @param vendor The vendor/manufacturer name
 * @param description Optional description of device types
 */
data class MacOui(
    val oui: String,
    val vendor: String,
    val description: String = ""
)

/**
 * Collection of MAC OUIs from legitimate router and access point manufacturers.
 *
 * These OUIs are used to generate realistic MAC addresses that blend in
 * with common network equipment.
 */
object RouterMacOui {

    /**
     * List of OUIs from major router/AP manufacturers.
     * Sources: IEEE OUI registry, manufacturer documentation
     */
    val ouiList = listOf(
        // Cisco Systems
        MacOui("00:1A:2F", "Cisco Systems", "Enterprise routers/switches"),
        MacOui("00:1B:0D", "Cisco Systems", "Wireless access points"),
        MacOui("00:1C:58", "Cisco Systems", "Small business routers"),
        MacOui("00:22:55", "Cisco Systems", "Linksys consumer routers"),
        MacOui("00:25:9C", "Cisco-Linksys", "Consumer wireless"),
        MacOui("68:7F:74", "Cisco-Linksys", "Consumer routers"),

        // Ubiquiti Networks
        MacOui("00:27:22", "Ubiquiti Networks", "UniFi access points"),
        MacOui("04:18:D6", "Ubiquiti Networks", "UniFi switches/APs"),
        MacOui("24:5A:4C", "Ubiquiti Networks", "EdgeRouter/UniFi"),
        MacOui("44:D9:E7", "Ubiquiti Networks", "UniFi devices"),
        MacOui("68:72:51", "Ubiquiti Networks", "UniFi access points"),
        MacOui("74:83:C2", "Ubiquiti Networks", "UniFi Dream Machine"),
        MacOui("78:8A:20", "Ubiquiti Networks", "UniFi devices"),
        MacOui("80:2A:A8", "Ubiquiti Networks", "UniFi access points"),
        MacOui("F0:9F:C2", "Ubiquiti Networks", "UniFi devices"),
        MacOui("FC:EC:DA", "Ubiquiti Networks", "UniFi access points"),

        // TP-Link
        MacOui("00:1D:0F", "TP-Link", "Consumer routers"),
        MacOui("14:CC:20", "TP-Link", "Wireless routers"),
        MacOui("30:B5:C2", "TP-Link", "Consumer routers"),
        MacOui("50:C7:BF", "TP-Link", "Wireless devices"),
        MacOui("54:C8:0F", "TP-Link", "Routers/extenders"),
        MacOui("60:E3:27", "TP-Link", "Wireless routers"),
        MacOui("64:66:B3", "TP-Link", "Consumer routers"),
        MacOui("94:D9:B3", "TP-Link", "Wireless routers"),
        MacOui("B0:4E:26", "TP-Link", "Routers/access points"),
        MacOui("C0:E4:2D", "TP-Link", "Consumer routers"),
        MacOui("EC:08:6B", "TP-Link", "Wireless devices"),

        // Netgear
        MacOui("00:14:6C", "Netgear", "Consumer routers"),
        MacOui("00:1E:2A", "Netgear", "Wireless routers"),
        MacOui("00:1F:33", "Netgear", "Nighthawk routers"),
        MacOui("20:E5:2A", "Netgear", "Orbi mesh systems"),
        MacOui("28:C6:8E", "Netgear", "Consumer routers"),
        MacOui("44:94:FC", "Netgear", "Wireless routers"),
        MacOui("6C:B0:CE", "Netgear", "Nighthawk routers"),
        MacOui("84:1B:5E", "Netgear", "Consumer routers"),
        MacOui("9C:3D:CF", "Netgear", "Wireless access points"),
        MacOui("A0:63:91", "Netgear", "Nighthawk/Orbi"),
        MacOui("C4:04:15", "Netgear", "Consumer routers"),
        MacOui("E4:F4:C6", "Netgear", "Wireless routers"),

        // ASUS
        MacOui("00:1A:92", "ASUSTek", "Wireless routers"),
        MacOui("00:1E:8C", "ASUSTek", "RT-series routers"),
        MacOui("04:D9:F5", "ASUSTek", "Gaming routers"),
        MacOui("10:C3:7B", "ASUSTek", "RT-series routers"),
        MacOui("14:DD:A9", "ASUSTek", "Wireless routers"),
        MacOui("1C:B7:2C", "ASUSTek", "RT-AX series"),
        MacOui("2C:4D:54", "ASUSTek", "Consumer routers"),
        MacOui("38:D5:47", "ASUSTek", "RT-series routers"),
        MacOui("50:46:5D", "ASUSTek", "Gaming routers"),
        MacOui("74:D0:2B", "ASUSTek", "ZenWiFi mesh"),
        MacOui("AC:9E:17", "ASUSTek", "Wireless routers"),
        MacOui("B0:6E:BF", "ASUSTek", "RT-AX series"),

        // D-Link
        MacOui("00:1B:11", "D-Link", "Consumer routers"),
        MacOui("00:1C:F0", "D-Link", "Wireless routers"),
        MacOui("00:22:B0", "D-Link", "Consumer routers"),
        MacOui("14:D6:4D", "D-Link", "Wireless devices"),
        MacOui("28:10:7B", "D-Link", "Consumer routers"),
        MacOui("34:08:04", "D-Link", "Wireless routers"),
        MacOui("78:54:2E", "D-Link", "Consumer routers"),
        MacOui("84:C9:B2", "D-Link", "Wireless devices"),
        MacOui("B8:A3:86", "D-Link", "Consumer routers"),
        MacOui("C8:D3:A3", "D-Link", "Wireless routers"),

        // Aruba Networks (HPE)
        MacOui("00:0B:86", "Aruba Networks", "Enterprise access points"),
        MacOui("00:1A:1E", "Aruba Networks", "Wireless controllers"),
        MacOui("00:24:6C", "Aruba Networks", "Enterprise APs"),
        MacOui("04:BD:88", "Aruba Networks", "Instant access points"),
        MacOui("18:64:72", "Aruba Networks", "Enterprise wireless"),
        MacOui("24:DE:C6", "Aruba Networks", "Access points"),
        MacOui("40:E3:D6", "Aruba Networks", "Wireless devices"),
        MacOui("6C:F3:7F", "Aruba Networks", "Enterprise APs"),
        MacOui("9C:1C:12", "Aruba Networks", "Access points"),
        MacOui("D8:C7:C8", "Aruba Networks", "Instant APs"),

        // Ruckus Wireless
        MacOui("00:13:92", "Ruckus Wireless", "Enterprise APs"),
        MacOui("00:22:7F", "Ruckus Wireless", "ZoneFlex APs"),
        MacOui("00:25:C4", "Ruckus Wireless", "Wireless controllers"),
        MacOui("58:B6:33", "Ruckus Wireless", "Enterprise APs"),
        MacOui("74:91:1A", "Ruckus Wireless", "ZoneFlex APs"),
        MacOui("AC:3D:75", "Ruckus Wireless", "Enterprise wireless"),
        MacOui("C4:10:8A", "Ruckus Wireless", "Access points"),

        // MikroTik
        MacOui("00:0C:42", "MikroTik", "RouterBOARD"),
        MacOui("18:FD:74", "MikroTik", "RouterOS devices"),
        MacOui("48:8F:5A", "MikroTik", "RouterBOARD"),
        MacOui("4C:5E:0C", "MikroTik", "Wireless devices"),
        MacOui("64:D1:54", "MikroTik", "RouterBOARD"),
        MacOui("6C:3B:6B", "MikroTik", "RouterOS devices"),
        MacOui("74:4D:28", "MikroTik", "RouterBOARD"),
        MacOui("B8:69:F4", "MikroTik", "RouterOS devices"),
        MacOui("CC:2D:E0", "MikroTik", "RouterBOARD"),
        MacOui("D4:01:C3", "MikroTik", "Wireless devices"),
        MacOui("E4:8D:8C", "MikroTik", "RouterBOARD"),

        // GL.iNet
        MacOui("94:83:C4", "GL.iNet", "Travel routers"),
        MacOui("E4:95:6E", "GL.iNet", "OpenWrt routers"),

        // Juniper Networks
        MacOui("00:05:85", "Juniper Networks", "Enterprise routers"),
        MacOui("00:10:DB", "Juniper Networks", "Network equipment"),
        MacOui("00:12:1E", "Juniper Networks", "Switches/routers"),
        MacOui("00:14:F6", "Juniper Networks", "Enterprise devices"),
        MacOui("00:19:E2", "Juniper Networks", "Network equipment"),
        MacOui("00:21:59", "Juniper Networks", "Enterprise routers"),
        MacOui("00:23:9C", "Juniper Networks", "Switches"),
        MacOui("2C:21:31", "Juniper Networks", "Enterprise devices"),
        MacOui("40:A6:77", "Juniper Networks", "Mist APs"),
        MacOui("54:E0:32", "Juniper Networks", "Network equipment"),
        MacOui("78:FE:3D", "Juniper Networks", "Enterprise devices"),
        MacOui("88:E0:F3", "Juniper Networks", "Switches/routers"),
        MacOui("F4:CC:55", "Juniper Networks", "Mist access points"),

        // Fortinet
        MacOui("00:09:0F", "Fortinet", "FortiGate firewalls"),
        MacOui("00:90:0B", "Fortinet", "FortiAP access points"),
        MacOui("08:5B:0E", "Fortinet", "FortiGate devices"),
        MacOui("70:4C:A5", "Fortinet", "FortiAP wireless"),
        MacOui("90:6C:AC", "Fortinet", "FortiGate/FortiAP"),

        // Synology
        MacOui("00:11:32", "Synology", "Router/NAS"),

        // Buffalo
        MacOui("00:1D:73", "Buffalo", "AirStation routers"),
        MacOui("00:24:A5", "Buffalo", "Wireless routers"),
        MacOui("10:6F:3F", "Buffalo", "Consumer routers"),
        MacOui("4C:E6:76", "Buffalo", "AirStation devices"),
        MacOui("DC:FB:02", "Buffalo", "Wireless routers"),

        // EnGenius
        MacOui("00:02:6F", "EnGenius", "Access points"),
        MacOui("88:DC:96", "EnGenius", "Wireless APs"),
        MacOui("C4:12:F5", "EnGenius", "Enterprise APs"),

        // Cambium Networks
        MacOui("00:04:56", "Cambium Networks", "PMP/ePMP"),
        MacOui("58:C1:7A", "Cambium Networks", "cnPilot APs"),
        MacOui("B4:C7:99", "Cambium Networks", "Enterprise wireless")
    )

    /**
     * Get all unique vendors from the OUI list.
     */
    val vendors: List<String>
        get() = ouiList.map { it.vendor }.distinct().sorted()

    /**
     * Get OUIs for a specific vendor.
     */
    fun getOuisForVendor(vendor: String): List<MacOui> {
        return ouiList.filter { it.vendor.equals(vendor, ignoreCase = true) }
    }

    /**
     * Generate a random MAC address using a random OUI from the list.
     *
     * @return A randomly generated MAC address string (format: XX:XX:XX:XX:XX:XX)
     */
    fun generateRandomMac(): String {
        val oui = ouiList.random()
        return generateMacWithOui(oui.oui)
    }

    /**
     * Generate a random MAC address using an OUI from a specific vendor.
     *
     * @param vendor The vendor name to use
     * @return A randomly generated MAC address string, or null if vendor not found
     */
    fun generateRandomMacForVendor(vendor: String): String? {
        val vendorOuis = getOuisForVendor(vendor)
        if (vendorOuis.isEmpty()) return null

        val oui = vendorOuis.random()
        return generateMacWithOui(oui.oui)
    }

    /**
     * Generate a MAC address with a specific OUI prefix.
     *
     * @param oui The OUI prefix (format: XX:XX:XX)
     * @return A complete MAC address string
     */
    fun generateMacWithOui(oui: String): String {
        val nicBytes = ByteArray(3)
        Random.nextBytes(nicBytes)

        // Ensure the second nibble of first byte indicates locally administered
        // Actually, for spoofing we want to look like real vendor hardware,
        // so we keep the OUI as-is (globally unique)

        val nicPart = nicBytes.joinToString(":") { byte ->
            String.format("%02X", byte.toInt() and 0xFF)
        }

        return "$oui:$nicPart"
    }

    /**
     * Validate if a MAC address format is correct.
     *
     * @param mac The MAC address to validate
     * @return True if format is valid
     */
    fun isValidMacFormat(mac: String): Boolean {
        val pattern = Regex("^([0-9A-Fa-f]{2}[:-]){5}([0-9A-Fa-f]{2})$")
        return pattern.matches(mac)
    }

    /**
     * Get the vendor name for a given MAC address.
     *
     * @param mac The MAC address to lookup
     * @return The vendor name, or "Unknown" if not found
     */
    fun getVendorForMac(mac: String): String {
        val normalizedMac = mac.uppercase().replace("-", ":")
        val oui = normalizedMac.substring(0, 8)

        return ouiList.find { it.oui.uppercase() == oui }?.vendor ?: "Unknown"
    }

    /**
     * Generate multiple related MAC addresses from the same OUI prefix.
     * Each MAC will share the same vendor OUI but have unique NIC portions.
     *
     * This is useful for generating MAC addresses for different interfaces
     * (WAN, 2.4GHz radio, 5GHz radio) that should appear to come from the
     * same hardware manufacturer but are distinct addresses.
     *
     * @param vendor The vendor name to use for the OUI
     * @param count The number of MAC addresses to generate
     * @return List of unique MAC addresses sharing the same OUI
     */
    fun generateRelatedMacs(vendor: String, count: Int): List<String> {
        val vendorOuis = getOuisForVendor(vendor)
        if (vendorOuis.isEmpty()) {
            // Fallback to random OUI if vendor not found
            val randomOui = ouiList.random()
            return generateRelatedMacsWithOui(randomOui.oui, count)
        }

        // Use a random OUI from the vendor's list
        val oui = vendorOuis.random()
        return generateRelatedMacsWithOui(oui.oui, count)
    }

    /**
     * Generate multiple related MAC addresses with a specific OUI prefix.
     *
     * @param oui The OUI prefix (format: XX:XX:XX)
     * @param count The number of MAC addresses to generate
     * @return List of unique MAC addresses sharing the same OUI
     */
    private fun generateRelatedMacsWithOui(oui: String, count: Int): List<String> {
        val macs = mutableSetOf<String>()

        // Generate unique MACs until we have the required count
        while (macs.size < count) {
            val mac = generateMacWithOui(oui)
            macs.add(mac)
        }

        return macs.toList()
    }
}
