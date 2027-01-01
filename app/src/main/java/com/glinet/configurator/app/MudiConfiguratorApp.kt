package com.glinet.configurator.app

import android.app.Application
import com.glinet.configurator.BuildConfig
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import java.io.File

/**
 * Main application class for the Mudi Configurator.
 *
 * This class is responsible for:
 * - Initializing Hilt dependency injection
 * - Setting up Timber logging
 * - Performing one-time initialization tasks
 *
 * Hilt will automatically generate the necessary dependency injection code
 * using this annotation.
 */
@HiltAndroidApp
class MudiConfiguratorApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize Timber logging
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            // In production, you might want to plant a custom release tree
            Timber.plant(ReleaseTree())
        }

        // Version 1.0 saved the WiFi password here in plain text.
        File(filesDir, "datastore/configuration_progress.preferences_pb").delete()

        Timber.d("Mudi Configurator Application initialized")
    }

    /**
     * A custom Timber tree for release builds that logs less verbose information.
     * This helps reduce log output in production while still capturing important errors.
     */
    private class ReleaseTree : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            // Only log errors and warnings in production
            if (priority >= android.util.Log.WARN) {
                android.util.Log.println(priority, tag, message)
                if (t != null) {
                    android.util.Log.println(priority, tag, android.util.Log.getStackTraceString(t))
                }
            }
        }
    }
}
