package com.keepsake.domain

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.library.LibraryQuery
import com.keepsake.domain.library.comparator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [DocumentRepository] for use case tests. */
internal class FakeDocumentRepository : DocumentRepository {
    private val documents = MutableStateFlow<List<Document>>(emptyList())

    fun seed(vararg items: Document) {
        documents.value = items.toList()
    }

    override suspend fun import(path: String): Document = Document(
        id = "generated",
        contentHash = "",
        name = path.substringAfterLast('/'),
        type = DocType.TXT,
        createdAt = 0L,
    )

    override suspend fun list(): List<Document> = documents.value

    override suspend fun byId(id: String): Document? = documents.value.firstOrNull { it.id == id }

    override suspend fun byContentHash(hash: String): Document? =
        documents.value.firstOrNull { it.contentHash == hash && it.deletedAt == null }

    var failCreate = false

    override suspend fun create(document: Document): Boolean {
        if (failCreate) throw IllegalStateException("database unavailable")
        if (documents.value.any { it.id == document.id }) return false
        documents.value = documents.value + document
        return true
    }

    override fun observeActive(): Flow<List<Document>> = documents.map { all -> all.sortedByDescending { it.createdAt } }

    override fun observeRecent(limit: Int): Flow<List<Document>> =
        observeActive().map { all -> all.take(limit) }

    override fun observeLibraryPage(
        query: LibraryQuery,
        limit: Int,
        offset: Int,
    ): Flow<List<Document>> = documents.map { all ->
        all.filter { it.deletedAt == null && query.matches(it) }
            .sortedWith(query.sort.comparator())
            .drop(offset)
            .take(limit)
    }

    override fun observeLibraryCount(query: LibraryQuery): Flow<Int> =
        documents.map { all -> all.count { it.deletedAt == null && query.matches(it) } }

    override suspend fun markState(id: String, state: com.keepsake.core.model.IngestState, at: Long): Boolean =
        update(id) { it.copy(state = state, updatedAt = at) }

    override suspend fun pendingIngest(limit: Int): List<Document> =
        documents.value.filter { it.state == com.keepsake.core.model.IngestState.QUEUED && it.deletedAt == null }
            .take(limit)

    override suspend fun softDelete(id: String, at: Long): Boolean = update(id) { it.copy(deletedAt = at) }

    override suspend fun softDeleteMany(ids: List<String>, at: Long): Int =
        ids.count { id ->
            documents.value.any { it.id == id && it.deletedAt == null } && softDelete(id, at)
        }

    override suspend fun updateMetadata(id: String, title: String, summary: String?, at: Long): Boolean =
        update(id) { it.copy(title = title, summary = summary, updatedAt = at) }

    private fun LibraryQuery.matches(document: Document): Boolean {
        val text = trimmedSearch
        return (filter.type == null || document.type == filter.type) &&
            (filter.state == null || document.state == filter.state) &&
            (text.isEmpty() || document.title.contains(text, ignoreCase = true))
    }

    private fun update(id: String, transform: (Document) -> Document): Boolean {
        val current = documents.value
        if (current.none { it.id == id }) return false
        documents.value = current.map { if (it.id == id) transform(it) else it }
        return true
    }
}
