package com.glinet.configurator.presentation.ui.esim

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.glinet.configurator.core.router.EsimAction
import com.glinet.configurator.core.router.EsimCard
import com.glinet.configurator.core.router.EsimProfile
import com.glinet.configurator.presentation.ui.components.LineType
import com.glinet.configurator.presentation.ui.components.QrCodeScanner
import com.glinet.configurator.presentation.ui.settings.SettingsSection

/** Installs and switches profiles on the eSIM card in the router's SIM slot. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EsimScreen(onBack: () -> Unit, viewModel: EsimViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var scanning by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<EsimProfile?>(null) }
    var renaming by remember { mutableStateOf<EsimProfile?>(null) }

    // Leaving would hide the outcome of a change that goes on regardless.
    BackHandler(enabled = state.busy) {}

    if (scanning) {
        Dialog(
            onDismissRequest = { scanning = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            QrCodeScanner(
                onQrCodeScanned = {
                    scanning = false
                    viewModel.setCode(it)
                },
                onDismiss = { scanning = false }
            )
        }
    }
    deleting?.let { profile ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${profile.title}?") },
            text = { Text("This removes the profile from the card for good. Most operators do not let you install the same one again.") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    viewModel.run(EsimAction.Delete(profile.iccid))
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Keep") } }
        )
    }
    renaming?.let { profile ->
        var name by remember(profile) { mutableStateOf(profile.nickname) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename profile") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your name for it") },
                    supportingText = { Text("Leave empty to use the operator's name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    renaming = null
                    viewModel.run(EsimAction.Rename(profile.iccid, name))
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("eSIM Card") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !state.busy) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !state.busy) {
                        Icon(Icons.Default.Refresh, contentDescription = "Read the card again")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (state.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Messages(state)
                state.card?.let { card ->
                    CardSection(card, state.busy, viewModel, onRename = { renaming = it }, onDelete = { deleting = it })
                    AddSection(state, viewModel, onScan = { scanning = true })
                }
                if (state.card == null && !state.busy) {
                    Text(
                        "This works with a physical eSIM card: a removable SIM that stores several profiles, " +
                            "such as those from 5ber, eSIM.me or sysmocom. Put it in the router's SIM slot and read it again.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun Messages(state: EsimState) {
    if (state.busy && state.messages.isEmpty()) Text("Reading the card...")
    if (state.messages.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        state.messages.forEach { (text, type) ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = when (type) {
                    LineType.ERROR -> MaterialTheme.colorScheme.error
                    LineType.SUCCESS -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardSection(
    card: EsimCard,
    busy: Boolean,
    viewModel: EsimViewModel,
    onRename: (EsimProfile) -> Unit,
    onDelete: (EsimProfile) -> Unit
) {
    SettingsSection(title = "Profiles", icon = Icons.Default.SimCard, enabled = true, onToggle = null) {
        if (card.profiles.isEmpty()) Text("There are no profiles on this card yet.")
        card.profiles.forEach { profile ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(profile.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (profile.enabled) {
                        Text("In use", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Text(
                    profile.iccid,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (profile.enabled) {
                        TextButton(onClick = { viewModel.run(EsimAction.Disable(profile.iccid)) }, enabled = !busy) { Text("Turn off") }
                    } else {
                        TextButton(onClick = { viewModel.run(EsimAction.Enable(profile.iccid)) }, enabled = !busy) { Text("Use this") }
                    }
                    TextButton(onClick = { onRename(profile) }, enabled = !busy) { Text("Rename") }
                    if (!profile.enabled) {
                        TextButton(onClick = { onDelete(profile) }, enabled = !busy) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            HorizontalDivider()
        }
        Text(
            "Free space: ${card.freeBytes / 1024} KB\nCard number (EID): ${card.eid}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (card.pendingMessages > 0) {
            Text(
                "${card.pendingMessages} message(s) about changes still have to reach the operators. This needs internet access.",
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(onClick = viewModel::sync, enabled = !busy) { Text("Send now") }
        }
    }
}

@Composable
private fun AddSection(state: EsimState, viewModel: EsimViewModel, onScan: () -> Unit) {
    SettingsSection(title = "Install a Profile", icon = Icons.Default.Add, enabled = true, onToggle = null) {
        Text(
            "The router downloads it, so connect the router to the internet first, for example by cable or through another WiFi network.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(onClick = onScan, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
            Text("Scan the operator's QR code")
        }
        OutlinedTextField(
            value = state.code,
            onValueChange = viewModel::setCode,
            label = { Text("Activation code") },
            placeholder = { Text("LPA:1$...") },
            enabled = !state.busy,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.confirmation,
            onValueChange = viewModel::setConfirmation,
            label = { Text("Confirmation code (if you were given one)") },
            enabled = !state.busy,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.offerUnverified) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = state.acceptUnverified,
                    onCheckedChange = viewModel::setAcceptUnverified,
                    enabled = !state.busy
                )
                Text(
                    "Accept a server with an unknown certificate. The card still checks the server itself, " +
                        "but others on the network could read the activation code.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Button(
            onClick = viewModel::add,
            enabled = !state.busy && state.code.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Install") }
    }
}
