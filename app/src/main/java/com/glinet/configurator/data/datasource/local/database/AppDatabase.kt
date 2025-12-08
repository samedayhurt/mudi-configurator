package com.glinet.configurator.data.datasource.local.database

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Main Room database for the Mudi Configurator application.
 *
 * This database stores persistent configuration data such as:
 * - Saved router connections
 * - VPN configurations
 * - User preferences
 */
@Database(
    entities = [RouterConnectionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun routerConnectionDao(): RouterConnectionDao
}
