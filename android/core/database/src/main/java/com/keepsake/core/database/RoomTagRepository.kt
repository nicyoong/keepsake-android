package com.keepsake.core.database

import com.keepsake.core.model.Tag
import com.keepsake.domain.TagRepository
import com.keepsake.domain.search.DocumentIndexer
import com.keepsake.domain.search.NoDocumentIndexer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomTagRepository @Inject constructor(
    private val database: AppDatabase,
    private val dao: TagDao,
    private val index: DocumentIndexer = NoDocumentIndexer,
) : TagRepository {

    override fun observeTags(): Flow<List<Tag>> =
        dao.observeAll().map { tags -> tags.map { it.toModel() } }

    override fun observeTagsForDocument(documentId: String): Flow<List<Tag>> =
        dao.observeForDocument(documentId).map { tags -> tags.map { it.toModel() } }

    override fun observeTagsForDocuments(documentIds: List<String>): Flow<Map<String, List<Tag>>> =
        if (documentIds.isEmpty()) {
            flowOf(emptyMap())
        } else {
            dao.observeRowsForDocuments(documentIds).map { rows ->
                rows.groupBy { it.documentId }
                    .mapValues { (_, group) ->
                        group.map { Tag(id = it.tagId, name = it.name, createdAt = it.createdAt) }
                    }
            }
        }

    override suspend fun createTag(name: String, id: String, at: Long): Tag {
        val normalized = name.trim().lowercase()
        var stored: TagEntity? = null
        database.writeTransaction {
            stored = dao.findByNormalizedName(normalized)
                ?: TagEntity(id, name.trim(), normalized, at, at, null, "LOCAL", 1L)
                    .also { dao.insert(it) }
        }
        return stored!!.toModel()
    }

    override suspend fun applyTag(documentId: String, tagId: String, at: Long) {
        dao.link(DocumentTagCrossRef(documentId, tagId, at))
        index.reindex(documentId)
    }

    override suspend fun removeTag(documentId: String, tagId: String): Boolean {
        val removed = dao.unlink(documentId, tagId) > 0
        if (removed) index.reindex(documentId)
        return removed
    }
}

private fun TagEntity.toModel(): Tag = Tag(id = id, name = name, createdAt = createdAt)
