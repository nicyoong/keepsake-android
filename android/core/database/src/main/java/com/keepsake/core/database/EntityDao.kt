package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EntityDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun upsert(entity: EntityRecord)

    @Query("SELECT * FROM entities WHERE id = :id")
    suspend fun byId(id: String): EntityRecord?

    @Query("DELETE FROM entities WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("SELECT * FROM entities WHERE entityType = :type AND deletedAt IS NULL ORDER BY canonicalName")
    fun observeByType(type: String): Flow<List<EntityRecord>>

    @Query(
        "SELECT * FROM entities WHERE entityType = :type AND normalizedName = :name " +
            "AND deletedAt IS NULL LIMIT 1",
    )
    suspend fun findByNormalizedName(type: String, name: String): EntityRecord?
}
