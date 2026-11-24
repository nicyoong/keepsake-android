package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EntityMergeDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(row: EntityMergeEntity)

    @Query("SELECT * FROM entity_merges WHERE id = :id")
    suspend fun byId(id: String): EntityMergeEntity?

    @Query(
        "SELECT * FROM entity_merges WHERE targetEntityId = :targetId " +
            "ORDER BY createdAt DESC LIMIT :limit",
    )
    fun observeForTarget(targetId: String, limit: Int = 20): Flow<List<EntityMergeEntity>>

    @Query(
        "SELECT * FROM entity_merges WHERE targetEntityId = :targetId " +
            "ORDER BY createdAt DESC LIMIT :limit",
    )
    suspend fun byTarget(targetId: String, limit: Int = 20): List<EntityMergeEntity>

    @Query(
        "UPDATE entity_merges SET status = 'UNDONE', undoneAt = :at WHERE id = :id AND status = 'APPLIED'",
    )
    suspend fun markUndone(id: String, at: Long): Int
}
