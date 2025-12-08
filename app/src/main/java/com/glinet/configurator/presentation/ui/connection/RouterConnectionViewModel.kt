package com.glinet.configurator.presentation.ui.connection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.config.ConfigurationHolder
import com.glinet.configurator.core.config.RouterConfigPuller
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.core.result.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel for Router Connection screen.
 *
 * Manages the state and logic for establishing a connection to the router.
 * Handles input validation, connection attempts, and error states.
 */
@HiltViewModel
class RouterConnectionViewModel @Inject constructor(
    private val sshConnectionHolder: SshConnectionHolder,
    private val configPuller: RouterConfigPuller,
    private val configurationHolder: ConfigurationHolder
) : ViewModel() {

    private val _uiState = MutableStateFlow(RouterConnectionState())
    val uiState: StateFlow<RouterConnectionState> = _uiState.asStateFlow()

    /**
     * Updates the IP address input
     */
    fun updateIpAddress(ipAddress: String) {
        _uiState.update { state ->
            state.copy(
                ipAddress = ipAddress,
                ipAddressError = validateIpAddress(ipAddress)
            )
        }
    }

    /**
     * Updates the password input
     */
    fun updatePassword(password: String) {
        _uiState.update { state ->
            state.copy(password = password)
        }
    }

    /**
     * Toggles password visibility
     */
    fun togglePasswordVisibility() {
        _uiState.update { state ->
            state.copy(isPasswordVisible = !state.isPasswordVisible)
        }
    }

    /**
     * Attempts to connect to the router with current credentials
     */
    fun connectToRouter(onSuccess: () -> Unit) {
        val currentState = _uiState.value

        // Validate inputs
        if (!currentState.isFormValid) {
            return
        }

        _uiState.update { state ->
            state.copy(
                isConnecting = true,
                connectionResult = Result.Loading
            )
        }

        viewModelScope.launch {
            try {
                // Establish real SSH connection
                withContext(Dispatchers.IO) {
                    sshConnectionHolder.connect(
                        host = currentState.ipAddress,
                        password = currentState.password,
                        port = 22
                    )
                }

                // Pull current router configuration
                Timber.d("Pulling current router configuration...")
                try {
                    val currentConfig = withContext(Dispatchers.IO) {
                        configPuller.pullCurrentConfiguration()
                    }
                    configurationHolder.setCurrentRouterConfiguration(currentConfig)
                    Timber.d("Current router configuration pulled successfully")
                } catch (e: Exception) {
                    Timber.e(e, "Failed to pull current router configuration, continuing anyway...")
                    // Don't fail the connection if we can't pull config
                }

                _uiState.update { state ->
                    state.copy(
                        isConnecting = false,
                        connectionResult = Result.Success(Unit)
                    )
                }
                onSuccess()
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isConnecting = false,
                        connectionResult = Result.Error(e)
                    )
                }
            }
        }
    }

    /**
     * Clears any error messages
     */
    fun clearErrors() {
        _uiState.update { state ->
            state.copy(
                ipAddressError = null,
                passwordError = null,
                connectionResult = null
            )
        }
    }

    /**
     * Resets the connection state for retry attempts
     */
    fun resetConnectionState() {
        _uiState.update { state ->
            state.copy(
                isConnecting = false,
                connectionResult = null
            )
        }
    }

    /**
     * Validates IP address format
     *
     * @param ipAddress The IP address to validate
     * @return Error message if invalid, null if valid
     */
    private fun validateIpAddress(ipAddress: String): String? {
        if (ipAddress.isEmpty()) {
            return null // Don't show error for empty field until submission
        }

        val ipPattern = "^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$".toRegex()
        if (!ipPattern.matches(ipAddress)) {
            return "Invalid IP address format"
        }

        val parts = ipAddress.split(".")
        for (part in parts) {
            try {
                val num = part.toInt()
                if (num < 0 || num > 255) {
                    return "IP octets must be between 0 and 255"
                }
            } catch (e: NumberFormatException) {
                return "Invalid IP address format"
            }
        }

        return null
    }
}
