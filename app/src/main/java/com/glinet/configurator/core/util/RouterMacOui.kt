package com.glinet.configurator.core.util

import java.security.SecureRandom
import kotlin.random.asKotlinRandom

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

    private val random = SecureRandom().asKotlinRandom()

    /**
     * List of OUIs from client devices (phones, tablets, laptops).
     * These are useful for WAN MAC addresses to bypass hotel/captive portal restrictions.
     * Sources: IEEE OUI registry, manufacturer documentation
     */
    val clientDeviceOuiList = listOf(
        // Apple (iPhone, iPad, MacBook, iMac, etc.)
        MacOui("00:1C:B3", "Apple", "iPhone/iPad"),
        MacOui("00:25:00", "Apple", "iPhone/MacBook"),
        MacOui("00:3E:E1", "Apple", "iPhone/iPad"),
        MacOui("00:50:E4", "Apple", "MacBook/iMac"),
        MacOui("00:61:71", "Apple", "iPhone/iPad"),
        MacOui("00:88:65", "Apple", "MacBook/iMac"),
        MacOui("00:CD:FE", "Apple", "iPhone/iPad"),
        MacOui("04:26:65", "Apple", "iPhone/iPad"),
        MacOui("04:48:9A", "Apple", "iPhone/iPad"),
        MacOui("08:66:98", "Apple", "iPhone/iPad"),
        MacOui("0C:3E:9F", "Apple", "iPhone/iPad"),
        MacOui("10:9A:DD", "Apple", "iPhone/iPad"),
        MacOui("14:10:9F", "Apple", "iPhone/iPad"),
        MacOui("14:20:5E", "Apple", "iPhone/iPad"),
        MacOui("14:7D:DA", "Apple", "iPhone/iPad"),
        MacOui("18:20:32", "Apple", "iPhone/iPad"),
        MacOui("1C:91:48", "Apple", "iPhone/iPad"),
        MacOui("20:C9:D0", "Apple", "iPhone/iPad"),
        MacOui("24:A0:74", "Apple", "iPhone/iPad"),
        MacOui("28:E1:4C", "Apple", "MacBook/iMac"),
        MacOui("3C:06:30", "Apple", "iPhone/iPad"),
        MacOui("3C:D0:F8", "Apple", "iPhone/iPad"),
        MacOui("40:4D:7F", "Apple", "iPhone/iPad"),
        MacOui("40:B3:95", "Apple", "iPhone/iPad"),
        MacOui("44:00:10", "Apple", "iPhone/iPad"),
        MacOui("48:60:BC", "Apple", "iPhone/iPad"),
        MacOui("4C:7C:5F", "Apple", "iPhone/iPad"),
        MacOui("50:32:37", "Apple", "iPhone/iPad"),
        MacOui("54:26:96", "Apple", "iPhone/iPad"),
        MacOui("54:72:4F", "Apple", "iPhone/iPad"),
        MacOui("58:55:CA", "Apple", "iPhone/iPad"),
        MacOui("5C:59:48", "Apple", "iPhone/iPad"),
        MacOui("5C:95:AE", "Apple", "iPhone/iPad"),
        MacOui("60:33:4B", "Apple", "iPhone/iPad"),
        MacOui("60:69:44", "Apple", "iPhone/iPad"),
        MacOui("60:F8:1D", "Apple", "iPhone/iPad"),
        MacOui("64:20:0C", "Apple", "iPhone/iPad"),
        MacOui("64:76:BA", "Apple", "iPhone/iPad"),
        MacOui("64:A3:CB", "Apple", "iPhone/iPad"),
        MacOui("68:A8:6D", "Apple", "MacBook/iMac"),
        MacOui("6C:70:9F", "Apple", "iPhone/iPad"),
        MacOui("70:CD:60", "Apple", "iPhone/iPad"),
        MacOui("70:DE:E2", "Apple", "iPhone/iPad"),
        MacOui("74:E1:B6", "Apple", "iPhone/iPad"),
        MacOui("78:31:C1", "Apple", "iPhone/iPad"),
        MacOui("78:7B:8A", "Apple", "iPhone/iPad"),
        MacOui("7C:01:91", "Apple", "iPhone/iPad"),
        MacOui("7C:6D:F8", "Apple", "iPhone/iPad"),
        MacOui("80:BE:05", "Apple", "iPhone/iPad"),
        MacOui("80:D6:05", "Apple", "iPhone/iPad"),
        MacOui("84:38:35", "Apple", "iPhone/iPad"),
        MacOui("84:78:8B", "Apple", "iPhone/iPad"),
        MacOui("84:89:AD", "Apple", "iPhone/iPad"),
        MacOui("88:66:5A", "Apple", "iPhone/iPad"),
        MacOui("88:E8:7F", "Apple", "iPhone/iPad"),
        MacOui("8C:00:6D", "Apple", "iPhone/iPad"),
        MacOui("8C:85:90", "Apple", "iPhone/iPad"),
        MacOui("90:27:E4", "Apple", "iPhone/iPad"),
        MacOui("90:8D:6C", "Apple", "iPhone/iPad"),
        MacOui("94:E9:6A", "Apple", "iPhone/iPad"),
        MacOui("98:F0:AB", "Apple", "iPhone/iPad"),
        MacOui("9C:04:EB", "Apple", "iPhone/iPad"),
        MacOui("9C:20:7B", "Apple", "iPhone/iPad"),
        MacOui("A0:99:9B", "Apple", "iPhone/iPad"),
        MacOui("A4:5E:60", "Apple", "iPhone/iPad"),
        MacOui("A4:B1:97", "Apple", "iPhone/iPad"),
        MacOui("A8:5C:2C", "Apple", "iPhone/iPad"),
        MacOui("A8:66:7F", "Apple", "iPhone/iPad"),
        MacOui("A8:8E:24", "Apple", "iPhone/iPad"),
        MacOui("AC:1F:74", "Apple", "MacBook/iMac"),
        MacOui("AC:7F:3E", "Apple", "iPhone/iPad"),
        MacOui("AC:87:A3", "Apple", "MacBook/iMac"),
        MacOui("B0:34:95", "Apple", "iPhone/iPad"),
        MacOui("B4:F0:AB", "Apple", "iPhone/iPad"),
        MacOui("B8:09:8A", "Apple", "iPhone/iPad"),
        MacOui("B8:5D:0A", "Apple", "iPhone/iPad"),
        MacOui("B8:C7:5D", "Apple", "iPhone/iPad"),
        MacOui("BC:3B:AF", "Apple", "iPhone/iPad"),
        MacOui("BC:9F:EF", "Apple", "iPhone/iPad"),
        MacOui("C0:1A:DA", "Apple", "iPhone/iPad"),
        MacOui("C0:63:94", "Apple", "iPhone/iPad"),
        MacOui("C4:2C:03", "Apple", "MacBook/iMac"),
        MacOui("C8:1E:E7", "Apple", "iPhone/iPad"),
        MacOui("C8:69:CD", "Apple", "MacBook/iMac"),
        MacOui("CC:08:8D", "Apple", "iPhone/iPad"),
        MacOui("CC:25:EF", "Apple", "iPhone/iPad"),
        MacOui("D0:23:DB", "Apple", "MacBook/iMac"),
        MacOui("D0:4F:7E", "Apple", "iPhone/iPad"),
        MacOui("D0:A6:37", "Apple", "iPhone/iPad"),
        MacOui("D4:9A:20", "Apple", "iPhone/iPad"),
        MacOui("D8:30:62", "Apple", "iPhone/iPad"),
        MacOui("D8:BB:2C", "Apple", "MacBook/iMac"),
        MacOui("DC:2B:61", "Apple", "iPhone/iPad"),
        MacOui("E0:B5:2D", "Apple", "iPhone/iPad"),
        MacOui("E0:F8:47", "Apple", "iPhone/iPad"),
        MacOui("E4:25:E7", "Apple", "iPhone/iPad"),
        MacOui("E8:06:88", "Apple", "iPhone/iPad"),
        MacOui("E8:80:2E", "Apple", "iPhone/iPad"),
        MacOui("EC:85:2F", "Apple", "MacBook/iMac"),
        MacOui("F0:18:98", "Apple", "MacBook/iMac"),
        MacOui("F0:B4:79", "Apple", "iPhone/iPad"),
        MacOui("F4:0F:24", "Apple", "iPhone/iPad"),
        MacOui("F4:5C:89", "Apple", "iPhone/iPad"),
        MacOui("F8:1E:DF", "Apple", "MacBook/iMac"),

        // Samsung Galaxy phones and tablets
        MacOui("00:12:FB", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:13:77", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:15:99", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:16:32", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:17:C9", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:18:AF", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:1A:8A", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:1D:25", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:1D:F6", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:23:39", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:23:D6", "Samsung", "Galaxy phone/tablet"),
        MacOui("00:26:37", "Samsung", "Galaxy phone/tablet"),
        MacOui("04:FE:31", "Samsung", "Galaxy phone/tablet"),
        MacOui("08:08:C2", "Samsung", "Galaxy phone/tablet"),
        MacOui("0C:14:20", "Samsung", "Galaxy phone/tablet"),
        MacOui("10:30:47", "Samsung", "Galaxy phone/tablet"),
        MacOui("10:77:B1", "Samsung", "Galaxy phone/tablet"),
        MacOui("14:11:3F", "Samsung", "Galaxy phone/tablet"),
        MacOui("18:22:7E", "Samsung", "Galaxy phone/tablet"),
        MacOui("1C:5A:3E", "Samsung", "Galaxy phone/tablet"),
        MacOui("20:13:E0", "Samsung", "Galaxy phone/tablet"),
        MacOui("20:64:32", "Samsung", "Galaxy phone/tablet"),
        MacOui("24:DA:11", "Samsung", "Galaxy phone/tablet"),
        MacOui("28:39:5E", "Samsung", "Galaxy phone/tablet"),
        MacOui("2C:44:01", "Samsung", "Galaxy phone/tablet"),
        MacOui("30:19:66", "Samsung", "Galaxy phone/tablet"),
        MacOui("34:23:BA", "Samsung", "Galaxy phone/tablet"),
        MacOui("38:0A:94", "Samsung", "Galaxy phone/tablet"),
        MacOui("38:AA:3C", "Samsung", "Galaxy phone/tablet"),
        MacOui("40:0E:85", "Samsung", "Galaxy phone/tablet"),
        MacOui("44:4E:1A", "Samsung", "Galaxy phone/tablet"),
        MacOui("48:5A:3F", "Samsung", "Galaxy phone/tablet"),
        MacOui("4C:BC:A5", "Samsung", "Galaxy phone/tablet"),
        MacOui("50:32:75", "Samsung", "Galaxy phone/tablet"),
        MacOui("50:CC:F8", "Samsung", "Galaxy phone/tablet"),
        MacOui("54:88:0E", "Samsung", "Galaxy phone/tablet"),
        MacOui("58:02:03", "Samsung", "Galaxy phone/tablet"),
        MacOui("5C:0A:5B", "Samsung", "Galaxy phone/tablet"),
        MacOui("60:6B:BD", "Samsung", "Galaxy phone/tablet"),
        MacOui("64:77:91", "Samsung", "Galaxy phone/tablet"),
        MacOui("68:EB:AE", "Samsung", "Galaxy phone/tablet"),
        MacOui("6C:2F:2C", "Samsung", "Galaxy phone/tablet"),
        MacOui("70:5A:0F", "Samsung", "Galaxy phone/tablet"),
        MacOui("74:45:8A", "Samsung", "Galaxy phone/tablet"),
        MacOui("78:1F:DB", "Samsung", "Galaxy phone/tablet"),
        MacOui("78:47:1D", "Samsung", "Galaxy phone/tablet"),
        MacOui("7C:61:66", "Samsung", "Galaxy phone/tablet"),
        MacOui("80:57:19", "Samsung", "Galaxy phone/tablet"),
        MacOui("84:25:DB", "Samsung", "Galaxy phone/tablet"),
        MacOui("88:32:9B", "Samsung", "Galaxy phone/tablet"),
        MacOui("8C:77:12", "Samsung", "Galaxy phone/tablet"),
        MacOui("90:18:7C", "Samsung", "Galaxy phone/tablet"),
        MacOui("94:35:0A", "Samsung", "Galaxy phone/tablet"),
        MacOui("A0:07:98", "Samsung", "Galaxy phone/tablet"),
        MacOui("A0:21:95", "Samsung", "Galaxy phone/tablet"),
        MacOui("A4:08:EA", "Samsung", "Galaxy phone/tablet"),
        MacOui("A8:06:00", "Samsung", "Galaxy phone/tablet"),
        MacOui("AC:36:13", "Samsung", "Galaxy phone/tablet"),
        MacOui("B4:07:F9", "Samsung", "Galaxy phone/tablet"),
        MacOui("B8:5E:7B", "Samsung", "Galaxy phone/tablet"),
        MacOui("BC:20:BA", "Samsung", "Galaxy phone/tablet"),
        MacOui("C8:19:F7", "Samsung", "Galaxy phone/tablet"),
        MacOui("CC:3A:61", "Samsung", "Galaxy phone/tablet"),
        MacOui("D0:17:6A", "Samsung", "Galaxy phone/tablet"),
        MacOui("D4:87:D8", "Samsung", "Galaxy phone/tablet"),
        MacOui("D8:57:EF", "Samsung", "Galaxy phone/tablet"),
        MacOui("DC:71:44", "Samsung", "Galaxy phone/tablet"),
        MacOui("E4:92:FB", "Samsung", "Galaxy phone/tablet"),
        MacOui("E8:03:9A", "Samsung", "Galaxy phone/tablet"),
        MacOui("E8:50:8B", "Samsung", "Galaxy phone/tablet"),
        MacOui("EC:1F:72", "Samsung", "Galaxy phone/tablet"),
        MacOui("F0:25:B7", "Samsung", "Galaxy phone/tablet"),
        MacOui("F0:5A:09", "Samsung", "Galaxy phone/tablet"),
        MacOui("F4:09:D8", "Samsung", "Galaxy phone/tablet"),
        MacOui("F4:7B:5E", "Samsung", "Galaxy phone/tablet"),

        // Google Pixel phones
        MacOui("00:9A:CD", "Google", "Pixel phone"),
        MacOui("08:D4:2B", "Google", "Pixel phone"),
        MacOui("38:D2:69", "Google", "Pixel phone"),
        MacOui("40:4E:36", "Google", "Pixel phone"),
        MacOui("54:60:09", "Google", "Pixel phone"),
        MacOui("5C:51:4F", "Google", "Pixel phone"),
        MacOui("60:9A:C1", "Google", "Pixel phone"),
        MacOui("64:CC:2E", "Google", "Pixel phone"),
        MacOui("68:C4:4D", "Google", "Pixel phone"),
        MacOui("6C:CA:0E", "Google", "Pixel phone"),
        MacOui("70:3A:CB", "Google", "Pixel phone"),
        MacOui("78:D9:B9", "Google", "Pixel phone"),
        MacOui("7C:BB:8A", "Google", "Pixel phone"),
        MacOui("84:C7:EA", "Google", "Pixel phone"),
        MacOui("88:6B:6E", "Google", "Pixel phone"),
        MacOui("8C:45:00", "Google", "Pixel phone"),
        MacOui("9C:B6:D0", "Google", "Pixel phone"),
        MacOui("A4:77:33", "Google", "Pixel phone"),
        MacOui("AC:37:43", "Google", "Pixel phone"),
        MacOui("B4:F0:28", "Google", "Pixel phone"),
        MacOui("BC:C6:DB", "Google", "Pixel phone"),
        MacOui("C4:43:8F", "Google", "Pixel phone"),
        MacOui("CC:D2:9B", "Google", "Pixel phone"),
        MacOui("D8:C4:6A", "Google", "Pixel phone"),
        MacOui("DC:0B:34", "Google", "Pixel phone"),
        MacOui("E0:19:1D", "Google", "Pixel phone"),
        MacOui("F8:CF:C5", "Google", "Pixel phone"),

        // OnePlus phones
        MacOui("40:4E:36", "OnePlus", "OnePlus phone"),
        MacOui("5C:51:88", "OnePlus", "OnePlus phone"),
        MacOui("84:A1:3D", "OnePlus", "OnePlus phone"),
        MacOui("AC:37:43", "OnePlus", "OnePlus phone"),

        // Dell laptops
        MacOui("00:0D:56", "Dell", "Laptop"),
        MacOui("00:12:3F", "Dell", "Laptop"),
        MacOui("00:14:22", "Dell", "Laptop"),
        MacOui("00:15:C5", "Dell", "Laptop"),
        MacOui("00:18:8B", "Dell", "Laptop"),
        MacOui("00:19:B9", "Dell", "Laptop"),
        MacOui("00:1A:A0", "Dell", "Laptop"),
        MacOui("00:1C:23", "Dell", "Laptop"),
        MacOui("00:1D:09", "Dell", "Laptop"),
        MacOui("00:1E:4F", "Dell", "Laptop"),
        MacOui("00:21:70", "Dell", "Laptop"),
        MacOui("00:21:9B", "Dell", "Laptop"),
        MacOui("00:22:19", "Dell", "Laptop"),
        MacOui("00:23:AE", "Dell", "Laptop"),
        MacOui("00:24:E8", "Dell", "Laptop"),
        MacOui("00:25:64", "Dell", "Laptop"),
        MacOui("00:26:B9", "Dell", "Laptop"),
        MacOui("10:98:36", "Dell", "Laptop"),
        MacOui("14:B3:1F", "Dell", "Laptop"),
        MacOui("18:03:73", "Dell", "Laptop"),
        MacOui("18:DB:F2", "Dell", "Laptop"),
        MacOui("1C:40:24", "Dell", "Laptop"),
        MacOui("24:B6:FD", "Dell", "Laptop"),
        MacOui("28:C8:25", "Dell", "Laptop"),
        MacOui("34:17:EB", "Dell", "Laptop"),
        MacOui("34:E6:AD", "Dell", "Laptop"),
        MacOui("44:A8:42", "Dell", "Laptop"),
        MacOui("4C:76:25", "Dell", "Laptop"),
        MacOui("50:9A:4C", "Dell", "Laptop"),
        MacOui("54:9F:35", "Dell", "Laptop"),
        MacOui("74:86:7A", "Dell", "Laptop"),
        MacOui("78:2B:CB", "Dell", "Laptop"),
        MacOui("78:45:C4", "Dell", "Laptop"),
        MacOui("80:18:44", "Dell", "Laptop"),
        MacOui("84:2B:2B", "Dell", "Laptop"),
        MacOui("84:7B:EB", "Dell", "Laptop"),
        MacOui("90:B1:1C", "Dell", "Laptop"),
        MacOui("98:90:96", "Dell", "Laptop"),
        MacOui("A4:1F:72", "Dell", "Laptop"),
        MacOui("A4:BA:DB", "Dell", "Laptop"),
        MacOui("B0:83:FE", "Dell", "Laptop"),
        MacOui("B8:2A:72", "Dell", "Laptop"),
        MacOui("B8:CA:3A", "Dell", "Laptop"),
        MacOui("C8:1F:66", "Dell", "Laptop"),
        MacOui("D0:67:E5", "Dell", "Laptop"),
        MacOui("D4:AE:52", "Dell", "Laptop"),
        MacOui("D4:BE:D9", "Dell", "Laptop"),
        MacOui("E0:DB:55", "Dell", "Laptop"),
        MacOui("E4:54:E8", "Dell", "Laptop"),
        MacOui("F0:1F:AF", "Dell", "Laptop"),
        MacOui("F8:B1:56", "Dell", "Laptop"),
        MacOui("F8:BC:12", "Dell", "Laptop"),

        // HP laptops
        MacOui("00:08:02", "HP", "Laptop"),
        MacOui("00:0E:7F", "HP", "Laptop"),
        MacOui("00:10:E3", "HP", "Laptop"),
        MacOui("00:11:85", "HP", "Laptop"),
        MacOui("00:12:79", "HP", "Laptop"),
        MacOui("00:13:21", "HP", "Laptop"),
        MacOui("00:14:38", "HP", "Laptop"),
        MacOui("00:14:C2", "HP", "Laptop"),
        MacOui("00:15:60", "HP", "Laptop"),
        MacOui("00:16:35", "HP", "Laptop"),
        MacOui("00:17:08", "HP", "Laptop"),
        MacOui("00:17:A4", "HP", "Laptop"),
        MacOui("00:18:FE", "HP", "Laptop"),
        MacOui("00:19:BB", "HP", "Laptop"),
        MacOui("00:1A:4B", "HP", "Laptop"),
        MacOui("00:1B:3F", "HP", "Laptop"),
        MacOui("00:1C:C4", "HP", "Laptop"),
        MacOui("00:1E:0B", "HP", "Laptop"),
        MacOui("00:1F:29", "HP", "Laptop"),
        MacOui("00:21:5A", "HP", "Laptop"),
        MacOui("00:22:64", "HP", "Laptop"),
        MacOui("00:23:7D", "HP", "Laptop"),
        MacOui("00:24:81", "HP", "Laptop"),
        MacOui("00:25:B3", "HP", "Laptop"),
        MacOui("00:26:55", "HP", "Laptop"),
        MacOui("08:00:09", "HP", "Laptop"),
        MacOui("10:60:4B", "HP", "Laptop"),
        MacOui("14:58:D0", "HP", "Laptop"),
        MacOui("18:A9:05", "HP", "Laptop"),
        MacOui("1C:C1:DE", "HP", "Laptop"),
        MacOui("2C:27:D7", "HP", "Laptop"),
        MacOui("2C:41:38", "HP", "Laptop"),
        MacOui("2C:44:FD", "HP", "Laptop"),
        MacOui("30:E1:71", "HP", "Laptop"),
        MacOui("3C:52:82", "HP", "Laptop"),
        MacOui("44:1E:A1", "HP", "Laptop"),
        MacOui("48:0F:CF", "HP", "Laptop"),
        MacOui("4C:0B:BE", "HP", "Laptop"),
        MacOui("50:65:F3", "HP", "Laptop"),
        MacOui("54:05:DB", "HP", "Laptop"),
        MacOui("5C:8A:38", "HP", "Laptop"),
        MacOui("64:51:06", "HP", "Laptop"),
        MacOui("68:B5:99", "HP", "Laptop"),
        MacOui("6C:3B:E5", "HP", "Laptop"),
        MacOui("78:0C:B8", "HP", "Laptop"),
        MacOui("78:AC:C0", "HP", "Laptop"),
        MacOui("80:C1:6E", "HP", "Laptop"),
        MacOui("84:34:97", "HP", "Laptop"),
        MacOui("9C:B6:54", "HP", "Laptop"),
        MacOui("A0:1D:48", "HP", "Laptop"),
        MacOui("A0:2B:B8", "HP", "Laptop"),
        MacOui("A0:B3:CC", "HP", "Laptop"),
        MacOui("A4:5D:36", "HP", "Laptop"),
        MacOui("B4:B5:2F", "HP", "Laptop"),
        MacOui("C8:D3:FF", "HP", "Laptop"),
        MacOui("C8:F7:33", "HP", "Laptop"),
        MacOui("CC:3D:82", "HP", "Laptop"),
        MacOui("D0:7E:35", "HP", "Laptop"),
        MacOui("D4:85:64", "HP", "Laptop"),
        MacOui("D8:9E:F3", "HP", "Laptop"),
        MacOui("E8:B2:AC", "HP", "Laptop"),
        MacOui("EC:9A:74", "HP", "Laptop"),
        MacOui("F0:DE:F1", "HP", "Laptop"),
        MacOui("F4:30:B9", "HP", "Laptop"),

        // Lenovo laptops
        MacOui("00:10:A4", "Lenovo", "Laptop"),
        MacOui("00:1C:25", "Lenovo", "Laptop"),
        MacOui("00:1F:16", "Lenovo", "Laptop"),
        MacOui("00:21:CC", "Lenovo", "Laptop"),
        MacOui("00:23:24", "Lenovo", "Laptop"),
        MacOui("00:26:6C", "Lenovo", "Laptop"),
        MacOui("10:1F:74", "Lenovo", "Laptop"),
        MacOui("1C:1B:0D", "Lenovo", "Laptop"),
        MacOui("20:89:84", "Lenovo", "Laptop"),
        MacOui("28:D2:44", "Lenovo", "Laptop"),
        MacOui("30:3A:64", "Lenovo", "Laptop"),
        MacOui("38:2C:4A", "Lenovo", "Laptop"),
        MacOui("40:61:86", "Lenovo", "Laptop"),
        MacOui("48:F1:7F", "Lenovo", "Laptop"),
        MacOui("50:3E:AA", "Lenovo", "Laptop"),
        MacOui("54:42:49", "Lenovo", "Laptop"),
        MacOui("60:6C:66", "Lenovo", "Laptop"),
        MacOui("64:00:F1", "Lenovo", "Laptop"),
        MacOui("68:F7:28", "Lenovo", "Laptop"),
        MacOui("74:E5:43", "Lenovo", "Laptop"),
        MacOui("78:84:3C", "Lenovo", "Laptop"),
        MacOui("7C:8B:CA", "Lenovo", "Laptop"),
        MacOui("8C:16:45", "Lenovo", "Laptop"),
        MacOui("94:65:9C", "Lenovo", "Laptop"),
        MacOui("98:54:1B", "Lenovo", "Laptop"),
        MacOui("A0:36:BC", "Lenovo", "Laptop"),
        MacOui("A4:4E:31", "Lenovo", "Laptop"),
        MacOui("B0:7B:25", "Lenovo", "Laptop"),
        MacOui("BC:16:F5", "Lenovo", "Laptop"),
        MacOui("C8:5B:76", "Lenovo", "Laptop"),
        MacOui("DC:41:A9", "Lenovo", "Laptop"),
        MacOui("E0:06:E6", "Lenovo", "Laptop"),
        MacOui("F8:63:3F", "Lenovo", "Laptop"),

        // Microsoft Surface devices
        MacOui("00:15:5D", "Microsoft", "Surface"),
        MacOui("00:50:F2", "Microsoft", "Surface"),
        MacOui("18:65:90", "Microsoft", "Surface"),
        MacOui("30:59:B7", "Microsoft", "Surface"),
        MacOui("5C:C3:07", "Microsoft", "Surface"),
        MacOui("98:5F:D3", "Microsoft", "Surface"),
        MacOui("9C:2F:9D", "Microsoft", "Surface"),
        MacOui("A4:77:33", "Microsoft", "Surface"),
        MacOui("E4:B3:18", "Microsoft", "Surface"),

        // Asus laptops/tablets
        MacOui("00:11:D8", "ASUS", "Laptop/Tablet"),
        MacOui("00:13:D4", "ASUS", "Laptop/Tablet"),
        MacOui("00:15:F2", "ASUS", "Laptop/Tablet"),
        MacOui("00:17:31", "ASUS", "Laptop/Tablet"),
        MacOui("00:19:66", "ASUS", "Laptop/Tablet"),
        MacOui("00:1A:92", "ASUS", "Laptop/Tablet"),
        MacOui("00:1E:8C", "ASUS", "Laptop/Tablet"),
        MacOui("04:D9:F5", "ASUS", "Laptop/Tablet"),
        MacOui("08:60:6E", "ASUS", "Laptop/Tablet"),
        MacOui("10:BF:48", "ASUS", "Laptop/Tablet"),
        MacOui("10:C3:7B", "ASUS", "Laptop/Tablet"),
        MacOui("14:DD:A9", "ASUS", "Laptop/Tablet"),
        MacOui("1C:B7:2C", "ASUS", "Laptop/Tablet"),
        MacOui("2C:4D:54", "ASUS", "Laptop/Tablet"),
        MacOui("38:D5:47", "ASUS", "Laptop/Tablet"),
        MacOui("50:46:5D", "ASUS", "Laptop/Tablet"),
        MacOui("54:04:A6", "ASUS", "Laptop/Tablet"),
        MacOui("60:45:BD", "ASUS", "Laptop/Tablet"),
        MacOui("74:D0:2B", "ASUS", "Laptop/Tablet"),
        MacOui("AC:9E:17", "ASUS", "Laptop/Tablet"),
        MacOui("B0:6E:BF", "ASUS", "Laptop/Tablet"),

        // Acer laptops
        MacOui("00:15:B9", "Acer", "Laptop"),
        MacOui("00:1E:68", "Acer", "Laptop"),
        MacOui("00:24:8C", "Acer", "Laptop"),
        MacOui("00:26:9E", "Acer", "Laptop"),
        MacOui("08:ED:B9", "Acer", "Laptop"),
        MacOui("1C:75:08", "Acer", "Laptop"),
        MacOui("20:6A:8A", "Acer", "Laptop"),
        MacOui("48:B0:2D", "Acer", "Laptop"),
        MacOui("60:F6:77", "Acer", "Laptop"),
        MacOui("64:EB:8C", "Acer", "Laptop"),
        MacOui("88:9F:FA", "Acer", "Laptop"),
        MacOui("DC:0E:A1", "Acer", "Laptop"),
        MacOui("E0:B9:A5", "Acer", "Laptop")
    )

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
     * Get all unique vendors from the router OUI list.
     */
    val vendors: List<String>
        get() = ouiList.map { it.vendor }.distinct().sorted()

    /**
     * Get all unique client device vendors from the client device OUI list.
     */
    val clientDeviceVendors: List<String>
        get() = clientDeviceOuiList.map { it.vendor }.distinct().sorted()

    /**
     * Get OUIs for a specific vendor from router list.
     */
    fun getOuisForVendor(vendor: String): List<MacOui> {
        return ouiList.filter { it.vendor.equals(vendor, ignoreCase = true) }
    }

    /**
     * Get OUIs for a specific client device vendor.
     */
    fun getClientDeviceOuisForVendor(vendor: String): List<MacOui> {
        return clientDeviceOuiList.filter { it.vendor.equals(vendor, ignoreCase = true) }
    }

    /**
     * Generate a random MAC address using a random OUI from the router list.
     *
     * @return A randomly generated MAC address string (format: XX:XX:XX:XX:XX:XX)
     */
    fun generateRandomMac(): String {
        val oui = ouiList.random(random)
        return generateMacWithOui(oui.oui)
    }

    /**
     * Generate a random MAC address using a random OUI from the client device list.
     * This is ideal for WAN MAC addresses to blend in with typical client devices
     * and avoid detection by hotel captive portals or restrictive networks.
     *
     * @return A randomly generated MAC address string (format: XX:XX:XX:XX:XX:XX)
     */
    fun generateClientDeviceMac(): String {
        val oui = clientDeviceOuiList.random(random)
        return generateMacWithOui(oui.oui)
    }

    /**
     * Generate a random MAC address using an OUI from a specific router vendor.
     *
     * @param vendor The vendor name to use
     * @return A randomly generated MAC address string, or null if vendor not found
     */
    fun generateRandomMacForVendor(vendor: String): String? {
        val vendorOuis = getOuisForVendor(vendor)
        if (vendorOuis.isEmpty()) return null

        val oui = vendorOuis.random(random)
        return generateMacWithOui(oui.oui)
    }

    /**
     * Generate a random MAC address using an OUI from a specific client device vendor.
     * Useful for WAN MAC addresses to appear as a specific brand of phone or laptop.
     *
     * @param vendor The client device vendor name (e.g., "Apple", "Samsung", "Dell")
     * @return A randomly generated MAC address string, or null if vendor not found
     */
    fun generateClientDeviceMacForVendor(vendor: String): String? {
        val vendorOuis = getClientDeviceOuisForVendor(vendor)
        if (vendorOuis.isEmpty()) return null

        val oui = vendorOuis.random(random)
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
        random.nextBytes(nicBytes)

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
        val pattern = Regex("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$")
        // An odd first octet is a multicast address, which no interface may have.
        return pattern.matches(mac) && mac.substring(0, 2).toInt(16) % 2 == 0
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
            val randomOui = ouiList.random(random)
            return generateRelatedMacsWithOui(randomOui.oui, count)
        }

        // Use a random OUI from the vendor's list
        val oui = vendorOuis.random(random)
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
