package com.keepsake.domain.graph

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ExtractedEvent
import com.keepsake.domain.intelligence.ExtractedField
import com.keepsake.domain.intelligence.FieldNames

/**
 * Everything extraction may read. Only explicit fields, recognized entities and extracted
 * events are provided, so no relationship can be inferred from two names sharing a page.
 */
data class RelationshipExtractionContext(
    val documentId: String,
    val documentTitle: String,
    val category: DocumentCategory,
    val fields: List<ExtractedField> = emptyList(),
    val events: List<ExtractedEvent> = emptyList(),
    val entities: List<RecognizedEntityRef> = emptyList(),
)

/** A recognized entity reduced to what relationship extraction needs. */
data class RecognizedEntityRef(
    val nodeId: String,
    val type: GraphNodeType,
    val name: String,
    val normalizedName: String,
)

/**
 * One proposed edge. A null endpoint id means the publisher must resolve or create the
 * entity by [targetName] and [targetType]; the document and event endpoints always exist.
 */
data class RelationshipCandidate(
    val sourceNodeId: String,
    val sourceNodeType: GraphNodeType,
    val sourceName: String,
    val targetNodeId: String?,
    val targetNodeType: GraphNodeType,
    val targetName: String,
    val type: GraphRelationshipType,
    val evidence: Evidence,
    val confidence: Float,
    val description: String? = null,
) {
    val dedupeKey: String
        get() = listOf(sourceNodeId, targetNodeId ?: "${targetNodeType}:${targetName.lowercase()}", type.name)
            .joinToString("|")
}

/**
 * Deterministic extraction. A rule fires only when a named field carries a value with
 * evidence, or when an extracted event has its own span, so weak co-occurrence never
 * becomes an edge. Document endpoints are added explicitly, not by matching text.
 */
object DeterministicRelationshipExtractor {

    private data class FieldRule(
        val fieldName: String,
        val type: GraphRelationshipType,
        val targetType: GraphNodeType,
        val description: String,
    )

    private val rules = listOf(
        FieldRule(FieldNames.ISSUER, GraphRelationshipType.ISSUED_BY, GraphNodeType.ORGANIZATION, "Issuer"),
        FieldRule(FieldNames.RECIPIENT, GraphRelationshipType.ISSUED_TO, GraphNodeType.PERSON, "Recipient"),
        FieldRule(FieldNames.MERCHANT, GraphRelationshipType.PURCHASED_FROM, GraphNodeType.ORGANIZATION, "Merchant"),
        FieldRule(FieldNames.PARTY, GraphRelationshipType.REFERENCES, GraphNodeType.ORGANIZATION, "Contract party"),
        FieldRule(FieldNames.INSTITUTION, GraphRelationshipType.REFERENCES, GraphNodeType.ORGANIZATION, "Institution"),
        FieldRule(FieldNames.PROVIDER, GraphRelationshipType.ISSUED_BY, GraphNodeType.ORGANIZATION, "Provider"),
        FieldRule(FieldNames.POLICY_HOLDER, GraphRelationshipType.ISSUED_TO, GraphNodeType.PERSON, "Policy holder"),
        FieldRule(FieldNames.ACCOUNT_HOLDER, GraphRelationshipType.BELONGS_TO, GraphNodeType.PERSON, "Account holder"),
    )

    fun extract(context: RelationshipExtractionContext): List<RelationshipCandidate> {
        val documentNode = GraphNodeIds.document(context.documentId)
        val candidates = mutableListOf<RelationshipCandidate>()

        context.fields.forEach { field ->
            val rule = rules.firstOrNull { it.fieldName == field.name } ?: return@forEach
            val evidence = field.evidence ?: return@forEach
            val value = field.value.trim().takeIf { it.isNotEmpty() } ?: return@forEach
            val entity = resolve(value, rule.targetType, context.entities)
            candidates += RelationshipCandidate(
                sourceNodeId = documentNode,
                sourceNodeType = GraphNodeType.DOCUMENT,
                sourceName = context.documentTitle,
                targetNodeId = entity?.nodeId,
                targetNodeType = entity?.type ?: rule.targetType,
                targetName = entity?.name ?: value,
                type = rule.type,
                evidence = evidence,
                confidence = score(field.confidence),
                description = rule.description,
            )
        }

        context.events.forEach { event ->
            val evidence = event.evidence ?: return@forEach
            candidates += RelationshipCandidate(
                sourceNodeId = GraphNodeIds.event(event.id),
                sourceNodeType = GraphNodeType.EVENT,
                sourceName = event.title,
                targetNodeId = documentNode,
                targetNodeType = GraphNodeType.DOCUMENT,
                targetName = context.documentTitle,
                type = GraphRelationshipType.ASSOCIATED_WITH,
                evidence = evidence,
                confidence = score(event.confidence),
                description = "Event source",
            )
        }

        ownerRule(context)?.let { candidates += it }
        coverageRule(context, documentNode)?.let { candidates += it }

        return candidates
            .filter { it.evidence.quote.isNotBlank() }
            .distinctBy { it.dedupeKey }
            .sortedWith(compareBy({ it.type.name }, { it.sourceNodeId }, { it.targetName }))
    }

    /**
     * An asset and its owner are linked only when the document states both fields and a
     * recognized asset entity backs the asset name, so the edge points at a real node.
     */
    private fun ownerRule(context: RelationshipExtractionContext): RelationshipCandidate? {
        val asset = context.fields.value(FieldNames.ASSET_NAME) ?: return null
        val owner = context.fields.value(FieldNames.ASSET_OWNER) ?: return null
        val evidence = asset.evidence ?: return null
        val assetNode = context.entities.firstOrNull {
            it.type == GraphNodeType.ASSET && it.normalizedName == EntityIdentity.normalize(asset.value)
        } ?: return null
        val person = resolve(owner.value, GraphNodeType.PERSON, context.entities)
        return RelationshipCandidate(
            sourceNodeId = assetNode.nodeId,
            sourceNodeType = GraphNodeType.ASSET,
            sourceName = assetNode.name,
            targetNodeId = person?.nodeId,
            targetNodeType = GraphNodeType.PERSON,
            targetName = person?.name ?: owner.value,
            type = GraphRelationshipType.OWNED_BY,
            evidence = evidence,
            confidence = minOf(score(asset.confidence), score(owner.confidence)),
            description = "Owned asset",
        )
    }

    /** A policy covers an asset only when the covered asset is a stated field. */
    private fun coverageRule(
        context: RelationshipExtractionContext,
        documentNode: String,
    ): RelationshipCandidate? {
        val asset = context.fields.value(FieldNames.COVERED_ASSET) ?: return null
        val evidence = asset.evidence ?: return null
        val assetNode = context.entities.firstOrNull {
            it.type == GraphNodeType.ASSET && it.normalizedName == EntityIdentity.normalize(asset.value)
        } ?: return null
        return RelationshipCandidate(
            sourceNodeId = assetNode.nodeId,
            sourceNodeType = GraphNodeType.ASSET,
            sourceName = assetNode.name,
            targetNodeId = documentNode,
            targetNodeType = GraphNodeType.DOCUMENT,
            targetName = context.documentTitle,
            type = GraphRelationshipType.COVERED_BY,
            evidence = evidence,
            confidence = score(asset.confidence),
            description = "Covered asset",
        )
    }

    private fun resolve(
        value: String,
        fallback: GraphNodeType,
        entities: List<RecognizedEntityRef>,
    ): RecognizedEntityRef? {
        val normalized = EntityIdentity.normalize(value)
        return entities.firstOrNull { it.normalizedName == normalized }
            ?: entities.firstOrNull { it.type == fallback && it.name.equals(value, ignoreCase = true) }
    }

    private fun List<ExtractedField>.value(name: String): ExtractedField? =
        firstOrNull { it.name == name && it.value.isNotBlank() }

    private fun score(confidence: Confidence): Float = when (confidence) {
        Confidence.HIGH -> 0.9f
        Confidence.MEDIUM -> 0.7f
        Confidence.LOW -> 0.5f
        Confidence.UNVERIFIED -> 0.3f
    }
}
