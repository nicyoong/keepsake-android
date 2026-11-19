package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RelationshipDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RelationshipEntity)

    @Query("SELECT * FROM relationships WHERE id = :id")
    suspend fun byId(id: String): RelationshipEntity?

    @Query(
        "SELECT * FROM relationships WHERE sourceEntityId = :entityId " +
            "OR targetEntityId = :entityId ORDER BY relationType",
    )
    fun observeForEntity(entityId: String): Flow<List<RelationshipEntity>>

    @Query("SELECT COUNT(*) FROM relationships WHERE documentId = :documentId")
    suspend fun countForDocument(documentId: String): Int
}
