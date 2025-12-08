package com.glinet.configurator.data.datasource.local.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for storing saved router connections.
 */
@Entity(tableName = "router_connections")
data class RouterConnectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val ipAddress: String,
    val port: Int = 22,
    val username: String = "root",
    val lastConnected: Long = System.currentTimeMillis()
)
