package com.keepsake.domain

import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.library.LibraryQuery
import kotlinx.coroutines.flow.Flow

interface DocumentRepository {
    suspend fun import(path: String): Document
    suspend fun list(): List<Document>
    suspend fun byId(id: String): Document?

    /** The active document whose content hash matches, or null when none is stored. */
    suspend fun byContentHash(hash: String): Document?

    /** Stores a fully described document once. False when the id is already stored. */
    suspend fun create(document: Document): Boolean

    /** Moves an active document to a new ingestion state. False when it is unknown. */
    suspend fun markState(id: String, state: IngestState, at: Long): Boolean

    /** Active documents still waiting for their first processing stage. */
    suspend fun pendingIngest(limit: Int = 100): List<Document>

    /** Documents that are not tombstoned, newest first. */
    fun observeActive(): Flow<List<Document>>

    /** The most recently created documents that are not tombstoned. */
    fun observeRecent(limit: Int): Flow<List<Document>>

    /** Active documents matching [query], ordered and sliced by the database. */
    fun observeLibraryPage(query: LibraryQuery, limit: Int, offset: Int): Flow<List<Document>>

    /** Number of active documents matching [query]. */
    fun observeLibraryCount(query: LibraryQuery): Flow<Int>

    /** Tombstones every listed document in one transaction. Returns affected rows. */
    suspend fun softDeleteMany(ids: List<String>, at: Long): Int

    /** Tombstones a document so it disappears locally and can replicate as a delete. */
    suspend fun softDelete(id: String, at: Long): Boolean

    /** Updates user editable metadata. Returns false when the document is unknown. */
    suspend fun updateMetadata(id: String, title: String, summary: String?, at: Long): Boolean
}
