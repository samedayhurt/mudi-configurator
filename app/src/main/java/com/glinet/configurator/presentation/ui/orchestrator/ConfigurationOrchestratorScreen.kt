package com.glinet.configurator.presentation.ui.orchestrator

import androidx.activity.compose.BackHandler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.core.result.Result
import com.glinet.configurator.presentation.ui.components.ConnectionStatusBar
import com.glinet.configurator.presentation.ui.components.ErrorDialogIfVisible
import com.glinet.configurator.presentation.ui.components.ProgressStepper
import com.glinet.configurator.presentation.ui.components.TerminalOutput

/**
 * Configuration Orchestrator screen that displays and manages the configuration process.
 *
 * Shows:
 * - Progress stepper with all configuration steps
 * - Overall progress percentage
 * - Error handling with retry options
 * - Auto-start toggle
 * - Start/Continue/Retry buttons
 * - Success summary when complete
 *
 * @param onConfigurationComplete Callback when configuration is complete
 * @param viewModel The ViewModel managing the orchestration state
 * @param modifier Modifier for the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigurationOrchestratorScreen(
    onConfigurationComplete: () -> Unit,
    sshConnectionHolder: SshConnectionHolder,
    viewModel: ConfigurationOrchestratorViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    // Auto-start orchestration if enabled
    LaunchedEffect(uiState.isAutoStartEnabled, uiState.orchestrationResult) {
        if (uiState.isAutoStartEnabled && uiState.orchestrationResult == null && uiState.steps.isNotEmpty()) {
            viewModel.startOrchestration()
        }
    }

    // Handle successful completion
    LaunchedEffect(uiState.orchestrationResult) {
        if (uiState.orchestrationResult is Result.Success) {
            onConfigurationComplete()
        }
    }

    // Leaving, or the phone going to sleep, would drop the connection mid-run.
    BackHandler(enabled = uiState.isOrchestrating) {}
    val view = LocalView.current
    DisposableEffect(uiState.isOrchestrating) {
        view.keepScreenOn = uiState.isOrchestrating
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Configuration Setup")
                        ConnectionStatusBar(
                            sshConnectionHolder = sshConnectionHolder,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        if (uiState.isComplete && uiState.orchestrationResult is Result.Success) {
            // Success Screen
            SuccessScreen(
                paddingValues = paddingValues,
                onContinue = onConfigurationComplete
            )
        } else {
            // Configuration Screen
            ConfigurationContent(
                uiState = uiState,
                paddingValues = paddingValues,
                onStartClick = viewModel::startOrchestration,
                onRetryClick = viewModel::retryOrchestration,
                onAutoStartToggle = viewModel::toggleAutoStart,
                viewModel = viewModel
            )
        }
    }
}

/**
 * Main configuration content showing steps and controls
 */
@Composable
fun ConfigurationContent(
    uiState: ConfigurationOrchestratorState,
    paddingValues: PaddingValues,
    onStartClick: () -> Unit,
    onRetryClick: () -> Unit,
    onAutoStartToggle: () -> Unit,
    viewModel: ConfigurationOrchestratorViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Router Configuration",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Follow the steps below to configure your router",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        // Auto-start checkbox
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(
                checked = uiState.isAutoStartEnabled,
                onCheckedChange = { onAutoStartToggle() },
                enabled = !uiState.isOrchestrating && !uiState.isComplete
            )
            Text(
                text = "Auto-start configuration",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Progress Stepper
        ProgressStepper(
            steps = uiState.steps,
            currentStepIndex = uiState.currentStepIndex,
            progress = uiState.progressPercentage,
            modifier = Modifier.fillMaxWidth()
        )

        // Terminal Output
        if (uiState.terminalLines.isNotEmpty() || uiState.isOrchestrating) {
            TerminalOutput(
                lines = uiState.terminalLines,
                modifier = Modifier.fillMaxWidth(),
                maxHeight = 250,
                onClear = viewModel::clearTerminal
            )
        }

        // Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                uiState.isOrchestrating -> {
                    // Cancel button during orchestration
                    OutlinedButton(
                        onClick = viewModel::cancelOrchestration,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                }
                uiState.hasError && uiState.canRetry -> {
                    // Retry button on error
                    Button(
                        onClick = onRetryClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Retry",
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text("Retry")
                    }
                }
                uiState.orchestrationResult == null -> {
                    // Start button when not started
                    Button(
                        onClick = onStartClick,
                        modifier = Modifier
                            .weight(1f)
                    )
                    {
                        Text("Start Configuration")
                    }
                }
            }
        }

        // Error message display
        if (uiState.hasError && uiState.errorMessage != null) {
            ErrorMessageCard(
                message = uiState.errorMessage,
                onDismiss = viewModel::clearError
            )
        }
    }

    // Error Dialog
    ErrorDialogIfVisible(
        errorMessage = uiState.errorMessage?.takeIf { uiState.hasError && uiState.canRetry },
        onRetry = onRetryClick,
        onDismiss = viewModel::clearError,
        title = "Configuration Error"
    )

    // SSID Reconnection Dialog
    if (uiState.showSsidReconnectionPrompt && uiState.newSsidName != null) {
        SsidReconnectionDialog(
            newSsidName = uiState.newSsidName,
            isReconnecting = uiState.isReconnecting,
            reconnectionMessage = uiState.reconnectionMessage,
            onConfirm = viewModel::confirmWifiJoined,
            onDismiss = viewModel::skipWifiJoin
        )
    }
}

/**
 * Success screen shown after configuration completes
 */
@Composable
fun SuccessScreen(
    paddingValues: PaddingValues,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Success icon
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Success",
            modifier = Modifier
                .padding(bottom = 24.dp)
                .align(Alignment.CenterHorizontally),
            tint = MaterialTheme.colorScheme.tertiary
        )

        // Success message
        Text(
            text = "Configuration Complete!",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .padding(bottom = 16.dp)
                .align(Alignment.CenterHorizontally)
        )

        // Success description
        Text(
            text = "Your router has been successfully configured with all the specified settings. You can now proceed to manage your device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        // Continue button
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text("Continue")
        }
    }
}

/**
 * Error message card for displaying errors
 */
@Composable
fun ErrorMessageCard(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Dismiss")
            }
        }
    }
}

/**
 * Dialog prompting user to reconnect to new SSID after network configuration
 */
@Composable
fun SsidReconnectionDialog(
    newSsidName: String,
    isReconnecting: Boolean,
    reconnectionMessage: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        // Only the buttons close this: a stray tap must not end the run.
        onDismissRequest = {},
        icon = {
            Icon(
                imageVector = Icons.Default.Wifi,
                contentDescription = "WiFi",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (isReconnecting) "Reconnecting..." else "Connect to New WiFi Network",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isReconnecting) {
                    // Reconnecting state
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = reconnectionMessage ?: "Attempting to reconnect to router...",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    if (reconnectionMessage != null) {
                        Text(
                            text = reconnectionMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    // Prompt to connect
                    Text(
                        text = "The router's WiFi network has been changed.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "New SSID:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = newSsidName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Text(
                        text = "Connect this phone to that network, then come back here. If Android says it has no internet, " +
                            "stay connected, and turn mobile data off if the router cannot be reached.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (!isReconnecting) {
                Button(onClick = onConfirm) {
                    Text("I've Connected")
                }
            }
        },
        dismissButton = {
            if (!isReconnecting) {
                TextButton(onClick = onDismiss) {
                    Text("Not Now")
                }
            }
        },
        modifier = modifier
    )
}
