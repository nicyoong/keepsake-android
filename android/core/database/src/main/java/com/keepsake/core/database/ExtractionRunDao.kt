package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ExtractionRunDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ExtractionRunEntity)

    @Query("SELECT MAX(extractionVersion) FROM extraction_runs WHERE documentId = :documentId")
    suspend fun latestVersion(documentId: String): Int?

    @Query(
        "SELECT * FROM extraction_runs WHERE documentId = :documentId " +
            "ORDER BY extractionVersion DESC",
    )
    suspend fun byDocument(documentId: String): List<ExtractionRunEntity>

    @Query("SELECT COUNT(*) FROM extraction_runs WHERE documentId = :documentId")
    suspend fun count(documentId: String): Int
}
