package com.glinet.configurator.presentation.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Error dialog component that displays error messages with retry and dismiss options.
 *
 * @param title The title of the error dialog
 * @param message The error message to display
 * @param onRetry Callback when user clicks retry button (optional)
 * @param onDismiss Callback when user dismisses the dialog
 * @param retryButtonLabel Label for the retry button
 * @param dismissButtonLabel Label for the dismiss button
 */
@Composable
fun ErrorDialog(
    title: String,
    message: String,
    onRetry: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    retryButtonLabel: String = "Retry",
    dismissButtonLabel: String = "Dismiss"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            if (onRetry != null) {
                Button(
                    onClick = {
                        onRetry()
                        onDismiss()
                    }
                ) {
                    Text(retryButtonLabel)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissButtonLabel)
            }
        }
    )
}

/**
 * Composable wrapper for displaying an error dialog conditionally.
 *
 * @param errorMessage The error message to display, null to hide the dialog
 * @param onRetry Callback when user clicks retry button
 * @param onDismiss Callback when user dismisses the dialog
 * @param title The title of the error dialog
 */
@Composable
fun ErrorDialogIfVisible(
    errorMessage: String?,
    onRetry: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    title: String = "Error"
) {
    if (errorMessage != null) {
        ErrorDialog(
            title = title,
            message = errorMessage,
            onRetry = onRetry,
            onDismiss = onDismiss
        )
    }
}
