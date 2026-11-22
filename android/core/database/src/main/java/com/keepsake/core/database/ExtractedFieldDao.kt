package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtractedFieldDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(fields: List<ExtractedFieldEntity>)
    @Query("SELECT * FROM extracted_fields WHERE documentId = :documentId ORDER BY fieldName, sequence")
    suspend fun byDocument(documentId: String): List<ExtractedFieldEntity>
    @Query("SELECT * FROM extracted_fields WHERE documentId = :documentId ORDER BY fieldName, sequence")
    fun observeByDocument(documentId: String): Flow<List<ExtractedFieldEntity>>
    @Query("SELECT * FROM extracted_fields WHERE id = :id")
    suspend fun byId(id: String): ExtractedFieldEntity?
    @Query("DELETE FROM extracted_fields WHERE documentId = :documentId AND status = 'MACHINE'")
    suspend fun deleteMachineForDocument(documentId: String): Int
    @Query(
        "UPDATE extracted_fields SET status = :status, updatedAt = :at WHERE id = :id",
    )
    suspend fun updateStatus(id: String, status: String, at: Long): Int
    @Query(
        "UPDATE extracted_fields SET status = :status, value = :value, " +
            "normalizedValue = :normalized, updatedAt = :at WHERE id = :id",
    )
    suspend fun updateValue(
        id: String,
        status: String,
        value: String,
        normalized: String,
        at: Long,
    ): Int}
