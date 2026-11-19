package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface DocumentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DocumentEntity)

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun byId(id: String): DocumentEntity?

    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    suspend fun all(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE contentHash = :hash")
    suspend fun byContentHash(hash: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE state = :state")
    suspend fun byState(state: String): List<DocumentEntity>
}

@Dao
interface ChunkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ChunkEntity)

    @Query("SELECT * FROM chunks WHERE documentId = :documentId ORDER BY seq")
    suspend fun byDocument(documentId: String): List<ChunkEntity>

    @Query("SELECT * FROM chunks WHERE id = :id")
    suspend fun byId(id: String): ChunkEntity?
}
