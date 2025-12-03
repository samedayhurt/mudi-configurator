package com.glinet.configurator.app.di

import android.content.Context
import androidx.room.Room
import com.glinet.configurator.data.datasource.local.database.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import timber.log.Timber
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

    /**
     * Provides the Room database instance.
     *
     * The database is created on first access and cached as a singleton.
     * This ensures a single database connection for the entire application.
     *
     * @param context The application context needed to create the database
     * @return A singleton instance of [AppDatabase]
     */
    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        Timber.d("Creating AppDatabase instance")
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "mudi_configurator_db"
        )
            .fallbackToDestructiveMigration()
            .build()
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
