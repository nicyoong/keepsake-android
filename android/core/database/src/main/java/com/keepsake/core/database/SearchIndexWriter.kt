package com.keepsake.core.database

import com.keepsake.domain.search.DocumentIndexer
import com.keepsake.domain.search.IndexReport
import com.keepsake.domain.search.SearchCategory
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the derived index in step with canonical data. One document is replaced
 * atomically: its old rows and key mappings are deleted, then its text chunks and
 * one metadata record are inserted, so repeating a write never duplicates rows.
 * A tombstoned document is indexed by deleting its rows instead.
 */
@Singleton
class SearchIndexWriter @Inject constructor(
    private val database: AppDatabase,
    private val index: SearchIndexDao,
    private val documents: DocumentDao,
    private val chunks: ChunkDao,
    private val fields: ExtractedFieldDao,
    private val events: EventDao,
    private val embeddings: AssistantEmbeddingIndexer = AssistantEmbeddingIndexer(database),
) : DocumentIndexer {

    override suspend fun reindex(documentId: String) {
        index(documentId)
    }

    /** Rebuilds one document from canonical rows. False when the id is unknown. */
    suspend fun index(documentId: String): Boolean {
        var indexed = false
        database.writeTransaction {
            val document = documents.byId(documentId) ?: return@writeTransaction
            index.deleteRowsForDocument(documentId)
            index.deleteKeysForDocument(documentId)
            if (document.deletedAt != null) {
                indexed = true
                return@writeTransaction
            }
            chunks.byDocument(documentId).forEach { chunk ->
                if (chunk.text.isBlank()) return@forEach
                put(
                    recordId = SearchIndexText.textRecordId(documentId, chunk.id),
                    documentId = documentId,
                    category = SearchCategory.TEXT,
                    body = SearchIndexText.clean(chunk.text),
                    chunkId = chunk.id,
                    page = chunk.page,
                    createdAt = document.createdAt,
                )
            }
            if (document.title.isNotBlank()) {
                put(
                    recordId = SearchIndexText.titleRecordId(documentId),
                    documentId = documentId,
                    category = SearchCategory.TITLE,
                    body = "",
                    title = SearchIndexText.clean(document.title),
                    createdAt = document.createdAt,
                )
            }
            if (document.name.isNotBlank()) {
                put(
                    recordId = SearchIndexText.filenameRecordId(documentId),
                    documentId = documentId,
                    category = SearchCategory.FILENAME,
                    body = "",
                    fileName = SearchIndexText.clean(document.name),
                    createdAt = document.createdAt,
                )
            }
            put(
                recordId = SearchIndexText.metadataRecordId(documentId),
                documentId = documentId,
                category = SearchCategory.METADATA,
                body = "",
                metadata = SearchIndexText.metadata(
                    fields.byDocument(documentId),
                    index.entitiesForDocument(documentId),
                    events.byDocument(documentId),
                    index.tagsForDocument(documentId),
                ),
                createdAt = document.createdAt,
            )
            indexed = true
        }
        if (indexed) {
            val accountId = AssistantAccountScope(database.syncStateDao()).activeAccountId()
            runCatching { embeddings.reindexDocument(accountId, documentId) }
        }
        return indexed
    }

    /** Removes every index row of a document, whether or not it still exists. */
    override suspend fun remove(documentId: String) {
        database.writeTransaction {
            index.deleteRowsForDocument(documentId)
            index.deleteKeysForDocument(documentId)
        }
    }

    /** Rebuilds every active document, leaving canonical data untouched. */
    suspend fun rebuild(): IndexReport {
        val ids = index.activeDocumentIds()
        database.writeTransaction {
            index.clearRows()
            index.clearKeys()
        }
        ids.forEach { index(it) }
        return diagnose()
    }

    /** Reads the index state and reports the two repairable inconsistencies. */
    suspend fun diagnose(): IndexReport = IndexReport(
        indexedRecords = index.recordCount(),
        indexedDocuments = index.indexedDocumentCount(),
        missingDocuments = index.missingDocumentCount(),
        orphanRecords = index.orphanDocumentCount() + index.orphanRecordCount(),
    )

    /**
     * Removes orphan rows and reindexes every active document that has no rows.
     * Returns the state after the repair.
     */
    suspend fun repair(): IndexReport {
        index.deleteOrphanRows()
        index.deleteRowsForOrphanKeys()
        index.deleteOrphanKeys()
        val indexed = index.activeDocumentIds().toSet()
        val present = indexed.filter { index.keyRowId(SearchIndexText.metadataRecordId(it)) != null }
            .toSet()
        (indexed - present).forEach { index(it) }
        return diagnose()
    }

    private suspend fun put(
        recordId: String,
        documentId: String,
        category: SearchCategory,
        body: String,
        title: String = "",
        fileName: String = "",
        metadata: String = "",
        chunkId: String? = null,
        page: Int? = null,
        createdAt: Long,
    ) {
        index.insertKey(recordId, documentId, category.name)
        val rowId = index.keyRowId(recordId) ?: return
        index.putRecord(
            rowId = rowId,
            body = body,
            title = title,
            fileName = fileName,
            metadata = metadata,
            recordId = recordId,
            documentId = documentId,
            chunkId = chunkId,
            page = page,
            category = category.name,
            createdAt = createdAt,
        )
    }
}
