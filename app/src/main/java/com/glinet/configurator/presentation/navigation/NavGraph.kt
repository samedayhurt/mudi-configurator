package com.glinet.configurator.presentation.navigation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.presentation.ui.comparison.ConfigurationComparisonScreen
import com.glinet.configurator.presentation.ui.connection.RouterConnectionScreen
import com.glinet.configurator.presentation.ui.esim.EsimScreen
import com.glinet.configurator.presentation.ui.orchestrator.ConfigurationOrchestratorScreen
import com.glinet.configurator.presentation.ui.settings.ConfigurationSettingsScreen

/**
 * Navigation route definitions for the application
 */
object NavRoutes {
    const val CONNECTION = "connection"
    const val SETTINGS = "settings"
    const val ESIM = "esim"
    const val ORCHESTRATOR = "orchestrator"
    const val COMPARISON = "comparison"
    const val COMPLETION = "completion"
}

/**
 * Main navigation graph for the configurator application.
 *
 * Defines the navigation structure and transitions between screens:
 * 1. Connection screen - Enter router credentials
 * 2. Orchestrator screen - Run configuration steps
 * 3. Completion screen - Show success message
 *
 * @param sshConnectionHolder The SSH connection holder singleton
 * @param navController The navigation controller managing the graph
 * @param modifier Modifier for the NavHost
 */
@Composable
fun NavGraph(
    sshConnectionHolder: SshConnectionHolder,
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = NavRoutes.CONNECTION,
        modifier = modifier
    ) {
        // Connection Screen
        composable(NavRoutes.CONNECTION) {
            RouterConnectionScreen(
                onConnectionSuccess = {
                    navController.navigate(NavRoutes.SETTINGS) {
                        // Remove connection screen from back stack
                        popUpTo(NavRoutes.CONNECTION) { inclusive = true }
                    }
                }
            )
        }

        // Configuration Settings Screen
        composable(NavRoutes.SETTINGS) {
            ConfigurationSettingsScreen(
                // Settings stay on the back stack so they can be corrected.
                onProceed = { navController.navigate(NavRoutes.ORCHESTRATOR) },
                onManageEsim = { navController.navigate(NavRoutes.ESIM) },
                onBack = {
                    navController.navigate(NavRoutes.CONNECTION) {
                        popUpTo(NavRoutes.SETTINGS) { inclusive = true }
                    }
                },
                sshConnectionHolder = sshConnectionHolder
            )
        }

        // eSIM card, a side trip from the settings
        composable(NavRoutes.ESIM) {
            EsimScreen(onBack = { navController.popBackStack() })
        }

        // Configuration Orchestrator Screen
        composable(NavRoutes.ORCHESTRATOR) {
            ConfigurationOrchestratorScreen(
                onConfigurationComplete = {
                    navController.navigate(NavRoutes.COMPARISON) {
                        // Remove orchestrator screen from back stack
                        popUpTo(NavRoutes.ORCHESTRATOR) { inclusive = true }
                    }
                },
                sshConnectionHolder = sshConnectionHolder
            )
        }

        // Configuration Comparison Screen
        composable(NavRoutes.COMPARISON) {
            ConfigurationComparisonScreen(
                onFinish = {
                    navController.navigate(NavRoutes.COMPLETION) {
                        // Remove comparison screen from back stack
                        popUpTo(NavRoutes.COMPARISON) { inclusive = true }
                    }
                }
            )
        }

        // Completion Screen
        composable(NavRoutes.COMPLETION) {
            CompletionScreen(
                onFinish = {
                    navController.navigate(NavRoutes.CONNECTION) {
                        // Clear back stack and restart
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}

/**
 * Completion screen shown after successful configuration
 *
 * @param onFinish Callback when user finishes
 * @param modifier Modifier for the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletionScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuration Complete") }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Setup Wizard Complete",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Text(
                text = "Your router has been successfully configured. You can now manage it using the configurator app.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 32.dp),
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Finish")
            }
        }
    }
}
