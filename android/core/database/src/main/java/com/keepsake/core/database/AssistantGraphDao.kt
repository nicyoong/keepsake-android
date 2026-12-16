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

    @Query(
        "SELECT e.id AS entityId, e.entityType AS entityType, e.canonicalName AS canonicalName, " +
            "de.documentId AS documentId, d.title AS documentTitle, d.version AS documentVersion, " +
            "d.createdAt AS documentCreatedAt, a.category AS category FROM entities e " +
            "JOIN document_entities de ON de.entityId = e.id JOIN documents d ON d.id = de.documentId " +
            "LEFT JOIN document_analysis a ON a.documentId = d.id " +
            "WHERE e.deletedAt IS NULL AND d.deletedAt IS NULL " +
            "AND (LOWER(e.normalizedName) LIKE :pattern OR LOWER(e.canonicalName) LIKE :pattern) " +
            "ORDER BY e.canonicalName ASC, d.createdAt DESC LIMIT :limit",
    )
    suspend fun entities(pattern: String, limit: Int): List<EntityRow>

    @Query(
        "SELECT r.id AS relationshipId, r.relationType AS relationType, r.description AS description, " +
            "r.evidenceQuote AS evidenceQuote, r.evidencePage AS evidencePage, r.verificationStatus AS verificationStatus, " +
            "r.documentId AS documentId, d.title AS documentTitle, d.version AS documentVersion, " +
            "d.createdAt AS documentCreatedAt, a.category AS category FROM graph_relationships r " +
            "JOIN entities s ON s.id = r.sourceNodeId JOIN entities t ON t.id = r.targetNodeId " +
            "JOIN documents d ON d.id = r.documentId LEFT JOIN document_analysis a ON a.documentId = d.id " +
            "WHERE r.documentId IS NOT NULL AND d.deletedAt IS NULL " +
            "AND (LOWER(s.canonicalName) LIKE :pattern OR LOWER(t.canonicalName) LIKE :pattern) " +
            "ORDER BY r.id LIMIT :limit",
    )
    suspend fun relationships(pattern: String, limit: Int): List<RelationshipRow>

    @Query(
        "SELECT f.id AS findingId, f.kind AS kind, f.fieldName AS fieldName, f.message AS message, " +
            "f.leftDocumentId AS leftDocumentId, f.leftFieldId AS leftFieldId, f.leftValue AS leftValue, f.leftCurrency AS leftCurrency, " +
            "f.rightDocumentId AS rightDocumentId, f.rightFieldId AS rightFieldId, f.rightValue AS rightValue, f.rightCurrency AS rightCurrency, " +
            "l.title AS leftTitle, l.version AS leftVersion, l.createdAt AS leftCreatedAt, la.category AS leftCategory, " +
            "r.title AS rightTitle, r.version AS rightVersion, r.createdAt AS rightCreatedAt, ra.category AS rightCategory " +
            "FROM reconciliation_findings f JOIN documents l ON l.id = f.leftDocumentId JOIN documents r ON r.id = f.rightDocumentId " +
            "LEFT JOIN document_analysis la ON la.documentId = f.leftDocumentId LEFT JOIN document_analysis ra ON ra.documentId = f.rightDocumentId " +
            "WHERE l.deletedAt IS NULL AND r.deletedAt IS NULL " +
            "AND (:docCount = 0 OR f.leftDocumentId IN (:documentIds) OR f.rightDocumentId IN (:documentIds)) LIMIT :limit",
    )
    suspend fun findings(documentIds: List<String>, docCount: Int, limit: Int): List<ConflictRow>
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

data class RelationshipRow(
    val relationshipId: String, val relationType: String, val description: String?, val evidenceQuote: String?,
    val evidencePage: Int?, val verificationStatus: String, val documentId: String, val documentTitle: String,
    val documentVersion: Int, val documentCreatedAt: Long, val category: String?,
)

data class ConflictRow(
    val findingId: String, val kind: String, val fieldName: String, val message: String,
    val leftDocumentId: String, val leftFieldId: String, val leftValue: String, val leftCurrency: String?,
    val rightDocumentId: String, val rightFieldId: String, val rightValue: String, val rightCurrency: String?,
    val leftTitle: String, val leftVersion: Int, val leftCreatedAt: Long, val leftCategory: String?,
    val rightTitle: String, val rightVersion: Int, val rightCreatedAt: Long, val rightCategory: String?,
)
