package com.glinet.configurator.presentation.ui.settings

/**
 * Input checks for the settings form. mudi-configure.sh makes the same checks
 * again on the router before it changes anything.
 */
object SettingsValidation {
    private val IP = Regex("^((25[0-5]|2[0-4][0-9]|1[0-9][0-9]|[1-9]?[0-9])(\\.|$)){4}$")
    private val HOSTNAME = Regex("^[A-Za-z]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?$")
    private val RELEASE = Regex("^v?[0-9]+(\\.[0-9]+)*$")

    /** WiFi counts bytes, so an emoji or accented letter takes more than one. */
    fun ssidError(name: String): String? = when {
        name.isBlank() -> "SSID cannot be empty"
        name.any { it.isISOControl() } -> "SSID cannot contain line breaks"
        name.toByteArray().size > 32 -> "SSID must be 32 bytes or less"
        else -> null
    }

    fun passwordError(password: String): String? = when {
        password.length < 8 -> "Password must be at least 8 characters"
        password.length > 63 -> "Password must be 63 characters or less"
        password.any { it !in ' '..'~' } -> "Use only plain letters, digits and symbols"
        else -> null
    }

    fun hostnameError(hostname: String): String? = when {
        hostname.isBlank() -> "Hostname cannot be empty"
        hostname.length > 63 -> "Hostname must be 63 characters or less"
        !HOSTNAME.matches(hostname) -> "Use letters, digits and hyphens, starting with a letter"
        else -> null
    }

    fun isValidIp(ip: String): Boolean = !ip.endsWith(".") && IP.matches(ip)

    fun isHttpUrl(url: String): Boolean = Regex("^https?://\\S+$").matches(url)

    fun isReleaseNumber(version: String): Boolean = RELEASE.matches(version)

    fun isValidImei(imei: String): Boolean =
        imei.length == 15 && imei.all { it in '0'..'9' } && luhnCheckDigit(imei.take(14)) == imei.last()

    fun luhnCheckDigit(number: String): Char {
        val sum = number.mapIndexed { i, char ->
            val digit = char.digitToInt() * (if (i % 2 == 1) 2 else 1)
            if (digit > 9) digit - 9 else digit
        }.sum()
        return ((10 - sum % 10) % 10).digitToChar()
    }

    /** What kind of VPN a configuration file is for, or null if it is neither. */
    fun vpnProtocolOf(content: String): VpnProtocol? {
        val lines = content.lines().map { it.trim().lowercase() }
        return when {
            lines.any { it.startsWith("[interface]") } -> VpnProtocol.WIREGUARD
            lines.any { it.startsWith("client") || it.startsWith("remote ") || it.startsWith("remote\t") } ->
                VpnProtocol.OPENVPN
            else -> null
        }
    }
}
