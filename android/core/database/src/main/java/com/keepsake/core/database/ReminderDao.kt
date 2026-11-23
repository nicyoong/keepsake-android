package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ReminderEntity>)

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun byId(id: String): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE eventId = :eventId ORDER BY triggerAt")
    fun observeForEvent(eventId: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE eventId = :eventId ORDER BY triggerAt")
    suspend fun forEvent(eventId: String): List<ReminderEntity>

    @Query(
        "SELECT * FROM reminders WHERE enabled = 1 AND state = 'SCHEDULED' " +
            "AND triggerAt >= :earliest ORDER BY triggerAt LIMIT :limit",
    )
    suspend fun pending(earliest: Long, limit: Int): List<ReminderEntity>

    @Query(
        "UPDATE reminders SET enabled = :enabled, updatedAt = :at, version = version + 1 " +
            "WHERE id = :id",
    )
    suspend fun setEnabled(id: String, enabled: Boolean, at: Long): Int

    @Query(
        "UPDATE reminders SET state = 'SCHEDULED', enabled = 1, failureReason = NULL, " +
            "lastScheduledAt = :at WHERE id IN (:ids)",
    )
    suspend fun markScheduled(ids: List<String>, at: Long): Int

    @Query("UPDATE reminders SET state = 'DELIVERED', deliveredAt = :at WHERE id = :id")
    suspend fun markDelivered(id: String, at: Long): Int

    @Query(
        "UPDATE reminders SET state = 'FAILED', failureReason = :reason WHERE id = :id",
    )
    suspend fun markFailed(id: String, reason: String): Int

    @Query("UPDATE reminders SET state = 'CANCELLED', enabled = 0 WHERE id = :id")
    suspend fun cancel(id: String): Int

    @Query("UPDATE reminders SET state = 'CANCELLED', enabled = 0 WHERE eventId = :eventId")
    suspend fun cancelForEvent(eventId: String): Int

    @Query("SELECT * FROM reminder_policies")
    fun observePolicies(): Flow<List<ReminderPolicyEntity>>

    @Query("SELECT * FROM reminder_policies")
    suspend fun policies(): List<ReminderPolicyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPolicies(entities: List<ReminderPolicyEntity>)
}
