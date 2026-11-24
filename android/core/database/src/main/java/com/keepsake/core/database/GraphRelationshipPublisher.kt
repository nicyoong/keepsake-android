package com.keepsake.core.database

import com.keepsake.domain.graph.DeterministicRelationshipExtractor
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.RecognizedEntityRef
import com.keepsake.domain.graph.RelationshipCandidate
import com.keepsake.domain.graph.RelationshipExtractionContext
import com.keepsake.domain.intelligence.DocumentIntelligence
import java.util.UUID

/**
 * Writes the machine edges of one document. Previous machine rows for that document are
 * removed first, while a user created or confirmed row survives. An unresolved endpoint
 * becomes a real entity row in the same transaction, so an edge never points at a node
 * that does not exist.
 */
internal class GraphRelationshipPublisher(
    private val relationships: GraphRelationshipDao,
    private val entities: EntityDao,
    private val links: DocumentEntityDao,
) {

    suspend fun publish(
        result: DocumentIntelligence,
        title: String,
        at: Long,
    ): Int {
        relationships.deleteMachineForDocument(result.documentId)
        val context = RelationshipExtractionContext(
            documentId = result.documentId,
            documentTitle = title,
            category = result.category,
            fields = result.fields,
            events = result.events,
            entities = result.entities.map { entity ->
                RecognizedEntityRef(
                    nodeId = "${entity.kind.name.lowercase()}:${entity.normalizedName}",
                    type = GraphNodeType.fromEntityKind(entity.kind),
                    name = entity.surface,
                    normalizedName = entity.normalizedName,
                )
            },
        )
        val candidates = DeterministicRelationshipExtractor.extract(context)
        val rows = candidates.mapNotNull { candidate -> candidate.toRow(result, at) }
        relationships.insertIgnoring(rows)
        return rows.size
    }

    private suspend fun RelationshipCandidate.toRow(
        result: DocumentIntelligence,
        at: Long,
    ): RelationshipEntity? {
        val target = targetNodeId ?: resolveOrCreate(
            targetNodeType,
            targetName,
            result.documentId,
            at,
        ) ?: return null
        return RelationshipEntity(
            id = "gr_${UUID.randomUUID()}",
            sourceNodeId = sourceNodeId,
            sourceNodeType = sourceNodeType.name,
            targetNodeId = target,
            targetNodeType = targetNodeType.name,
            relationType = type.name,
            description = description,
            documentId = result.documentId,
            evidencePage = evidence.pageNumber,
            evidenceChunkId = evidence.chunkId,
            evidenceStart = evidence.start,
            evidenceEnd = evidence.end,
            evidenceQuote = evidence.quote,
            confidence = confidence,
            verificationStatus = "MACHINE",
            extractionMethod = "RULE",
            provenance = "MACHINE",
            createdAt = at,
            updatedAt = at,
        )
    }

    private suspend fun resolveOrCreate(
        type: GraphNodeType,
        name: String,
        documentId: String,
        at: Long,
    ): String? {
        val storageType = type.storageTypes().firstOrNull() ?: return null
        val normalized = com.keepsake.domain.graph.EntityIdentity.normalize(name)
        entities.findByNormalizedName(storageType, normalized)?.let { existing ->
            return existing.id
        }
        val record = EntityRecord(
            id = "${storageType.lowercase()}:$normalized",
            entityType = storageType,
            normalizedName = normalized,
            canonicalName = name,
            aliases = "[]",
            confidence = 0.5f,
            metadata = null,
            createdAt = at,
            updatedAt = at,
            deletedAt = null,
            syncStatus = "LOCAL",
            version = 1L,
        )
        entities.insertIgnoring(record)
        val stored = entities.findByNormalizedName(storageType, normalized) ?: return null
        links.upsert(
            DocumentEntityRelation(
                documentId = documentId,
                entityId = stored.id,
                mentionCount = 1,
                confidence = 0.5f,
                createdAt = at,
            ),
        )
        return stored.id
    }

}
