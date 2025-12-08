package com.glinet.configurator.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

/**
 * Main activity for the Mudi Configurator application.
 *
 * This activity:
 * - Serves as the entry point to the Jetpack Compose UI
 * - Is annotated with @AndroidEntryPoint to enable Hilt dependency injection
 * - Sets up the navigation graph using Jetpack Navigation Compose
 * - Applies the Material 3 theme to all Compose content
 *
 * Hilt will inject any dependencies defined in the DI modules into this activity.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Timber.d("MainActivity created")

        setContent {
            MudiConfiguratorContent()
        }
    }
}

/**
 * Root composable function for the Mudi Configurator application.
 *
 * This sets up:
 * - Material 3 theme
 * - Navigation graph
 * - Overall surface/background
 */
@Composable
fun MudiConfiguratorContent() {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val navController = rememberNavController()

            NavHost(
                navController = navController,
                startDestination = "home"
            ) {
                composable("home") {
                    HomeScreen()
                }
            }
        }
    }
}

/**
 * Placeholder home screen composable.
 * Replace with actual home screen implementation.
 */
@Composable
fun HomeScreen() {
    // Placeholder for home screen UI
    // This will be replaced with actual implementation
    androidx.compose.material3.Text("Welcome to Mudi Configurator")
}
