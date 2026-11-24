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

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoring(entity: EntityRecord): Long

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

    @Query("SELECT * FROM entities WHERE entityType IN (:types) AND deletedAt IS NULL ORDER BY canonicalName")
    suspend fun byTypes(types: List<String>): List<EntityRecord>

    @Query("UPDATE entities SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun softDelete(id: String, at: Long): Int

    @Query("UPDATE entities SET deletedAt = NULL, updatedAt = :at WHERE id = :id")
    suspend fun restore(id: String, at: Long): Int
}
