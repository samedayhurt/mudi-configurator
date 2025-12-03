package com.glinet.configurator.presentation.ui.connection

import com.glinet.configurator.core.result.Result

/**
 * UI State for Router Connection screen.
 *
 * @param ipAddress The router IP address input
 * @param password The router password input
 * @param isConnecting Whether a connection attempt is in progress
 * @param connectionResult The result of the connection attempt
 * @param isPasswordVisible Whether the password field is visible
 * @param ipAddressError Error message for IP address field (if any)
 * @param passwordError Error message for password field (if any)
 */
data class RouterConnectionState(
    val ipAddress: String = "",
    val password: String = "",
    val isConnecting: Boolean = false,
    val connectionResult: Result<Unit>? = null,
    val isPasswordVisible: Boolean = false,
    val ipAddressError: String? = null,
    val passwordError: String? = null
) {
    /**
     * Indicates if the form is valid and can be submitted
     */
    val isFormValid: Boolean
        get() = ipAddress.isNotBlank() && password.isNotBlank() && ipAddressError == null

    /**
     * Indicates if the form is in a loading state
     */
    val isLoading: Boolean
        get() = isConnecting || connectionResult?.isLoading() == true
}
