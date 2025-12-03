package com.glinet.configurator.core.constant

/**
 * Constants used throughout the router configurator application.
 */
object RouterConstants {
    // Network Configuration
    /**
     * Default router IP address
     */
    const val DEFAULT_ROUTER_IP = "192.168.8.1"

    /**
     * Alternative router IP address (sometimes used)
     */
    const val ALTERNATIVE_ROUTER_IP = "192.168.1.1"

    /**
     * Default gateway IP address
     */
    const val DEFAULT_GATEWAY = "192.168.8.1"

    /**
     * Default subnet mask
     */
    const val DEFAULT_SUBNET_MASK = "255.255.255.0"

    /**
     * Default hostname for the router
     */
    const val DEFAULT_HOSTNAME = "glinet"

    /**
     * Default domain name
     */
    const val DEFAULT_DOMAIN = "lan"

    /**
     * Default WiFi SSID prefix
     */
    const val DEFAULT_WIFI_PREFIX = "GL-"

    // Port Configuration
    /**
     * Default HTTP port
     */
    const val DEFAULT_HTTP_PORT = 80

    /**
     * Default HTTPS port
     */
    const val DEFAULT_HTTPS_PORT = 443

    /**
     * Default SSH port
     */
    const val DEFAULT_SSH_PORT = 22

    /**
     * Default Telnet port
     */
    const val DEFAULT_TELNET_PORT = 23

    /**
     * Default DNS port
     */
    const val DEFAULT_DNS_PORT = 53

    /**
     * Default DHCP port (server)
     */
    const val DEFAULT_DHCP_PORT = 67

    /**
     * Default VPN port (OpenVPN default)
     */
    const val DEFAULT_VPN_PORT = 1194

    /**
     * Default WireGuard port
     */
    const val DEFAULT_WIREGUARD_PORT = 51820

    // Authentication
    /**
     * Default admin username
     */
    const val DEFAULT_ADMIN_USERNAME = "root"

    /**
     * Default login page path
     */
    const val LOGIN_PAGE_PATH = "/login"

    /**
     * Default API base path
     */
    const val API_BASE_PATH = "/api"

    /**
     * API version
     */
    const val API_VERSION = "v1"

    // Timeouts (in milliseconds)
    /**
     * Default connection timeout
     */
    const val DEFAULT_CONNECT_TIMEOUT_MS = 30000L

    /**
     * Default socket timeout
     */
    const val DEFAULT_SOCKET_TIMEOUT_MS = 30000L

    /**
     * Default read timeout
     */
    const val DEFAULT_READ_TIMEOUT_MS = 30000L

    /**
     * Default firmware update timeout
     */
    const val FIRMWARE_UPDATE_TIMEOUT_MS = 600000L // 10 minutes

    /**
     * Default reboot timeout
     */
    const val REBOOT_TIMEOUT_MS = 120000L // 2 minutes

    /**
     * Default configuration save timeout
     */
    const val CONFIG_SAVE_TIMEOUT_MS = 30000L

    // Retry Configuration
    /**
     * Default maximum retry attempts
     */
    const val MAX_RETRY_ATTEMPTS = 3

    /**
     * Default retry delay in milliseconds
     */
    const val RETRY_DELAY_MS = 1000L

    /**
     * Maximum retry delay in milliseconds
     */
    const val MAX_RETRY_DELAY_MS = 10000L

    // File Paths
    /**
     * Configuration file path on router
     */
    const val ROUTER_CONFIG_PATH = "/etc/config"

    /**
     * UCI (Unified Configuration Interface) directory
     */
    const val UCI_CONFIG_PATH = "/etc/config"

    /**
     * Firmware backup path
     */
    const val FIRMWARE_BACKUP_PATH = "/tmp"

    /**
     * System log path
     */
    const val SYSTEM_LOG_PATH = "/var/log"

    // WiFi Configuration
    /**
     * Minimum WiFi SSID length
     */
    const val MIN_SSID_LENGTH = 1

    /**
     * Maximum WiFi SSID length
     */
    const val MAX_SSID_LENGTH = 32

    /**
     * Minimum WiFi password length
     */
    const val MIN_WIFI_PASSWORD_LENGTH = 8

    /**
     * Maximum WiFi password length
     */
    const val MAX_WIFI_PASSWORD_LENGTH = 63

    /**
     * Default WiFi channel (auto-select)
     */
    const val DEFAULT_WIFI_CHANNEL = 0

    /**
     * List of valid 2.4GHz WiFi channels
     */
    val VALID_2_4GHZ_CHANNELS = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14)

    /**
     * List of valid 5GHz WiFi channels (UNII-1, UNII-2, UNII-3, UNII-4)
     */
    val VALID_5GHZ_CHANNELS = listOf(
        36, 40, 44, 48, // UNII-1
        52, 56, 60, 64, // UNII-2
        100, 104, 108, 112, 116, 120, 124, 128, 132, 136, 140, 144, // UNII-2 Extended
        149, 153, 157, 161, 165, 169, 173, 177 // UNII-3
    )

    /**
     * List of valid 6GHz WiFi channels (WiFi 6E)
     */
    val VALID_6GHZ_CHANNELS = (1..233 step 4).toList()

    // MAC Address
    /**
     * MAC address separator (colon)
     */
    const val MAC_SEPARATOR = ":"

    /**
     * MAC address length (in bytes)
     */
    const val MAC_ADDRESS_LENGTH = 6

    /**
     * MAC address string length (without separator)
     */
    const val MAC_ADDRESS_STRING_LENGTH = 12

    // Firmware
    /**
     * Firmware file extension
     */
    const val FIRMWARE_EXTENSION = ".bin"

    /**
     * Firmware backup extension
     */
    const val FIRMWARE_BACKUP_EXTENSION = ".backup"

    // VPN Configuration
    /**
     * Default OpenVPN cipher
     */
    const val DEFAULT_OPENVPN_CIPHER = "AES-128-CBC"

    /**
     * Default WireGuard private key length
     */
    const val WIREGUARD_KEY_LENGTH = 44

    // Security
    /**
     * Default SSL/TLS version
     */
    const val DEFAULT_TLS_VERSION = "TLSv1.2"

    /**
     * Minimum TLS version
     */
    const val MIN_TLS_VERSION = "TLSv1.2"

    // DNS
    /**
     * Default DNS server 1 (Google)
     */
    const val DEFAULT_DNS_1 = "8.8.8.8"

    /**
     * Default DNS server 2 (Google)
     */
    const val DEFAULT_DNS_2 = "8.8.4.4"

    /**
     * Cloudflare DNS server 1
     */
    const val CLOUDFLARE_DNS_1 = "1.1.1.1"

    /**
     * Cloudflare DNS server 2
     */
    const val CLOUDFLARE_DNS_2 = "1.0.0.1"

    /**
     * Quad9 DNS server
     */
    const val QUAD9_DNS = "9.9.9.9"

    // DHCP
    /**
     * Default DHCP lease time (in minutes)
     */
    const val DEFAULT_DHCP_LEASE_TIME = 120

    /**
     * Minimum DHCP lease time (in minutes)
     */
    const val MIN_DHCP_LEASE_TIME = 1

    /**
     * Maximum DHCP lease time (in minutes)
     */
    const val MAX_DHCP_LEASE_TIME = 525600

    // System
    /**
     * System reboot delay (in seconds)
     */
    const val REBOOT_DELAY_SECONDS = 3

    /**
     * Default syslog port
     */
    const val SYSLOG_PORT = 514

    // API Endpoints
    /**
     * Device info endpoint
     */
    const val ENDPOINT_DEVICE_INFO = "/api/v1/device/info"

    /**
     * Network status endpoint
     */
    const val ENDPOINT_NETWORK_STATUS = "/api/v1/network/status"

    /**
     * Reboot endpoint
     */
    const val ENDPOINT_REBOOT = "/api/v1/system/reboot"

    /**
     * Firmware upload endpoint
     */
    const val ENDPOINT_FIRMWARE_UPLOAD = "/api/v1/firmware/upload"

    /**
     * Configuration save endpoint
     */
    const val ENDPOINT_CONFIG_SAVE = "/api/v1/config/save"

    /**
     * Configuration get endpoint
     */
    const val ENDPOINT_CONFIG_GET = "/api/v1/config/get"

    // Error Messages
    /**
     * Connection refused error message
     */
    const val ERROR_CONNECTION_REFUSED = "Connection refused"

    /**
     * Authentication failed error message
     */
    const val ERROR_AUTHENTICATION_FAILED = "Authentication failed"

    /**
     * Timeout error message
     */
    const val ERROR_TIMEOUT = "Operation timed out"

    /**
     * Network unreachable error message
     */
    const val ERROR_NETWORK_UNREACHABLE = "Network unreachable"

    /**
     * Invalid configuration error message
     */
    const val ERROR_INVALID_CONFIG = "Invalid configuration"
}
