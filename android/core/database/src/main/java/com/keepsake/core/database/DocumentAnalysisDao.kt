package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentAnalysisDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DocumentAnalysisEntity)
    @Query("SELECT * FROM document_analysis WHERE documentId = :documentId")
    suspend fun byDocument(documentId: String): DocumentAnalysisEntity?
    @Query("SELECT * FROM document_analysis WHERE documentId = :documentId")
    fun observeByDocument(documentId: String): Flow<DocumentAnalysisEntity?>
    @Query(
        "UPDATE document_analysis SET category = :category, categoryConfidence = 'HIGH', " +
            "categoryMethod = 'USER', categoryStatus = :status, reviewRequired = 0, " +
            "updatedAt = :at WHERE documentId = :documentId",
    )
    suspend fun updateCategory(
        documentId: String,
        category: String,
        status: String,
        at: Long,
    ): Int
}
