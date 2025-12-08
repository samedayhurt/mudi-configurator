package com.glinet.configurator.presentation.ui.connection

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.glinet.configurator.core.result.Result
import com.glinet.configurator.presentation.ui.components.ErrorDialogIfVisible

/**
 * Router Connection screen that displays a form for entering router credentials.
 *
 * Allows users to:
 * - Enter router IP address
 * - Enter router password
 * - Toggle password visibility
 * - Connect to the router
 * - Handle connection errors with retry option
 *
 * @param onConnectionSuccess Callback when connection is successful
 * @param viewModel The ViewModel managing the connection state
 * @param modifier Modifier for the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterConnectionScreen(
    onConnectionSuccess: () -> Unit,
    viewModel: RouterConnectionViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    // Handle successful connection
    LaunchedEffect(uiState.connectionResult) {
        if (uiState.connectionResult is Result.Success) {
            onConnectionSuccess()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Router Connection") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Connect to Your Router",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Enter your router's IP address and admin password to proceed with configuration.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // IP Address Field
            OutlinedTextField(
                value = uiState.ipAddress,
                onValueChange = viewModel::updateIpAddress,
                label = { Text("Router IP Address") },
                placeholder = { Text("e.g., 192.168.1.1") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                isError = uiState.ipAddressError != null,
                supportingText = {
                    if (uiState.ipAddressError != null) {
                        Text(uiState.ipAddressError!!)
                    }
                },
                singleLine = true,
                enabled = !uiState.isLoading
            )

            // Password Field
            OutlinedTextField(
                value = uiState.password,
                onValueChange = viewModel::updatePassword,
                label = { Text("Admin Password") },
                placeholder = { Text("Enter your password") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                visualTransformation = if (uiState.isPasswordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = viewModel::togglePasswordVisibility,
                        enabled = !uiState.isLoading
                    ) {
                        Icon(
                            imageVector = if (uiState.isPasswordVisible) {
                                Icons.Default.Visibility
                            } else {
                                Icons.Default.VisibilityOff
                            },
                            contentDescription = if (uiState.isPasswordVisible) {
                                "Hide password"
                            } else {
                                "Show password"
                            }
                        )
                    }
                },
                singleLine = true,
                enabled = !uiState.isLoading
            )

            // Connect Button
            Button(
                onClick = {
                    viewModel.connectToRouter(onSuccess = onConnectionSuccess)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                enabled = uiState.isFormValid && !uiState.isLoading
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .align(Alignment.CenterVertically),
                        strokeWidth = 2.dp
                    )
                }
                Text(if (uiState.isLoading) "Connecting..." else "Connect")
            }

            // Spacer
            if (uiState.isLoading) {
                CircularProgressIndicator()
            }
        }
    }

    // Error Dialog
    val connectionResult = uiState.connectionResult
    val errorMessage = when (connectionResult) {
        is Result.Error -> {
            connectionResult.exception.message ?: "Failed to connect to the router"
        }
        else -> null
    }

    ErrorDialogIfVisible(
        errorMessage = errorMessage,
        onRetry = {
            viewModel.resetConnectionState()
            viewModel.connectToRouter(onSuccess = onConnectionSuccess)
        },
        onDismiss = {
            viewModel.resetConnectionState()
            viewModel.clearErrors()
        },
        title = "Connection Failed"
    )
}
