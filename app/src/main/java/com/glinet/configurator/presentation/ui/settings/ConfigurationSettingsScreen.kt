package com.glinet.configurator.presentation.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.NetworkWifi
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.presentation.ui.components.ConnectionStatusBar
import com.glinet.configurator.presentation.ui.components.QrCodeScanner

/**
 * Configuration Settings screen for customizing router setup options.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigurationSettingsScreen(
    onProceed: () -> Unit,
    onManageEsim: () -> Unit,
    onBack: () -> Unit = {},
    sshConnectionHolder: SshConnectionHolder,
    viewModel: ConfigurationSettingsViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showPassword by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    // Any file type: Android does not know .conf, .ovpn or firmware .bin files.
    val vpnFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.loadVpnFile(it.toString()) }
    }
    val firmwareFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.selectFirmwareFile(it.toString()) }
    }

    if (showQrScanner) {
        Dialog(
            onDismissRequest = { showQrScanner = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            QrCodeScanner(
                onQrCodeScanned = {
                    showQrScanner = false
                    viewModel.setVpnConfig("Scanned QR code", it)
                },
                onDismiss = { showQrScanner = false }
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Configuration Settings")
                        ConnectionStatusBar(
                            sshConnectionHolder = sshConnectionHolder,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                },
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
                    text = if (uiState.isFirmwareOnly) "Firmware upgrade and factory reset only"
                    else "Enabled: ${uiState.enabledFeaturesSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Button(
                    onClick = {
                        viewModel.saveConfiguration()
                        onProceed()
                    },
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

            OutlinedButton(onClick = onManageEsim, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.SimCard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Manage eSIM card")
            }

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
                        visualTransformation = if (showPassword) VisualTransformation.None
                        else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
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
                // WAN MAC Vendor - uses client device OUIs (iPhone, laptop, etc.)
                Text(
                    text = "WAN MAC (appears as client device to upstream)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                VendorDropdown(
                    selectedVendor = uiState.wanMacVendor,
                    vendors = uiState.availableClientDeviceVendors,
                    onVendorSelected = viewModel::selectWanMacVendor,
                    enabled = uiState.macRandomizationEnabled,
                    label = "WAN Device Type (iPhone, laptop, etc.)"
                )

                // WAN MAC Address
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.wanMac,
                        onValueChange = viewModel::updateManualWanMac,
                        label = { Text("WAN MAC Address") },
                        modifier = Modifier.weight(1f),
                        isError = uiState.macError != null,
                        supportingText = { Text("Mimics ${uiState.wanMacVendor} device") },
                        enabled = uiState.macRandomizationEnabled,
                        singleLine = true
                    )
                    IconButton(
                        onClick = viewModel::regenerateWanMac,
                        enabled = uiState.macRandomizationEnabled
                    ) {
                        Icon(Icons.Default.Refresh, "Generate new WAN MAC")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.wirelessMacEnabled,
                        onCheckedChange = { viewModel.toggleWirelessMacEnabled() },
                        enabled = uiState.macRandomizationEnabled
                    )
                    Text("Also change wireless radio MACs")
                }

                if (uiState.wirelessMacEnabled && uiState.macRandomizationEnabled) {
                    // Wireless MAC Vendor - uses router/AP OUIs
                    Text(
                        text = "Wireless Radio MACs (your WiFi network)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    VendorDropdown(
                        selectedVendor = uiState.wirelessMacVendor,
                        vendors = uiState.availableRouterVendors,
                        onVendorSelected = viewModel::selectWirelessMacVendor,
                        enabled = uiState.macRandomizationEnabled,
                        label = "Router/AP Vendor"
                    )

                    // 2.4GHz Radio MAC
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.radio0Mac,
                            onValueChange = viewModel::updateManualRadio0Mac,
                            label = { Text("2.4GHz Radio MAC") },
                            modifier = Modifier.weight(1f),
                            enabled = uiState.macRandomizationEnabled,
                            singleLine = true
                        )
                        IconButton(
                            onClick = viewModel::regenerateRadio0Mac,
                            enabled = uiState.macRandomizationEnabled
                        ) {
                            Icon(Icons.Default.Refresh, "Generate new 2.4GHz MAC")
                        }
                    }

                    // 5GHz Radio MAC
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.radio1Mac,
                            onValueChange = viewModel::updateManualRadio1Mac,
                            label = { Text("5GHz Radio MAC") },
                            modifier = Modifier.weight(1f),
                            enabled = uiState.macRandomizationEnabled,
                            singleLine = true
                        )
                        IconButton(
                            onClick = viewModel::regenerateRadio1Mac,
                            enabled = uiState.macRandomizationEnabled
                        ) {
                            Icon(Icons.Default.Refresh, "Generate new 5GHz MAC")
                        }
                    }

                    // Regenerate all button
                    OutlinedButton(
                        onClick = viewModel::regenerateAllMacs,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.macRandomizationEnabled
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text("Regenerate All MACs")
                    }
                }
            }

            // Radio Settings Section
            SettingsSection(
                title = "Radio Settings",
                icon = Icons.Default.SettingsInputAntenna,
                enabled = true,
                onToggle = null
            ) {
                Text(
                    text = "Control wireless radio power and enable/disable radios",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // 2.4GHz Radio
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "2.4 GHz Radio",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Switch(
                                checked = uiState.radio0Enabled,
                                onCheckedChange = { viewModel.toggleRadio0Enabled() }
                            )
                        }

                        if (uiState.radio0Enabled) {
                            Text(
                                text = "TX Power Level",
                                style = MaterialTheme.typography.labelMedium
                            )
                            TxPowerSelector(
                                selectedLevel = uiState.radio0TxPower,
                                onLevelSelected = viewModel::selectRadio0TxPower
                            )
                        }
                    }
                }

                // 5GHz Radio
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "5 GHz Radio",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Switch(
                                checked = uiState.radio1Enabled,
                                onCheckedChange = { viewModel.toggleRadio1Enabled() }
                            )
                        }

                        if (uiState.radio1Enabled) {
                            Text(
                                text = "TX Power Level",
                                style = MaterialTheme.typography.labelMedium
                            )
                            TxPowerSelector(
                                selectedLevel = uiState.radio1TxPower,
                                onLevelSelected = viewModel::selectRadio1TxPower
                            )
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

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // TTL Bypass Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable TTL modification")
                        Text(
                            text = "Bypass carrier tethering detection",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.ttlBypassEnabled,
                        onCheckedChange = { viewModel.toggleTtlBypass() }
                    )
                }

                if (uiState.ttlBypassEnabled) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "What is TTL modification?",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Mobile carriers detect tethering by checking TTL (Time To Live) values. " +
                                        "Packets from your device typically have TTL 64. When packets pass through " +
                                        "your router, TTL decrements by 1. Setting outgoing TTL to 65 makes tethered " +
                                        "traffic appear as if it's coming directly from your device (65 - 1 = 64 at carrier).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            OutlinedTextField(
                                value = uiState.ttlValue.toString(),
                                onValueChange = { newValue ->
                                    newValue.toIntOrNull()?.let { viewModel.updateTtlValue(it) }
                                },
                                label = { Text("TTL Value") },
                                modifier = Modifier.fillMaxWidth(),
                                supportingText = {
                                    Text("Default: 65 (recommended for most carriers)")
                                },
                                singleLine = true
                            )
                        }
                    }
                }
            }

            // Package Removal Section
            SettingsSection(
                title = "Remove Telemetry Packages",
                icon = Icons.Default.DeleteForever,
                enabled = true,
                onToggle = null
            ) {
                // Telemetry warning/info
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Remove packages that may phone home or collect data",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Note: Space won't be recovered as packages are in ROM. This disables functionality.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Select All Telemetry button
                OutlinedButton(
                    onClick = { viewModel.selectAllTelemetryPackages(true) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Select All Telemetry Packages (Recommended)")
                }

                // Telemetry & Cloud Services Section
                Text(
                    text = "Cloud & Telemetry Services",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlCloud,
                    onCheckedChange = { viewModel.toggleRemoveGlCloud() },
                    title = "GoodCloud (gl-cloud)",
                    description = "Remote management & cloud UI"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlMqtt,
                    onCheckedChange = { viewModel.toggleRemoveGlMqtt() },
                    title = "MQTT (gl-mqtt)",
                    description = "Cloud messaging protocol"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlRtty,
                    onCheckedChange = { viewModel.toggleRemoveGlRtty() },
                    title = "RTTY (gl-rtty)",
                    description = "Remote terminal access"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlTraffic,
                    onCheckedChange = { viewModel.toggleRemoveGlTraffic() },
                    title = "Traffic Monitor (gl-traffic)",
                    description = "Traffic monitoring/reporting"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlBigdata,
                    onCheckedChange = { viewModel.toggleRemoveGlBigdata() },
                    title = "Big Data (gl-bigdata)",
                    description = "Data collection/analytics"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlUpload,
                    onCheckedChange = { viewModel.toggleRemoveGlUpload() },
                    title = "Upload (gl-upload)",
                    description = "Upload functionality to cloud"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlSdk4Cloud,
                    onCheckedChange = { viewModel.toggleRemoveGlSdk4Cloud() },
                    title = "SDK4 Cloud (gl-sdk4-cloud)",
                    description = "Cloud batch management SDK"
                )

                // Network Services Section
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Network Services (Optional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlDdns,
                    onCheckedChange = { viewModel.toggleRemoveGlDdns() },
                    title = "Dynamic DNS (gl-ddns)",
                    description = "DDNS client service"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlTertf,
                    onCheckedChange = { viewModel.toggleRemoveGlTertf() },
                    title = "Tertf (gl-tertf)",
                    description = "Unknown telemetry function"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlGps,
                    onCheckedChange = { viewModel.toggleRemoveGlGps() },
                    title = "GPS (gl-gps)",
                    description = "GPS location reporting"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlS2s,
                    onCheckedChange = { viewModel.toggleRemoveGlS2s() },
                    title = "Site-to-Site VPN (gl-s2s)",
                    description = "GoodCloud S2S VPN - keep if using"
                )

                PackageRemovalCheckbox(
                    checked = uiState.removeGlSiderouter,
                    onCheckedChange = { viewModel.toggleRemoveGlSiderouter() },
                    title = "Siderouter (gl-siderouter)",
                    description = "Siderouter functionality"
                )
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { vpnFilePicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Choose File")
                        }
                        if (uiState.vpnProtocol == VpnProtocol.WIREGUARD) {
                            OutlinedButton(
                                onClick = { showQrScanner = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Scan QR Code")
                            }
                        }
                    }
                    Text(
                        text = uiState.vpnError ?: uiState.vpnConfigName.ifEmpty {
                            "Choose the .conf or .ovpn file from your VPN provider"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.vpnError != null) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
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
                title = "BlueMerle (Mudi IMEI)",
                icon = Icons.Default.SimCard,
                enabled = uiState.installBlueMerle,
                onToggle = viewModel::toggleInstallBlueMerle
            ) {
                Text(
                    text = "Blue-merle is SRLabs' package for changing the IMEI of a Mudi (GL-E750). " +
                            "Changing an IMEI is illegal in some countries; check before you use it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Installation source selector
                BlueMerleSourceDropdown(
                    selectedSource = uiState.blueMerleSource,
                    onSourceSelected = viewModel::selectBlueMerleSource,
                    enabled = uiState.installBlueMerle
                )

                // Show fetched version for GitHub sources
                if (uiState.blueMerleSource != BlueMerleSource.OPKG) {
                    if (uiState.blueMerleFetching) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Fetching version info...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else if (uiState.blueMerleFetchedVersion != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Version: ${uiState.blueMerleFetchedVersion}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "From GitHub releases",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = viewModel::fetchBlueMerleVersion) {
                                Icon(Icons.Default.Refresh, "Refresh version")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = viewModel::fetchBlueMerleVersion,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Fetch Version Info")
                        }
                    }
                }

                // Specific version input for GITHUB_SPECIFIC
                if (uiState.blueMerleSource == BlueMerleSource.GITHUB_SPECIFIC) {
                    OutlinedTextField(
                        value = uiState.blueMerleVersion,
                        onValueChange = viewModel::updateBlueMerleVersion,
                        label = { Text("Version (e.g., 3.1)") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.installBlueMerle,
                        supportingText = { Text("Specify version tag without 'v' prefix") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = uiState.blueMerleAllowUntested,
                        onCheckedChange = { viewModel.toggleBlueMerleAllowUntested() },
                        enabled = uiState.installBlueMerle
                    )
                    Text("Install even on firmware its authors have not tested")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // IMEI configuration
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

            // Firmware Settings Section
            SettingsSection(
                title = "Firmware Upgrade",
                icon = Icons.Default.SystemUpdate,
                enabled = uiState.upgradeFirmware,
                onToggle = viewModel::toggleUpgradeFirmware
            ) {
                // Warning message
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Firmware upgrade will reboot the router. Ensure stable power and do not interrupt the process.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                // Firmware source dropdown
                FirmwareSourceDropdown(
                    selectedSource = uiState.firmwareSource,
                    onSourceSelected = viewModel::selectFirmwareSource,
                    enabled = uiState.upgradeFirmware
                )

                // Show URL input for URL source
                if (uiState.firmwareSource == FirmwareSource.URL && uiState.upgradeFirmware) {
                    OutlinedTextField(
                        value = uiState.firmwareUrl,
                        onValueChange = viewModel::updateFirmwareUrl,
                        label = { Text("Firmware URL") },
                        modifier = Modifier.fillMaxWidth(),
                        supportingText = {
                            Text("Direct download link to firmware .bin file")
                        },
                        placeholder = { Text("https://dl.gl-inet.com/firmware/...") },
                        singleLine = true
                    )
                }

                if (uiState.firmwareSource == FirmwareSource.LOCAL_FILE && uiState.upgradeFirmware) {
                    OutlinedButton(
                        onClick = { firmwareFilePicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(uiState.firmwareFileName.ifEmpty { "Choose Firmware File" })
                    }
                }

                // Show detected router info if available
                if (uiState.detectedRouterModel.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Detected Model:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = uiState.detectedRouterModel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (uiState.currentFirmwareVersion.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Current Version:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = uiState.currentFirmwareVersion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Keep config option
                if (uiState.upgradeFirmware && uiState.firmwareSource != FirmwareSource.NONE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keep Current Configuration")
                            Text(
                                text = "Off: the router is factory-reset and none of the other settings on this page are applied. " +
                                    "On: they are applied after the upgrade. Do not use this between major versions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.firmwareKeepConfig,
                            onCheckedChange = { viewModel.toggleFirmwareKeepConfig() }
                        )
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
    enabled: Boolean,
    label: String = "MAC Vendor (OUI)"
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
            label = { Text(label) },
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

/**
 * BlueMerle source dropdown selector.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlueMerleSourceDropdown(
    selectedSource: BlueMerleSource,
    onSourceSelected: (BlueMerleSource) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it }
    ) {
        OutlinedTextField(
            value = selectedSource.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Installation Source") },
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
            BlueMerleSource.entries.forEach { source ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(source.displayName)
                            Text(
                                text = when (source) {
                                    BlueMerleSource.OPKG -> "Default package manager"
                                    BlueMerleSource.GITHUB_LATEST -> "Always get newest version"
                                    BlueMerleSource.GITHUB_SPECIFIC -> "Pin to specific version"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onSourceSelected(source)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * TX Power level selector with segmented buttons.
 */
@Composable
fun TxPowerSelector(
    selectedLevel: TxPowerLevel,
    onLevelSelected: (TxPowerLevel) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TxPowerLevel.entries.forEach { level ->
            OutlinedButton(
                onClick = { onLevelSelected(level) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                colors = if (level == selectedLevel) {
                    androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                } else {
                    androidx.compose.material3.ButtonDefaults.outlinedButtonColors()
                }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = when (level) {
                            TxPowerLevel.KEEP -> "Keep"
                            TxPowerLevel.LOW -> "Low"
                            TxPowerLevel.MEDIUM -> "Med"
                            TxPowerLevel.HIGH -> "High"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = if (level == TxPowerLevel.KEEP) "as is" else "${level.dbm} dBm",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

/**
 * Reusable checkbox for package removal options.
 */
@Composable
fun PackageRemovalCheckbox(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onCheckedChange() }
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Firmware source dropdown selector.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirmwareSourceDropdown(
    selectedSource: FirmwareSource,
    onSourceSelected: (FirmwareSource) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it }
    ) {
        OutlinedTextField(
            value = selectedSource.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Firmware Source") },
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
            FirmwareSource.entries.forEach { source ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(source.displayName)
                            Text(
                                text = when (source) {
                                    FirmwareSource.NONE -> "Skip firmware upgrade"
                                    FirmwareSource.URL -> "Download from a direct URL"
                                    FirmwareSource.LOCAL_FILE -> "Upload from device storage"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onSourceSelected(source)
                        expanded = false
                    }
                )
            }
        }
    }
}
