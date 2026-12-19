package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "automation_records",
    primaryKeys = ["accountId", "kind", "id"],
    indices = [
        androidx.room.Index(value = ["accountId", "kind", "dedupeKey"], unique = true),
        androidx.room.Index(value = ["accountId", "kind", "status"]),
        androidx.room.Index(value = ["kind", "processedAt", "nextAttemptAt"]),
    ],
)
data class AutomationRecordEntity(
    val accountId: String,
    val kind: String,
    val id: String,
    val dedupeKey: String,
    val status: String = "",
    val dueAt: Long? = null,
    val processedAt: Long? = null,
    val nextAttemptAt: Long? = null,
    val attempts: Int = 0,
    val sortKey: String = "",
    val payloadJson: String,
)

data class AutomationFieldRow(val fieldName: String, val value: String, val status: String)

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_records WHERE accountId = :accountId AND kind = :kind ORDER BY sortKey, id")
    suspend fun records(accountId: String, kind: String): List<AutomationRecordEntity>

    @Query("SELECT * FROM automation_records WHERE accountId = :accountId AND kind = :kind AND id = :id")
    suspend fun record(accountId: String, kind: String, id: String): AutomationRecordEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(row: AutomationRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: AutomationRecordEntity)

    @Query("DELETE FROM automation_records WHERE accountId = :accountId AND kind = :kind AND id = :id")
    suspend fun delete(accountId: String, kind: String, id: String): Int

    @Query("SELECT * FROM automation_records WHERE kind = 'EVENT' AND processedAt IS NULL AND (nextAttemptAt IS NULL OR nextAttemptAt <= :now) ORDER BY sortKey, id LIMIT :limit")
    suspend fun pendingEvents(now: Long, limit: Int): List<AutomationRecordEntity>

    @Query("UPDATE automation_records SET processedAt = :at WHERE accountId = :accountId AND kind = 'EVENT' AND id = :eventId")
    suspend fun markEventProcessed(accountId: String, eventId: String, at: Long): Int

    @Query("UPDATE automation_records SET attempts = attempts + 1, nextAttemptAt = :nextAttemptAt WHERE accountId = :accountId AND kind = 'EVENT' AND id = :eventId AND processedAt IS NULL")
    suspend fun markEventRetry(accountId: String, eventId: String, nextAttemptAt: Long?): Int

    @Query("SELECT * FROM automation_records WHERE accountId = :accountId AND kind = :kind ORDER BY sortKey, id")
    fun observe(accountId: String, kind: String): Flow<List<AutomationRecordEntity>>

    @Query("SELECT fieldName, COALESCE(NULLIF(normalizedValue, ''), value) AS value, status FROM extracted_fields WHERE documentId = :documentId ORDER BY fieldName, sequence")
    suspend fun fields(documentId: String): List<AutomationFieldRow>

    @Query("SELECT category FROM document_analysis WHERE documentId = :documentId")
    suspend fun category(documentId: String): String?
}
