package com.keepsake.core.database

import com.keepsake.core.model.EntityKind
import com.keepsake.domain.graph.EntityAlias
import com.keepsake.domain.graph.GraphNode
import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationship
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.NodeSource
import com.keepsake.domain.graph.RelationshipProvenance
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ReviewStatus

/** Entity types that share the CUSTOM graph node. */
internal val customEntityTypes = listOf(EntityKind.CUSTOM.name, EntityKind.GENERIC.name,
    EntityKind.DATE.name, EntityKind.AMOUNT.name)

internal fun GraphNodeType.storageTypes(): List<String> = when (this) {
    GraphNodeType.ORGANIZATION -> listOf(EntityKind.ORG.name)
    GraphNodeType.CUSTOM -> customEntityTypes
    else -> listOf(name)
}

internal fun EntityRecord.toGraphNode(aliases: List<EntityAliasEntity> = emptyList()): GraphNode =
    GraphNode(
        id = id,
        type = GraphNodeType.fromStorage(entityType),
        displayName = canonicalName,
        normalizedIdentity = normalizedName,
        createdAt = createdAt,
        updatedAt = updatedAt,
        source = NodeSource.ENTITY,
        verification = ReviewStatus.MACHINE,
        aliases = aliases.map { it.alias },
    )

internal fun DocumentEntity.toGraphNode(): GraphNode = GraphNode(
    id = GraphNodeIds.document(id),
    type = GraphNodeType.DOCUMENT,
    displayName = title,
    normalizedIdentity = title.lowercase(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    source = NodeSource.DOCUMENT,
)

internal fun EventEntity.toGraphNode(): GraphNode = GraphNode(
    id = GraphNodeIds.event(id),
    type = GraphNodeType.EVENT,
    displayName = title,
    normalizedIdentity = title.lowercase(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    source = NodeSource.EVENT,
)

internal fun EntityAliasEntity.toDomain(): EntityAlias = EntityAlias(alias, normalizedAlias, source)

/** Legacy alias text is a bracketed list or empty. A bare placeholder yields no alias. */
internal fun EntityRecord.legacyAliases(): List<String> = aliases.trim()
    .removePrefix("[")
    .removeSuffix("]")
    .split(',')
    .map { it.trim().trim('"') }
    .filter { it.isNotBlank() }

internal fun RelationshipEntity.toDomain(): GraphRelationship? {
    val type = GraphRelationshipType.fromStorage(relationType) ?: return null
    return GraphRelationship(
        id = id,
        sourceNodeId = sourceNodeId,
        sourceNodeType = GraphNodeType.fromStorage(sourceNodeType),
        targetNodeId = targetNodeId,
        targetNodeType = GraphNodeType.fromStorage(targetNodeType),
        type = type,
        description = description,
        evidence = evidenceQuote?.let { quote ->
            Evidence(
                pageNumber = evidencePage,
                chunkId = evidenceChunkId,
                start = evidenceStart ?: 0,
                end = evidenceEnd ?: 0,
                quote = quote,
            )
        },
        documentId = documentId,
        confidence = confidence,
        verification = ReviewStatus.entries.firstOrNull { it.name == verificationStatus }
            ?: ReviewStatus.MACHINE,
        extractionMethod = extractionMethod,
        provenance = if (provenance == RelationshipProvenance.USER.name) {
            RelationshipProvenance.USER
        } else {
            RelationshipProvenance.MACHINE
        },
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

internal fun GraphRelationship.toRecord(): RelationshipEntity = RelationshipEntity(
    id = id,
    sourceNodeId = sourceNodeId,
    sourceNodeType = sourceNodeType.name,
    targetNodeId = targetNodeId,
    targetNodeType = targetNodeType.name,
    relationType = type.name,
    description = description,
    documentId = documentId,
    evidencePage = evidence?.pageNumber,
    evidenceChunkId = evidence?.chunkId,
    evidenceStart = evidence?.start,
    evidenceEnd = evidence?.end,
    evidenceQuote = evidence?.quote,
    confidence = confidence,
    verificationStatus = verification.name,
    extractionMethod = extractionMethod,
    provenance = provenance.name,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
