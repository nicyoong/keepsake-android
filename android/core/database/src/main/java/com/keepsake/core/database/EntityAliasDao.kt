package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EntityAliasDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoring(rows: List<EntityAliasEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoring(row: EntityAliasEntity): Long

    @Query("SELECT * FROM entity_aliases WHERE entityId = :entityId ORDER BY normalizedAlias")
    suspend fun byEntity(entityId: String): List<EntityAliasEntity>

    @Query("SELECT * FROM entity_aliases WHERE entityId = :entityId ORDER BY normalizedAlias")
    fun observeForEntity(entityId: String): Flow<List<EntityAliasEntity>>

    @Query("SELECT * FROM entity_aliases WHERE normalizedAlias = :normalized ORDER BY entityId")
    suspend fun byNormalizedAlias(normalized: String): List<EntityAliasEntity>

    @Query("DELETE FROM entity_aliases WHERE entityId = :entityId")
    suspend fun deleteForEntity(entityId: String): Int
}
