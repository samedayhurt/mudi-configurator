package com.glinet.configurator.presentation.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.presentation.ui.theme.Error
import com.glinet.configurator.presentation.ui.theme.SuccessLight
import com.glinet.configurator.presentation.ui.theme.WarningLight

/**
 * Connection Status Bar component that displays the current SSH connection state
 * with a colored indicator.
 *
 * Shows:
 * - Green indicator + "Connected: <IP>" when connected
 * - Yellow indicator + "Reconnecting: <IP> (attempt X/Y)" when reconnecting
 * - Red indicator + "Disconnected" when not connected
 * - Red indicator + "Error: <message>" when error
 *
 * @param sshConnectionHolder The connection holder to monitor
 * @param modifier Modifier for the component
 */
@Composable
fun ConnectionStatusBar(
    sshConnectionHolder: SshConnectionHolder,
    modifier: Modifier = Modifier
) {
    val connectionState by sshConnectionHolder.connectionState.collectAsState()

    // Determine color and text based on connection state
    val (indicatorColor, statusText) = when (connectionState) {
        is SshConnectionHolder.ConnectionState.Connected -> {
            val host = (connectionState as SshConnectionHolder.ConnectionState.Connected).host
            Pair(SuccessLight, "Connected: $host")
        }
        is SshConnectionHolder.ConnectionState.Connecting -> {
            Pair(WarningLight, "Connecting...")
        }
        is SshConnectionHolder.ConnectionState.Reconnecting -> {
            val state = connectionState as SshConnectionHolder.ConnectionState.Reconnecting
            Pair(WarningLight, "Reconnecting: ${state.host} (${state.attempt}/${state.maxAttempts})")
        }
        is SshConnectionHolder.ConnectionState.Disconnected -> {
            Pair(Error, "Disconnected")
        }
        is SshConnectionHolder.ConnectionState.Error -> {
            val message = (connectionState as SshConnectionHolder.ConnectionState.Error).message
            Pair(Error, "Error: $message")
        }
    }

    // Animate color transitions
    val animatedColor by animateColorAsState(
        targetValue = indicatorColor,
        label = "indicator_color"
    )

    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Colored indicator dot
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(animatedColor)
        )

        // Status text
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Compact version of ConnectionStatusBar that only shows the indicator dot
 * and a short status text, suitable for constrained spaces.
 *
 * @param sshConnectionHolder The connection holder to monitor
 * @param modifier Modifier for the component
 */
@Composable
fun CompactConnectionStatusBar(
    sshConnectionHolder: SshConnectionHolder,
    modifier: Modifier = Modifier
) {
    val connectionState by sshConnectionHolder.connectionState.collectAsState()

    // Determine color and text based on connection state
    val (indicatorColor, statusText) = when (connectionState) {
        is SshConnectionHolder.ConnectionState.Connected -> {
            val host = (connectionState as SshConnectionHolder.ConnectionState.Connected).host
            Pair(SuccessLight, host)
        }
        is SshConnectionHolder.ConnectionState.Connecting -> {
            Pair(WarningLight, "Connecting")
        }
        is SshConnectionHolder.ConnectionState.Reconnecting -> {
            val state = connectionState as SshConnectionHolder.ConnectionState.Reconnecting
            Pair(WarningLight, "${state.attempt}/${state.maxAttempts}")
        }
        is SshConnectionHolder.ConnectionState.Disconnected -> {
            Pair(Error, "Offline")
        }
        is SshConnectionHolder.ConnectionState.Error -> {
            Pair(Error, "Error")
        }
    }

    // Animate color transitions
    val animatedColor by animateColorAsState(
        targetValue = indicatorColor,
        label = "indicator_color_compact"
    )

    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Colored indicator dot
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(animatedColor)
        )

        // Status text
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
        )
    }
}
