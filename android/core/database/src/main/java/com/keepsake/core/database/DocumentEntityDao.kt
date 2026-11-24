package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentEntityDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(relation: DocumentEntityRelation)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(relations: List<DocumentEntityRelation>)

    @Query(
        "SELECT e.* FROM entities e INNER JOIN document_entities de ON de.entityId = e.id " +
            "WHERE de.documentId = :documentId AND e.deletedAt IS NULL ORDER BY e.canonicalName",
    )
    fun observeEntitiesForDocument(documentId: String): Flow<List<EntityRecord>>

    @Query("SELECT COUNT(*) FROM document_entities WHERE documentId = :documentId")
    suspend fun countForDocument(documentId: String): Int

    @Query("SELECT documentId FROM document_entities WHERE entityId = :entityId")
    suspend fun documentIds(entityId: String): List<String>

    @Query("DELETE FROM document_entities WHERE documentId = :documentId AND entityId = :entityId")
    suspend fun unlink(documentId: String, entityId: String): Int

    @Query("DELETE FROM document_entities WHERE documentId = :documentId")
    suspend fun deleteForDocument(documentId: String): Int
}
