package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** One event row with the display fields of its primary source document. */
data class TimelineRow(
    @Embedded val event: EventEntity,
    val documentTitle: String?,
    val documentType: String?,
)

/** Event count for one local calendar day, used by the calendar density dots. */
data class DateCount(val day: String, val total: Int)

private const val EFFECTIVE_DAY =
    "COALESCE(e.eventDate, date((e.startAt + :offsetMillis) / 1000, 'unixepoch'))"

private const val VISIBLE =
    "e.deletedAt IS NULL AND e.verificationStatus != 'REJECTED'" +
        " AND (:includeDismissed = 1 OR e.dismissedAt IS NULL)" +
        " AND (:includeCompleted = 1 OR e.completedAt IS NULL)"

@Dao
interface TimelineEventDao {

    @Query(
        "SELECT e.*, d.title AS documentTitle, d.type AS documentType FROM events e " +
            "LEFT JOIN documents d ON d.id = e.documentId WHERE $VISIBLE " +
            "AND (:from IS NULL OR $EFFECTIVE_DAY >= :from) " +
            "AND (:to IS NULL OR $EFFECTIVE_DAY <= :to) " +
            "AND (:categoryCount = 0 OR e.category IN (:categories)) " +
            "AND (:verificationCount = 0 OR e.verificationStatus IN (:verification)) " +
            "AND (:documentId IS NULL OR e.documentId = :documentId OR EXISTS " +
            "(SELECT 1 FROM event_documents ed WHERE ed.eventId = e.id " +
            "AND ed.documentId = :documentId)) " +
            "ORDER BY $EFFECTIVE_DAY ASC, e.startAt ASC, e.id ASC LIMIT :limit",
    )
    fun observeWindow(
        offsetMillis: Long,
        includeDismissed: Int,
        includeCompleted: Int,
        from: LocalDate?,
        to: LocalDate?,
        categories: List<String>,
        categoryCount: Int,
        verification: List<String>,
        verificationCount: Int,
        documentId: String?,
        limit: Int,
    ): Flow<List<TimelineRow>>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun byId(id: String): EventEntity?

    @Query("SELECT * FROM events WHERE id = :id")
    fun observeById(id: String): Flow<EventEntity?>

    @Query("SELECT * FROM events WHERE documentId = :documentId AND deletedAt IS NULL")
    suspend fun forDocument(documentId: String): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EventEntity): Long

    @Query(
        "UPDATE events SET title = :title, description = :description, category = :category, " +
            "eventType = :eventType, eventDate = :eventDate, startAt = :startAt, endAt = :endAt, " +
            "allDay = :allDay, eventTimeZone = :zone, reminderLeadDays = :leads, " +
            "verificationStatus = :status, updatedAt = :at, version = version + 1 WHERE id = :id",
    )
    suspend fun updateFields(
        id: String,
        title: String,
        description: String?,
        category: String,
        eventType: String?,
        eventDate: LocalDate?,
        startAt: Long?,
        endAt: Long?,
        allDay: Boolean,
        zone: String?,
        leads: String?,
        status: String,
        at: Long,
    ): Int

    @Query(
        "UPDATE events SET completedAt = :at, updatedAt = :at, version = version + 1 " +
            "WHERE id = :id",
    )
    suspend fun setCompleted(id: String, at: Long): Int

    @Query(
        "UPDATE events SET dismissedAt = :at, updatedAt = :at, version = version + 1 " +
            "WHERE id = :id",
    )
    suspend fun setDismissed(id: String, at: Long): Int

    @Query(
        "UPDATE events SET verificationStatus = :status, updatedAt = :at, version = version + 1 " +
            "WHERE id = :id",
    )
    suspend fun setVerification(id: String, status: String, at: Long): Int

    @Query("SELECT COUNT(*) FROM events e WHERE $VISIBLE AND $EFFECTIVE_DAY = :day")
    fun observeCountOn(
        day: LocalDate,
        offsetMillis: Long,
        includeDismissed: Int,
        includeCompleted: Int,
    ): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM events e WHERE $VISIBLE AND $EFFECTIVE_DAY < :day " +
            "AND e.completedAt IS NULL AND e.category IN (:deadlineCategories)",
    )
    fun observeOverdue(
        day: LocalDate,
        offsetMillis: Long,
        includeDismissed: Int,
        includeCompleted: Int,
        deadlineCategories: List<String>,
    ): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM events e WHERE $VISIBLE AND $EFFECTIVE_DAY BETWEEN :day AND :until " +
            "AND e.completedAt IS NULL AND e.category IN (:deadlineCategories)",
    )
    fun observeDeadlineCount(
        day: LocalDate,
        until: LocalDate,
        offsetMillis: Long,
        includeDismissed: Int,
        includeCompleted: Int,
        deadlineCategories: List<String>,
    ): Flow<Int>

    @Query("SELECT COUNT(*) FROM events e WHERE $VISIBLE")
    fun observeTotal(
        includeDismissed: Int,
        includeCompleted: Int,
    ): Flow<Int>

    @Query(
        "SELECT e.*, d.title AS documentTitle, d.type AS documentType FROM events e " +
            "LEFT JOIN documents d ON d.id = e.documentId WHERE $VISIBLE " +
            "AND $EFFECTIVE_DAY >= :day AND e.completedAt IS NULL " +
            "AND e.category IN (:deadlineCategories) " +
            "ORDER BY $EFFECTIVE_DAY ASC, e.startAt ASC LIMIT 1",
    )
    suspend fun nextDeadline(
        day: LocalDate,
        offsetMillis: Long,
        includeDismissed: Int,
        includeCompleted: Int,
        deadlineCategories: List<String>,
    ): TimelineRow?

    @Query(
        "SELECT $EFFECTIVE_DAY AS day, COUNT(*) AS total FROM events e WHERE $VISIBLE " +
            "AND $EFFECTIVE_DAY BETWEEN :from AND :to GROUP BY day ORDER BY day",
    )
    fun observeDensity(
        offsetMillis: Long,
        includeDismissed: Int,
        includeCompleted: Int,
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<DateCount>>

    @Query("UPDATE events SET completedAt = NULL, updatedAt = :at, version = version + 1 WHERE id = :id")
    suspend fun clearCompleted(id: String, at: Long): Int

    @Query(
        "SELECT id, title, type FROM documents WHERE deletedAt IS NULL ORDER BY title COLLATE NOCASE",
    )
    suspend fun documents(): List<TimelineDocumentRow>

    @Query("DELETE FROM event_documents WHERE eventId = :eventId")
    suspend fun deleteLinks(eventId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<EventDocumentEntity>)

    @Query("SELECT * FROM event_documents WHERE eventId IN (:eventIds)")
    suspend fun linksFor(eventIds: List<String>): List<EventDocumentEntity>
}
