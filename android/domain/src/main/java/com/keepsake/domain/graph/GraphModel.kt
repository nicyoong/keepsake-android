package com.keepsake.domain.graph

import com.keepsake.core.model.EntityKind
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ReviewStatus

/**
 * The kinds of node the graph can hold. Documents and events are first class nodes so a
 * relationship can point at the record that proves it without inventing an entity row.
 */
enum class GraphNodeType {
    DOCUMENT,
    PERSON,
    ORGANIZATION,
    LOCATION,
    PRODUCT,
    EVENT,
    FINANCIAL_ACCOUNT,
    ASSET,
    CUSTOM,
    ;

    companion object {
        fun fromEntityKind(kind: EntityKind): GraphNodeType = when (kind) {
            EntityKind.PERSON -> PERSON
            EntityKind.ORG -> ORGANIZATION
            EntityKind.LOCATION -> LOCATION
            EntityKind.PRODUCT -> PRODUCT
            EntityKind.EVENT -> EVENT
            EntityKind.ASSET -> ASSET
            EntityKind.FINANCIAL_ACCOUNT -> FINANCIAL_ACCOUNT
            EntityKind.CUSTOM -> CUSTOM
            EntityKind.DATE, EntityKind.AMOUNT, EntityKind.GENERIC -> CUSTOM
        }

        /**
         * Parses a stored type. Entity rows keep the historical ORG and GENERIC names, so
         * both spellings and the date and amount kinds map onto the graph vocabulary.
         */
        fun fromStorage(raw: String): GraphNodeType = when (raw.uppercase()) {
            "ORG", "ORGANIZATION" -> ORGANIZATION
            "GENERIC", "CUSTOM", "DATE", "AMOUNT" -> CUSTOM
            else -> entries.firstOrNull { it.name == raw.uppercase() } ?: CUSTOM
        }
    }
}

/** Relationship vocabulary. New values append at the end; stored values are names. */
enum class GraphRelationshipType {
    OWNED_BY,
    ISSUED_BY,
    ISSUED_TO,
    BELONGS_TO,
    EMPLOYED_BY,
    LOCATED_AT,
    REFERENCES,
    ASSOCIATED_WITH,
    PARTICIPATED_IN,
    RELATED_TO,
    EXPIRES_ON,
    REPLACES,
    SUPERSEDES,
    PURCHASED_FROM,
    COVERED_BY,
    ;

    /** A symmetric type reads the same from both ends. Direction is still stored. */
    val isSymmetric: Boolean
        get() = this == ASSOCIATED_WITH || this == RELATED_TO || this == PARTICIPATED_IN

    companion object {
        fun fromStorage(raw: String): GraphRelationshipType? =
            entries.firstOrNull { it.name == raw.uppercase() }
    }
}

/** Who owns a relationship row, which decides whether reprocessing may replace it. */
enum class RelationshipProvenance { MACHINE, USER }

/** Where a node comes from, so the profile can link back to the original record. */
enum class NodeSource { DOCUMENT, ENTITY, EVENT, USER }

/**
 * One graph node. [id] is stable for the lifetime of the underlying record. An entity
 * keeps its entity id; a document and an event use a prefixed id from [GraphNodeIds], so
 * three record tables cannot collide.
 */
data class GraphNode(
    val id: String,
    val type: GraphNodeType,
    val displayName: String,
    val normalizedIdentity: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val source: NodeSource,
    val verification: ReviewStatus = ReviewStatus.MACHINE,
    val aliases: List<String> = emptyList(),
) {
    init {
        require(id.isNotBlank()) { "node id must not be blank" }
        require(displayName.isNotBlank()) { "node display name must not be blank" }
    }

    val isDocument: Boolean get() = type == GraphNodeType.DOCUMENT
}

/**
 * One directed, evidence backed edge. The source and target types are stored with the
 * ids because the endpoints live in different tables; [documentId] is the document that
 * states the relationship when one exists.
 */
data class GraphRelationship(
    val id: String,
    val sourceNodeId: String,
    val sourceNodeType: GraphNodeType,
    val targetNodeId: String,
    val targetNodeType: GraphNodeType,
    val type: GraphRelationshipType,
    val description: String? = null,
    val evidence: Evidence? = null,
    val documentId: String? = null,
    val confidence: Float = 0.5f,
    val verification: ReviewStatus = ReviewStatus.MACHINE,
    val extractionMethod: String = "RULE",
    val provenance: RelationshipProvenance = RelationshipProvenance.MACHINE,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "relationship id must not be blank" }
        require(sourceNodeId.isNotBlank() && targetNodeId.isNotBlank()) {
            "relationship endpoints must not be blank"
        }
        require(confidence in 0f..1f) { "confidence must be between 0 and 1" }
    }

    val isUserOwned: Boolean get() = provenance == RelationshipProvenance.USER

    val isRejected: Boolean get() = verification == ReviewStatus.REJECTED

    fun touches(nodeId: String): Boolean = sourceNodeId == nodeId || targetNodeId == nodeId

    /** The endpoint on the other side of [nodeId], or null when this edge is not attached. */
    fun otherEnd(nodeId: String): String? = when (nodeId) {
        sourceNodeId -> targetNodeId
        targetNodeId -> sourceNodeId
        else -> null
    }
}

/** Stable node ids. Entities keep their own id, documents and events are prefixed. */
object GraphNodeIds {
    const val DOCUMENT_PREFIX = "document:"
    const val EVENT_PREFIX = "event:"

    fun document(documentId: String): String = DOCUMENT_PREFIX + documentId

    fun event(eventId: String): String = EVENT_PREFIX + eventId

    fun entity(entityId: String): String = entityId

    fun isDocument(nodeId: String): Boolean = nodeId.startsWith(DOCUMENT_PREFIX)

    fun isEvent(nodeId: String): Boolean = nodeId.startsWith(EVENT_PREFIX)

    /** The record id behind a prefixed node, or the node id itself for an entity. */
    fun rawId(nodeId: String): String = when {
        isDocument(nodeId) -> nodeId.removePrefix(DOCUMENT_PREFIX)
        isEvent(nodeId) -> nodeId.removePrefix(EVENT_PREFIX)
        else -> nodeId
    }

    fun typeOf(nodeId: String): GraphNodeType? = when {
        isDocument(nodeId) -> GraphNodeType.DOCUMENT
        isEvent(nodeId) -> GraphNodeType.EVENT
        else -> null
    }
}
