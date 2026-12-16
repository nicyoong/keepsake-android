package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReconciliationFindingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(findings: List<ReconciliationFindingEntity>)

    @Query(
        "DELETE FROM reconciliation_findings WHERE " +
            "(leftDocumentId = :firstDocumentId AND rightDocumentId = :secondDocumentId) OR " +
            "(leftDocumentId = :secondDocumentId AND rightDocumentId = :firstDocumentId)",
    )
    suspend fun deletePair(firstDocumentId: String, secondDocumentId: String)

    @Query(
        "SELECT * FROM reconciliation_findings " +
            "WHERE leftDocumentId = :documentId OR rightDocumentId = :documentId " +
            "ORDER BY kind = 'SHARED_IDENTIFIER', fieldName",
    )
    fun observeForDocument(documentId: String): Flow<List<ReconciliationFindingEntity>>

    @Query("SELECT * FROM reconciliation_findings WHERE id = :id")
    suspend fun byId(id: String): ReconciliationFindingEntity?
}
