package com.keepsake.core.database

import com.keepsake.domain.graph.EntityIdentity
import com.keepsake.domain.graph.GraphEditor
import com.keepsake.domain.graph.GraphNodeIds
import com.keepsake.domain.graph.GraphNodeType
import com.keepsake.domain.graph.GraphRelationshipType
import com.keepsake.domain.graph.GraphRepository
import com.keepsake.domain.graph.MergePlanner
import com.keepsake.domain.graph.NodeSource
import com.keepsake.domain.graph.RelationshipDraft
import com.keepsake.domain.intelligence.ReviewStatus
import java.util.UUID
import javax.inject.Inject

/**
 * Writes the graph in one transaction per change. A user relationship is stored with USER
 * provenance and survives document reprocessing, which only replaces machine rows. Every
 * change appends an audit row holding ids and a short action code, never document text.
 */
class RoomGraphEditor @Inject constructor(
    private val db: AppDatabase,
    private val reader: GraphRepository,
    private val relationships: GraphRelationshipDao,
    private val audit: GraphAuditDao,
    private val entities: EntityDao,
    private val aliases: EntityAliasDao,
    private val merges: EntityMergeDao,
    private val links: DocumentEntityDao,
) : GraphEditor {

    override suspend fun createRelationship(draft: RelationshipDraft, at: Long): String? {
        val source = reader.node(draft.sourceNodeId) ?: return null
        val target = reader.node(draft.targetNodeId) ?: return null
        return db.writeTransactionValue {
            val existing = relationships.byTriple(source.id, target.id, draft.type.name)
            if (existing != null) {
                relationships.upsert(
                    existing.copy(
                        description = draft.description ?: existing.description,
                        verificationStatus = ReviewStatus.CONFIRMED.name,
                        provenance = "USER",
                        extractionMethod = "USER",
                        updatedAt = at,
                        version = existing.version + 1,
                    ),
                )
                record("RELATIONSHIP_CONFIRMED", existing.id, at)
                return@writeTransactionValue existing.id
            }
            val row = RelationshipEntity(
                id = "gr_${UUID.randomUUID()}",
                sourceNodeId = source.id,
                sourceNodeType = source.type.name,
                targetNodeId = target.id,
                targetNodeType = target.type.name,
                relationType = draft.type.name,
                description = draft.description,
                documentId = draft.documentId,
                confidence = 1f,
                verificationStatus = ReviewStatus.CONFIRMED.name,
                extractionMethod = "USER",
                provenance = "USER",
                createdAt = at,
                updatedAt = at,
            )
            relationships.upsert(row)
            record("RELATIONSHIP_CREATED", row.id, at)
            row.id
        }
    }

    override suspend fun updateRelationshipType(
        relationshipId: String,
        type: GraphRelationshipType,
        at: Long,
    ): Boolean = db.writeTransactionResult {
        val changed = relationships.setType(relationshipId, type.name, ReviewStatus.EDITED.name, at)
        if (changed > 0) record("RELATIONSHIP_RETYPED", relationshipId, at)
        changed > 0
    }

    override suspend fun deleteRelationship(relationshipId: String, at: Long): Boolean =
        db.writeTransactionResult {
            val removed = relationships.delete(relationshipId)
            if (removed > 0) record("RELATIONSHIP_DELETED", relationshipId, at)
            removed > 0
        }

    override suspend fun confirmRelationship(relationshipId: String, at: Long): Boolean =
        db.writeTransactionResult {
            val changed = relationships.setVerification(
                relationshipId,
                ReviewStatus.CONFIRMED.name,
                at,
            )
            if (changed > 0) record("RELATIONSHIP_CONFIRMED", relationshipId, at)
            changed > 0
        }

    override suspend fun rejectRelationship(relationshipId: String, at: Long): Boolean =
        db.writeTransactionResult {
            val changed = relationships.setVerification(
                relationshipId,
                ReviewStatus.REJECTED.name,
                at,
            )
            if (changed > 0) record("RELATIONSHIP_REJECTED", relationshipId, at)
            changed > 0
        }

    override suspend fun deleteDocumentRelationships(documentId: String): Int =
        db.writeTransactionCount {
            relationships.deleteForDocument(documentId) +
                relationships.deleteAround(GraphNodeIds.document(documentId))
        }

    override suspend fun mergeEntities(sourceId: String, targetId: String, at: Long): String? =
        db.writeTransactionValue {
            if (sourceId == targetId) return@writeTransactionValue null
            val sourceNode = reader.node(sourceId) ?: return@writeTransactionValue null
            val targetNode = reader.node(targetId) ?: return@writeTransactionValue null
            if (sourceNode.source != NodeSource.ENTITY || targetNode.source != NodeSource.ENTITY) {
                return@writeTransactionValue null
            }
            if (sourceNode.type != targetNode.type) return@writeTransactionValue null
            val source = entities.byId(sourceId) ?: return@writeTransactionValue null
            val target = entities.byId(targetId) ?: return@writeTransactionValue null
            val edges = (relationships.around(sourceId, GraphRepository.MAX_LIMIT) +
                relationships.around(targetId, GraphRepository.MAX_LIMIT))
                .distinctBy { it.id }
                .mapNotNull { it.toDomain() }
            val plan = MergePlanner.plan(identityOf(source), identityOf(target), edges)
            val dropped = plan.droppedIds.mapNotNull { id ->
                edges.firstOrNull { it.id == id }?.toRecord()?.toMergeRow()
            }
            plan.droppedIds.forEach { relationships.delete(it) }
            plan.rewrites.forEach { rewrite ->
                val row = relationships.byId(rewrite.relationship.id) ?: return@forEach
                relationships.upsert(
                    rewrite.relationship.toRecord().copy(
                        createdAt = row.createdAt,
                        updatedAt = at,
                        version = row.version + 1,
                    ),
                )
            }
            val mergeId = "em_${UUID.randomUUID()}"
            val movedAliases = (listOf(source.canonicalName) +
                aliases.byEntity(sourceId).map { it.alias })
                .distinct()
                .map { name ->
                    EntityAliasEntity(
                        id = "ea_${mergeId}_${EntityIdentity.normalize(name)}",
                        entityId = targetId,
                        alias = name,
                        normalizedAlias = EntityIdentity.normalize(name),
                        source = "MERGE",
                        createdAt = at,
                    )
                }
            aliases.insertIgnoring(movedAliases)
            aliases.deleteForEntity(sourceId)
            entities.softDelete(sourceId, at)
            merges.insert(
                EntityMergeEntity(
                    id = mergeId,
                    sourceEntityId = sourceId,
                    targetEntityId = targetId,
                    sourceType = sourceNode.type.name,
                    sourceName = source.canonicalName,
                    targetName = target.canonicalName,
                    planJson = MergeRecordCodec.encode(
                        MergeRecord(
                            rewrites = plan.rewrites.map {
                                MergeEdgePosition(
                                    it.relationship.id,
                                    it.previousSourceNodeId,
                                    it.previousSourceType.name,
                                    it.previousTargetNodeId,
                                    it.previousTargetType.name,
                                )
                            },
                            dropped = dropped,
                        ),
                    ),
                    status = "APPLIED",
                    createdAt = at,
                ),
            )
            auditAction("ENTITY_MERGED", "ENTITY", mergeId, at)
            mergeId
        }

    override suspend fun undoMerge(mergeId: String, at: Long): Boolean =
        db.writeTransactionResult {
            val merge = merges.byId(mergeId) ?: return@writeTransactionResult false
            if (merge.status != "APPLIED") return@writeTransactionResult false
            val plan = MergeRecordCodec.decode(merge.planJson)
                ?: return@writeTransactionResult false
            plan.rewrites.forEach { position ->
                val row = relationships.byId(position.id) ?: return@forEach
                relationships.upsert(
                    row.copy(
                        sourceNodeId = position.sourceNodeId,
                        sourceNodeType = position.sourceNodeType,
                        targetNodeId = position.targetNodeId,
                        targetNodeType = position.targetNodeType,
                        updatedAt = at,
                        version = row.version + 1,
                    ),
                )
            }
            plan.dropped.forEach { relationships.insertIgnoring(it.toEntity()) }
            entities.restore(merge.sourceEntityId, at)
            merges.markUndone(mergeId, at)
            auditAction("MERGE_UNDONE", "ENTITY", mergeId, at)
            true
        }

    private suspend fun identityOf(record: EntityRecord): EntityIdentity {
        val stored = aliases.byEntity(record.id).map { it.alias }
        val legacy = record.aliases.split(',').map { it.trim() }.filter { it.isNotBlank() }
        return EntityIdentity(
            id = record.id,
            type = GraphNodeType.fromStorage(record.entityType),
            name = record.canonicalName,
            normalizedName = record.normalizedName,
            aliases = (stored + legacy).filter { it != record.canonicalName }.toSet(),
            documentIds = links.documentIds(record.id).toSet(),
        )
    }

    private suspend fun auditAction(action: String, type: String, id: String, at: Long) {
        audit.insert(
            GraphAuditEntity(
                id = "ga_${UUID.randomUUID()}",
                action = action,
                entityType = type,
                entityId = id,
                detail = null,
                createdAt = at,
            ),
        )
    }

    private suspend fun record(action: String, relationshipId: String, at: Long) {
        audit.insert(
            GraphAuditEntity(
                id = "ga_${UUID.randomUUID()}",
                action = action,
                entityType = "RELATIONSHIP",
                entityId = relationshipId,
                detail = null,
                createdAt = at,
            ),
        )
    }
}
