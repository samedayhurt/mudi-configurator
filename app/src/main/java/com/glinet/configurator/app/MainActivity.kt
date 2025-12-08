package com.glinet.configurator.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.presentation.navigation.NavGraph
import com.glinet.configurator.presentation.ui.theme.MudiConfiguratorTheme
import javax.inject.Inject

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

    @Inject
    lateinit var sshConnectionHolder: SshConnectionHolder

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Timber.d("MainActivity created")

        setContent {
            MudiConfiguratorContent(sshConnectionHolder)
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
 *
 * @param sshConnectionHolder The SSH connection holder singleton
 */
@Composable
fun MudiConfiguratorContent(sshConnectionHolder: SshConnectionHolder) {
    MudiConfiguratorTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            NavGraph(sshConnectionHolder = sshConnectionHolder)
        }
    }
}
