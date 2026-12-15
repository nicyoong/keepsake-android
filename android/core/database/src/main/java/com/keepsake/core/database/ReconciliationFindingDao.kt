package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ReconciliationFindingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(findings: List<ReconciliationFindingEntity>)

    @Query(
        "SELECT * FROM reconciliation_findings " +
            "WHERE leftDocumentId = :documentId OR rightDocumentId = :documentId " +
            "ORDER BY kind = 'SHARED_IDENTIFIER', fieldName",
    )
    suspend fun forDocument(documentId: String): List<ReconciliationFindingEntity>

    @Query("SELECT * FROM reconciliation_findings WHERE id = :id")
    suspend fun byId(id: String): ReconciliationFindingEntity?
}
