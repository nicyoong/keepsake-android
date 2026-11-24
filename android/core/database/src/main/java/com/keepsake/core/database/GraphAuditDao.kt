package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GraphAuditDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(row: GraphAuditEntity)

    @Query("SELECT * FROM graph_audit WHERE entityId = :entityId ORDER BY createdAt DESC LIMIT :limit")
    fun observeForEntity(entityId: String, limit: Int = 50): Flow<List<GraphAuditEntity>>

    @Query("SELECT * FROM graph_audit ORDER BY createdAt DESC LIMIT :limit")
    suspend fun recent(limit: Int = 100): List<GraphAuditEntity>
}
