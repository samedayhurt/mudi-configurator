package com.glinet.configurator.app.di

import android.content.Context
import com.glinet.configurator.core.connection.SshConnectionHolder
import com.glinet.configurator.core.router.RouterScript
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Application-level dependency injection module.
 *
 * This module provides singleton-scoped dependencies that are used throughout
 * the entire application lifecycle. These dependencies are created once and
 * shared across all components.
 *
 * Annotated with:
 * - @Module: Marks this class as a Dagger module
 * - @InstallIn(SingletonComponent::class): Installs this module in the SingletonComponent,
 *   which means all provided dependencies will be singletons
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /** Provides the router script, read from the copy bundled with the app. */
    @Provides
    @Singleton
    fun provideRouterScript(
        @ApplicationContext context: Context,
        sshConnectionHolder: SshConnectionHolder
    ): RouterScript = RouterScript(sshConnectionHolder) {
        context.assets.open(RouterScript.ASSET_NAME).use { it.readBytes() }
    }

    /**
     * Provides the application context as a singleton.
     *
     * This can be injected into components that need access to the Application context
     * but don't have direct access to it.
     *
     * @param context The application context
     * @return The application context
     */
    @Provides
    @Singleton
    fun provideApplicationContext(
        @ApplicationContext context: Context
    ): Context {
        return context
    }
}
