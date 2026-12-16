package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Query
import java.time.LocalDate

@Dao
interface AssistantGraphDao {
    @Query(
        "SELECT e.id AS eventId, e.documentId AS documentId, d.title AS documentTitle, d.version AS documentVersion, " +
            "d.createdAt AS documentCreatedAt, a.category AS category, e.title AS title, e.description AS description, " +
            "e.eventDate AS eventDate, e.verificationStatus AS verificationStatus, e.confidence AS confidence, " +
            "e.evidencePage AS evidencePage, e.evidenceChunkId AS evidenceChunkId, e.evidenceText AS evidenceText " +
            "FROM events e JOIN documents d ON d.id = e.documentId LEFT JOIN document_analysis a ON a.documentId = d.id " +
            "WHERE e.deletedAt IS NULL AND e.verificationStatus != 'REJECTED' AND d.deletedAt IS NULL " +
            "AND (:categoryCount = 0 OR a.category IN (:categories)) " +
            "AND (:from IS NULL OR COALESCE(e.eventDate, date(e.startAt / 1000, 'unixepoch')) >= :from) " +
            "AND (:to IS NULL OR COALESCE(e.eventDate, date(e.startAt / 1000, 'unixepoch')) <= :to) " +
            "ORDER BY COALESCE(e.eventDate, date(e.startAt / 1000, 'unixepoch')) ASC LIMIT :limit",
    )
    suspend fun events(
        categories: List<String>, categoryCount: Int, from: LocalDate?, to: LocalDate?, limit: Int,
    ): List<EventRow>

}
data class EventRow(
    val eventId: String, val documentId: String?, val documentTitle: String?, val documentVersion: Int?,
    val documentCreatedAt: Long?, val category: String?, val title: String, val description: String?,
    val eventDate: String?, val verificationStatus: String, val confidence: String?,
    val evidencePage: Int?, val evidenceChunkId: String?, val evidenceText: String?,
)

data class EntityRow(
    val entityId: String, val entityType: String, val canonicalName: String, val documentId: String,
    val documentTitle: String, val documentVersion: Int, val documentCreatedAt: Long, val category: String?,
)
