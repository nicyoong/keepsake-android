package com.keepsake.domain.search

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.graph.GraphRelationshipType

/**
 * Composable search filters. Every empty set or null leaves that dimension
 * unrestricted, so an empty filter means search everything.
 */
data class SearchFilter(
    val types: Set<DocType> = emptySet(),
    val states: Set<IngestState> = emptySet(),
    val createdFrom: Long? = null,
    val createdTo: Long? = null,
    val tagId: String? = null,
    val personEntityId: String? = null,
    val organizationEntityId: String? = null,
    val entityId: String? = null,
    val relationshipType: GraphRelationshipType? = null,
    val categories: Set<SearchCategory> = emptySet(),
) {
    val isActive: Boolean
        get() = types.isNotEmpty() || states.isNotEmpty() || createdFrom != null ||
            createdTo != null || tagId != null || personEntityId != null ||
            organizationEntityId != null || entityId != null || relationshipType != null ||
            categories.isNotEmpty()

    val activeCount: Int
        get() = listOfNotNull(
            types.takeIf { it.isNotEmpty() }?.let { 1 },
            states.takeIf { it.isNotEmpty() }?.let { 1 },
            (createdFrom ?: createdTo)?.let { 1 },
            tagId?.let { 1 },
            personEntityId?.let { 1 },
            organizationEntityId?.let { 1 },
            entityId?.let { 1 },
            relationshipType?.let { 1 },
            categories.takeIf { it.isNotEmpty() }?.let { 1 },
        ).size
}
