package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentVersionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: DocumentVersionEntity)

    @Query("SELECT * FROM document_versions WHERE documentId = :documentId ORDER BY versionNumber DESC")
    fun observeVersions(documentId: String): Flow<List<DocumentVersionEntity>>

    @Query("SELECT * FROM document_versions WHERE documentId = :documentId ORDER BY versionNumber DESC LIMIT 1")
    suspend fun latest(documentId: String): DocumentVersionEntity?

    @Query("SELECT COUNT(*) FROM document_versions WHERE documentId = :documentId")
    suspend fun count(documentId: String): Int
}
