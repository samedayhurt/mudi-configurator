package com.glinet.configurator.presentation.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.NetworkWifi
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Configuration Settings screen for customizing router setup options.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigurationSettingsScreen(
    onProceed: (Map<String, Any>) -> Unit,
    onBack: () -> Unit = {},
    viewModel: ConfigurationSettingsViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuration Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Enabled: ${uiState.enabledFeaturesSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Button(
                    onClick = { onProceed(viewModel.buildConfigurationParams()) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState.isValid
                ) {
                    Text("Proceed to Configuration")
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Network / SSID Section
            SettingsSection(
                title = "WiFi Network",
                icon = Icons.Default.NetworkWifi,
                enabled = uiState.ssidEnabled,
                onToggle = viewModel::toggleSsidEnabled
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OutlinedTextField(
                        value = uiState.ssidName,
                        onValueChange = viewModel::updateSsidName,
                        label = { Text("Network Name (SSID)") },
                        modifier = Modifier.weight(1f),
                        isError = uiState.ssidError != null,
                        supportingText = uiState.ssidError?.let { { Text(it) } },
                        enabled = uiState.ssidEnabled,
                        singleLine = true
                    )
                    IconButton(
                        onClick = viewModel::generateRandomSsid,
                        enabled = uiState.ssidEnabled,
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Generate SSID"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OutlinedTextField(
                        value = uiState.ssidPassword,
                        onValueChange = viewModel::updateSsidPassword,
                        label = { Text("WiFi Password") },
                        modifier = Modifier.weight(1f),
                        visualTransformation = PasswordVisualTransformation(),
                        isError = uiState.passwordError != null,
                        supportingText = uiState.passwordError?.let { { Text(it) } }
                            ?: { Text("Minimum 8 characters") },
                        enabled = uiState.ssidEnabled,
                        singleLine = true
                    )
                    IconButton(
                        onClick = viewModel::generatePassword,
                        enabled = uiState.ssidEnabled,
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Generate Password"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.hideSSID,
                        onCheckedChange = { viewModel.toggleHideSSID() },
                        enabled = uiState.ssidEnabled
                    )
                    Text("Hide network (don't broadcast SSID)")
                }
            }

            // DNS Section
            SettingsSection(
                title = "DNS Servers",
                icon = Icons.Default.Dns,
                enabled = uiState.dnsEnabled,
                onToggle = viewModel::toggleDnsEnabled
            ) {
                DnsProviderDropdown(
                    selectedProvider = uiState.dnsProvider,
                    onProviderSelected = viewModel::selectDnsProvider,
                    enabled = uiState.dnsEnabled
                )

                if (uiState.dnsProvider == DnsProvider.CUSTOM) {
                    OutlinedTextField(
                        value = uiState.customPrimaryDns,
                        onValueChange = viewModel::updateCustomPrimaryDns,
                        label = { Text("Primary DNS") },
                        modifier = Modifier.fillMaxWidth(),
                        isError = uiState.dnsError != null,
                        supportingText = uiState.dnsError?.let { { Text(it) } },
                        enabled = uiState.dnsEnabled
                    )

                    OutlinedTextField(
                        value = uiState.customSecondaryDns,
                        onValueChange = viewModel::updateCustomSecondaryDns,
                        label = { Text("Secondary DNS (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.dnsEnabled
                    )
                } else {
                    Text(
                        text = "Primary: ${uiState.dnsProvider.primary}\nSecondary: ${uiState.dnsProvider.secondary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // MAC Address Section
            SettingsSection(
                title = "MAC Address Spoofing",
                icon = Icons.Default.Router,
                enabled = uiState.macRandomizationEnabled,
                onToggle = viewModel::toggleMacRandomization
            ) {
                VendorDropdown(
                    selectedVendor = uiState.selectedVendor,
                    vendors = uiState.availableVendors,
                    onVendorSelected = viewModel::selectVendor,
                    enabled = uiState.macRandomizationEnabled
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.generatedMac,
                        onValueChange = viewModel::updateManualMac,
                        label = { Text("WAN MAC Address") },
                        modifier = Modifier.weight(1f),
                        isError = uiState.macError != null,
                        supportingText = uiState.macError?.let { { Text(it) } },
                        enabled = uiState.macRandomizationEnabled
                    )
                    IconButton(
                        onClick = viewModel::regenerateMac,
                        enabled = uiState.macRandomizationEnabled
                    ) {
                        Icon(Icons.Default.Refresh, "Generate new MAC")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.wirelessMacEnabled,
                        onCheckedChange = { viewModel.toggleWirelessMacEnabled() },
                        enabled = uiState.macRandomizationEnabled
                    )
                    Text("Also change wireless MAC")
                }

                if (uiState.wirelessMacEnabled && uiState.macRandomizationEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.wirelessMac,
                            onValueChange = {},
                            label = { Text("Wireless MAC Address") },
                            modifier = Modifier.weight(1f),
                            readOnly = true,
                            enabled = uiState.macRandomizationEnabled
                        )
                        IconButton(
                            onClick = viewModel::regenerateWirelessMac,
                            enabled = uiState.macRandomizationEnabled
                        ) {
                            Icon(Icons.Default.Refresh, "Generate new wireless MAC")
                        }
                    }
                }
            }

            // Hostname Section
            SettingsSection(
                title = "Hostname",
                icon = Icons.Default.Smartphone,
                enabled = uiState.hostnameEnabled,
                onToggle = viewModel::toggleHostnameEnabled
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OutlinedTextField(
                        value = uiState.hostname,
                        onValueChange = viewModel::updateHostname,
                        label = { Text("Router Hostname") },
                        modifier = Modifier.weight(1f),
                        isError = uiState.hostnameError != null,
                        supportingText = uiState.hostnameError?.let { { Text(it) } },
                        enabled = uiState.hostnameEnabled,
                        singleLine = true
                    )
                    IconButton(
                        onClick = viewModel::generateRandomHostname,
                        enabled = uiState.hostnameEnabled,
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Generate Hostname"
                        )
                    }
                }
            }

            // Firewall Section
            SettingsSection(
                title = "Firewall & Security",
                icon = Icons.Default.Security,
                enabled = true,
                onToggle = null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Disable IPv6")
                    Switch(
                        checked = uiState.disableIpv6,
                        onCheckedChange = { viewModel.toggleDisableIpv6() }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Block inbound WAN traffic")
                    Switch(
                        checked = uiState.blockInboundWan,
                        onCheckedChange = { viewModel.toggleBlockInboundWan() }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Install LuCI web interface")
                    Switch(
                        checked = uiState.installLuci,
                        onCheckedChange = { viewModel.toggleInstallLuci() }
                    )
                }
            }

            // Package Removal Section
            SettingsSection(
                title = "Remove Packages",
                icon = Icons.Default.Settings,
                enabled = true,
                onToggle = null
            ) {
                Text(
                    text = "Remove unnecessary packages for privacy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.removeCloudPackage,
                        onCheckedChange = { viewModel.toggleRemoveCloudPackage() }
                    )
                    Column {
                        Text("GL.iNet Cloud")
                        Text(
                            "Remote management service",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.removeDdnsPackage,
                        onCheckedChange = { viewModel.toggleRemoveDdnsPackage() }
                    )
                    Column {
                        Text("Dynamic DNS")
                        Text(
                            "DDNS client service",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.removeMqttPackage,
                        onCheckedChange = { viewModel.toggleRemoveMqttPackage() }
                    )
                    Column {
                        Text("MQTT")
                        Text(
                            "IoT messaging protocol",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // VPN Section
            SettingsSection(
                title = "VPN Configuration",
                icon = Icons.Default.VpnKey,
                enabled = uiState.vpnProtocol != VpnProtocol.NONE,
                onToggle = {
                    if (uiState.vpnProtocol == VpnProtocol.NONE) {
                        viewModel.selectVpnProtocol(VpnProtocol.WIREGUARD)
                    } else {
                        viewModel.selectVpnProtocol(VpnProtocol.NONE)
                    }
                }
            ) {
                VpnProtocolDropdown(
                    selectedProtocol = uiState.vpnProtocol,
                    onProtocolSelected = viewModel::selectVpnProtocol
                )

                if (uiState.vpnProtocol != VpnProtocol.NONE) {
                    OutlinedTextField(
                        value = uiState.vpnConfigPath,
                        onValueChange = viewModel::updateVpnConfigPath,
                        label = { Text("Config file path") },
                        modifier = Modifier.fillMaxWidth(),
                        supportingText = { Text("Path to .ovpn or .conf file") }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("VPN Kill Switch")
                        Switch(
                            checked = uiState.vpnKillSwitch,
                            onCheckedChange = { viewModel.toggleVpnKillSwitch() }
                        )
                    }
                }
            }

            // BlueMerle / IMEI Section
            SettingsSection(
                title = "BlueMerle (5G Modem)",
                icon = Icons.Default.SimCard,
                enabled = uiState.installBlueMerle,
                onToggle = viewModel::toggleInstallBlueMerle
            ) {
                Text(
                    text = "BlueMerle provides 5G modem management capabilities",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.changeImei,
                        onCheckedChange = { viewModel.toggleChangeImei() },
                        enabled = uiState.installBlueMerle
                    )
                    Text("Change IMEI")
                }

                if (uiState.changeImei && uiState.installBlueMerle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.newImei,
                            onValueChange = viewModel::updateImei,
                            label = { Text("New IMEI (15 digits)") },
                            modifier = Modifier.weight(1f),
                            isError = uiState.imeiError != null,
                            supportingText = uiState.imeiError?.let { { Text(it) } }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(onClick = viewModel::generateRandomImei) {
                            Text("Random")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp)) // Space for bottom bar
        }
    }
}

/**
 * Reusable settings section card.
 */
@Composable
fun SettingsSection(
    title: String,
    icon: ImageVector,
    enabled: Boolean,
    onToggle: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (onToggle != null) {
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onToggle() }
                    )
                }
            }

            if (enabled || onToggle == null) {
                HorizontalDivider()
                content()
            }
        }
    }
}

/**
 * DNS Provider dropdown selector.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DnsProviderDropdown(
    selectedProvider: DnsProvider,
    onProviderSelected: (DnsProvider) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it }
    ) {
        OutlinedTextField(
            value = selectedProvider.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text("DNS Provider") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            enabled = enabled
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DnsProvider.entries.forEach { provider ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(provider.displayName)
                            if (provider != DnsProvider.CUSTOM) {
                                Text(
                                    text = provider.primary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    onClick = {
                        onProviderSelected(provider)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * MAC vendor dropdown selector.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorDropdown(
    selectedVendor: String,
    vendors: List<String>,
    onVendorSelected: (String) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it }
    ) {
        OutlinedTextField(
            value = selectedVendor,
            onValueChange = {},
            readOnly = true,
            label = { Text("MAC Vendor (OUI)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            enabled = enabled
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            vendors.forEach { vendor ->
                DropdownMenuItem(
                    text = { Text(vendor) },
                    onClick = {
                        onVendorSelected(vendor)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * VPN Protocol dropdown selector.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VpnProtocolDropdown(
    selectedProtocol: VpnProtocol,
    onProtocolSelected: (VpnProtocol) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selectedProtocol.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text("VPN Protocol") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            VpnProtocol.entries.forEach { protocol ->
                DropdownMenuItem(
                    text = { Text(protocol.displayName) },
                    onClick = {
                        onProtocolSelected(protocol)
                        expanded = false
                    }
                )
            }
        }
    }
}
