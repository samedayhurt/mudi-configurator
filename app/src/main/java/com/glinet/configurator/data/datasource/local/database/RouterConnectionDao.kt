package com.glinet.configurator.data.datasource.local.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for router connections.
 */
@Dao
interface RouterConnectionDao {

    @Query("SELECT * FROM router_connections ORDER BY lastConnected DESC")
    fun getAllConnections(): Flow<List<RouterConnectionEntity>>

    @Query("SELECT * FROM router_connections WHERE id = :id")
    suspend fun getConnectionById(id: Long): RouterConnectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConnection(connection: RouterConnectionEntity): Long

    @Update
    suspend fun updateConnection(connection: RouterConnectionEntity)

    @Delete
    suspend fun deleteConnection(connection: RouterConnectionEntity)

    @Query("DELETE FROM router_connections WHERE id = :id")
    suspend fun deleteConnectionById(id: Long)
}
