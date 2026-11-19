package com.keepsake.domain

import com.keepsake.core.model.Tag
import kotlinx.coroutines.flow.Flow

interface TagRepository {
    fun observeTags(): Flow<List<Tag>>
    fun observeTagsForDocument(documentId: String): Flow<List<Tag>>

    /** Tags grouped by document. Documents without tags are absent from the map. */
    fun observeTagsForDocuments(documentIds: List<String>): Flow<Map<String, List<Tag>>>

    /** Creates a tag or returns the existing one with the same normalized name. */
    suspend fun createTag(name: String, id: String, at: Long): Tag

    suspend fun applyTag(documentId: String, tagId: String, at: Long)
    suspend fun removeTag(documentId: String, tagId: String): Boolean
}
