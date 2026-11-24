package com.keepsake.domain.graph

/** The signals entity resolution is allowed to use. Names alone are never enough. */
data class EntityIdentity(
    val id: String,
    val type: GraphNodeType,
    val name: String,
    val normalizedName: String,
    val aliases: Set<String> = emptySet(),
    val identifiers: Set<String> = emptySet(),
    val documentIds: Set<String> = emptySet(),
) {
    init {
        require(id.isNotBlank()) { "entity id must not be blank" }
    }

    /** Alias and name forms, normalized, used for comparisons. */
    val allNames: Set<String>
        get() = (aliases.map(::normalize) + normalizedName).filter { it.isNotBlank() }.toSet()

    companion object {
        private val legalSuffixes = setOf(
            "inc", "llc", "ltd", "limited", "gmbh", "ag", "sa", "bv", "plc", "corp",
            "corporation", "company", "co",
        )

        /** Lowercase, collapse whitespace and strip surrounding punctuation only. */
        fun normalize(value: String): String = value
            .trim()
            .trim('.', ',', ';', ':', '"', '\'')
            .replace(Regex("\\s+"), " ")
            .lowercase()

        /** Comparison tokens, with a trailing legal form removed for organizations. */
        fun tokens(value: String, type: GraphNodeType): Set<String> {
            val words = normalize(value).split(' ').filter { it.isNotBlank() }.toMutableList()
            if (type == GraphNodeType.ORGANIZATION && words.size > 1) {
                words.removeAll { it in legalSuffixes }
            }
            return words.toSet()
        }
    }
}

/** How strongly two records look like the same thing. Only LIKELY and above suggest a merge. */
enum class ResolutionLevel { EXACT_DUPLICATE, LIKELY_DUPLICATE, POSSIBLE_MATCH, UNRELATED }

/** A non binding recommendation, with the signals that produced it. */
data class ResolutionAssessment(
    val level: ResolutionLevel,
    val score: Float,
    val reasons: List<String>,
) {
    val suggestsMerge: Boolean
        get() = level == ResolutionLevel.EXACT_DUPLICATE || level == ResolutionLevel.LIKELY_DUPLICATE
}

/**
 * Conservative entity resolution. A name match across different types is never a match,
 * an exact normalized name is only a suggestion, and a shared identifier or a known alias
 * is required before two records are called a likely duplicate.
 */
object EntityResolver {

    fun assess(left: EntityIdentity, right: EntityIdentity): ResolutionAssessment {
        if (left.id == right.id) {
            return ResolutionAssessment(
                ResolutionLevel.EXACT_DUPLICATE,
                1f,
                listOf("same record"),
            )
        }
        if (left.type != right.type) {
            return ResolutionAssessment(
                ResolutionLevel.UNRELATED,
                0f,
                listOf("different node types"),
            )
        }
        val sharedIdentifiers = left.identifiers.intersect(right.identifiers)
            .filter { it.isNotBlank() }
        if (sharedIdentifiers.isNotEmpty()) {
            return ResolutionAssessment(
                ResolutionLevel.LIKELY_DUPLICATE,
                0.95f,
                listOf("shared identifier"),
            )
        }
        val names = left.allNames
        val otherNames = right.allNames
        val aliasOverlap = names.intersect(otherNames)
        if (names.size > 1 || otherNames.size > 1) {
            if (aliasOverlap.isNotEmpty()) {
                return ResolutionAssessment(
                    ResolutionLevel.LIKELY_DUPLICATE,
                    0.9f,
                    listOf("known alias matches"),
                )
            }
        }
        if (left.normalizedName == right.normalizedName) {
            return ResolutionAssessment(
                ResolutionLevel.EXACT_DUPLICATE,
                1f,
                listOf("same normalized name"),
            )
        }
        val leftTokens = EntityIdentity.tokens(left.name, left.type)
        val rightTokens = EntityIdentity.tokens(right.name, right.type)
        if (leftTokens.isNotEmpty() && rightTokens.isNotEmpty()) {
            val shared = leftTokens.intersect(rightTokens).size
            val union = leftTokens.union(rightTokens).size
            val similarity = shared.toFloat() / union
            if (similarity >= 0.8f) {
                return ResolutionAssessment(
                    ResolutionLevel.POSSIBLE_MATCH,
                    similarity,
                    listOf("similar name tokens"),
                )
            }
            if (shared > 0 && left.documentIds.intersect(right.documentIds).isNotEmpty()) {
                return ResolutionAssessment(
                    ResolutionLevel.POSSIBLE_MATCH,
                    similarity,
                    listOf("shared name token and shared document"),
                )
            }
        }
        return ResolutionAssessment(ResolutionLevel.UNRELATED, 0f, listOf("no shared signal"))
    }

    /** Suggests only likely duplicates, so co-occurrence alone never produces a merge. */
    fun candidates(
        target: EntityIdentity,
        others: List<EntityIdentity>,
    ): List<Pair<EntityIdentity, ResolutionAssessment>> = others
        .asSequence()
        .filter { it.id != target.id }
        .map { it to assess(target, it) }
        .filter { (_, assessment) -> assessment.suggestsMerge }
        .sortedWith(compareBy({ it.second.level }, { -it.second.score }, { it.first.name }))
        .toList()
}

/** One edge that moves during a merge, with the values needed to undo the move. */
data class RelationshipRewrite(
    val relationship: GraphRelationship,
    val previousSourceNodeId: String,
    val previousTargetNodeId: String,
    val previousSourceType: GraphNodeType,
    val previousTargetType: GraphNodeType,
) {
    val changed: Boolean
        get() = previousSourceNodeId != relationship.sourceNodeId ||
            previousTargetNodeId != relationship.targetNodeId
}

/** The complete, reviewable result of merging [sourceId] into [targetId]. */
data class MergePlan(
    val sourceId: String,
    val targetId: String,
    val sourceType: GraphNodeType,
    val aliases: List<String>,
    val rewrites: List<RelationshipRewrite>,
    val droppedSelfLoops: Set<String>,
    val droppedDuplicates: Set<String>,
) {
    val movedEdges: Int get() = rewrites.count { it.changed }
    val droppedIds: Set<String> get() = droppedSelfLoops + droppedDuplicates
}

/**
 * Plans a merge without touching storage. Relationships that pointed at the source are
 * re-pointed at the target, edges that would become a self loop are dropped, and two
 * edges that would become identical are collapsed in favour of a user owned edge and then
 * the higher confidence. Evidence travels with the edge it belongs to.
 */
object MergePlanner {

    fun plan(
        source: EntityIdentity,
        target: EntityIdentity,
        relationships: List<GraphRelationship>,
    ): MergePlan {
        require(source.type == target.type) { "only records of the same type can be merged" }
        require(source.id != target.id) { "a record cannot be merged into itself" }

        val rewrites = relationships.map { edge -> rewire(edge, source, target) }
        val kept = linkedMapOf<String, RelationshipRewrite>()
        val droppedDuplicates = linkedSetOf<String>()
        rewrites.forEach { rewrite ->
            val edge = rewrite.relationship
            if (edge.sourceNodeId == edge.targetNodeId) {
                droppedDuplicates += edge.id
                return@forEach
            }
            val key = listOf(
                edge.sourceNodeId,
                edge.targetNodeId,
                edge.type.name,
            ).joinToString("|")
            val existing = kept[key]
            if (existing == null) {
                kept[key] = rewrite
            } else {
                val winner = if (preferred(edge, existing.relationship)) rewrite else existing
                val loser = if (winner === rewrite) existing else rewrite
                kept[key] = winner
                droppedDuplicates += loser.relationship.id
            }
        }
        val selfLoops = rewrites
            .filter { rewrite ->
                rewrite.changed &&
                    rewrite.relationship.sourceNodeId == rewrite.relationship.targetNodeId
            }
            .map { it.relationship.id }
            .toSet()
        return MergePlan(
            sourceId = source.id,
            targetId = target.id,
            sourceType = source.type,
            aliases = (source.allNames + target.allNames).filter { it.isNotBlank() }
                .distinct()
                .sorted(),
            rewrites = kept.values.toList(),
            droppedSelfLoops = selfLoops,
            droppedDuplicates = droppedDuplicates - selfLoops,
        )
    }

    private fun rewire(
        edge: GraphRelationship,
        source: EntityIdentity,
        target: EntityIdentity,
    ): RelationshipRewrite {
        val sourceSide = edge.sourceNodeId == source.id
        val targetSide = edge.targetNodeId == source.id
        return RelationshipRewrite(
            relationship = edge.copy(
                sourceNodeId = if (sourceSide) target.id else edge.sourceNodeId,
                sourceNodeType = if (sourceSide) target.type else edge.sourceNodeType,
                targetNodeId = if (targetSide) target.id else edge.targetNodeId,
                targetNodeType = if (targetSide) target.type else edge.targetNodeType,
            ),
            previousSourceNodeId = edge.sourceNodeId,
            previousTargetNodeId = edge.targetNodeId,
            previousSourceType = edge.sourceNodeType,
            previousTargetType = edge.targetNodeType,
        )
    }

    private fun preferred(candidate: GraphRelationship, current: GraphRelationship): Boolean =
        when {
            candidate.isUserOwned != current.isUserOwned -> candidate.isUserOwned
            candidate.confidence != current.confidence -> candidate.confidence > current.confidence
            else -> candidate.id < current.id
        }
}
