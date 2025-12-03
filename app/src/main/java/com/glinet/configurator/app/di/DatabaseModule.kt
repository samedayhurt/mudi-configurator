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
 * Database-related dependency injection module.
 *
 * This module provides singleton instances of:
 * - Room database
 * - Database access objects (DAOs)
 *
 * All database operations are managed through these DI-provided instances
 * to ensure consistency and proper lifecycle management.
 *
 * Annotated with:
 * - @Module: Marks this class as a Dagger module
 * - @InstallIn(SingletonComponent::class): Installs this module in the SingletonComponent
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "mudi_configurator_db"

    /**
     * Provides the Room database instance as a singleton.
     *
     * The database is configured with:
     * - Fallback to destructive migration for schema changes
     *   (In production, implement proper migrations using Migration classes)
     * - WAL (Write-Ahead Logging) enabled by default in Room
     * - Single connection for the entire application lifecycle
     *
     * @param context The application context needed to create the database
     * @return A singleton instance of AppDatabase
     */
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        Timber.d("Creating Room database instance: $DATABASE_NAME")
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .enableMultiInstanceInvalidation()
            .build()
    }

    /**
     * Optional: Provide access to specific DAOs directly if needed.
     *
     * If you have DAOs that are used by multiple repositories or services,
     * you can provide them directly here instead of accessing through the database.
     *
     * Example:
     * @Provides
     * @Singleton
     * fun provideRouterConfigDao(database: AppDatabase): RouterConfigDao {
     *     return database.routerConfigDao()
     * }
     */
}
