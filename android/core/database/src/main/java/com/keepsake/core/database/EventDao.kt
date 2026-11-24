package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EventEntity)

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun byId(id: String): EventEntity?

    @Query("SELECT * FROM events WHERE documentId = :documentId AND deletedAt IS NULL ORDER BY eventDate, startAt")
    fun observeForDocument(documentId: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE documentId = :documentId AND deletedAt IS NULL ORDER BY eventDate, startAt")
    suspend fun byDocument(documentId: String): List<EventEntity>

    @Query("SELECT * FROM events WHERE entityId = :entityId AND deletedAt IS NULL ORDER BY eventDate, startAt")
    suspend fun byEntity(entityId: String): List<EventEntity>

    @Query("DELETE FROM events WHERE documentId = :documentId AND verificationStatus = 'MACHINE'")
    suspend fun deleteMachineForDocument(documentId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<EventDocumentEntity>)
}
