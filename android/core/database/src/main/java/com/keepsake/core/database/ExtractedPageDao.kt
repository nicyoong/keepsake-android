package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtractedPageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ExtractedPageEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<ExtractedPageEntity>)

    @Query("SELECT * FROM extracted_pages WHERE documentId = :documentId ORDER BY pageNumber")
    suspend fun byDocument(documentId: String): List<ExtractedPageEntity>

    @Query("SELECT * FROM extracted_pages WHERE documentId = :documentId ORDER BY pageNumber")
    fun observeByDocument(documentId: String): Flow<List<ExtractedPageEntity>>

    @Query("DELETE FROM extracted_pages WHERE documentId = :documentId")
    suspend fun deleteForDocument(documentId: String): Int

    @Query("SELECT COUNT(*) FROM extracted_pages WHERE documentId = :documentId")
    suspend fun count(documentId: String): Int
}
