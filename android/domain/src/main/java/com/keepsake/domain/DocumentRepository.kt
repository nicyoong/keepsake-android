package com.keepsake.domain

import com.keepsake.core.model.Document
import kotlinx.coroutines.flow.Flow

interface DocumentRepository {
    suspend fun import(path: String): Document
    suspend fun list(): List<Document>
    suspend fun byId(id: String): Document?

    /** Documents that are not tombstoned, newest first. */
    fun observeActive(): Flow<List<Document>>

    /** The most recently created documents that are not tombstoned. */
    fun observeRecent(limit: Int): Flow<List<Document>>

    /** Tombstones a document so it disappears locally and can replicate as a delete. */
    suspend fun softDelete(id: String, at: Long): Boolean

    /** Updates user editable metadata. Returns false when the document is unknown. */
    suspend fun updateMetadata(id: String, title: String, summary: String?, at: Long): Boolean
}
