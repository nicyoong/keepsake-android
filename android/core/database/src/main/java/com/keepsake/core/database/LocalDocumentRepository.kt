package com.keepsake.core.database

import com.keepsake.core.common.Ulid
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.model.SyncStatus
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.library.LibraryQuery
import com.keepsake.domain.search.DocumentIndexer
import com.keepsake.domain.search.NoDocumentIndexer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Local-first [DocumentRepository]. import() stores a queued row; extraction is M3. */
@Singleton
class LocalDocumentRepository @Inject constructor(
    private val database: AppDatabase,
    private val documentDao: DocumentDao,
    private val recorder: SyncChangeRecorder,
    private val index: DocumentIndexer = NoDocumentIndexer,
) : DocumentRepository {

    override suspend fun import(path: String): Document {
        val fileName = path.substringAfterLast('/')
        val document = Document(
            id = Ulid.new(),
            contentHash = "",
            name = fileName,
            type = DocType.TXT,
            createdAt = System.currentTimeMillis(),
        )
        database.writeTransaction {
            documentDao.upsert(document.toEntity())
            recorder.document(document.id, "UPSERT", document.createdAt)
        }
        return document
    }

    override suspend fun list(): List<Document> =
        documentDao.all().map { it.toModel() }

    override suspend fun byId(id: String): Document? =
        documentDao.byId(id)?.toModel()

    override suspend fun byContentHash(hash: String): Document? =
        documentDao.activeByContentHash(hash)?.toModel()

    override suspend fun create(document: Document): Boolean =
        database.writeTransactionResult {
            val created = documentDao.insertIfAbsent(document.toEntity()) != -1L
            if (created) recorder.document(document.id, "UPSERT", document.createdAt)
            created
        }

    override fun observeActive(): Flow<List<Document>> =
        documentDao.observeActive().map { entities -> entities.map { it.toModel() } }

    override fun observeRecent(limit: Int): Flow<List<Document>> =
        documentDao.observeRecent(limit).map { entities -> entities.map { it.toModel() } }

    override fun observeLibraryPage(
        query: LibraryQuery,
        limit: Int,
        offset: Int,
    ): Flow<List<Document>> {
        val binding = query.binding(System.currentTimeMillis())
        return documentDao.observeLibraryPage(
            binding.search?.let(::likePattern), binding.type, binding.state,
            binding.createdFrom, binding.tagId, binding.sort,
            limit.coerceIn(1, MAX_PAGE_SIZE), offset.coerceAtLeast(0),
        ).map { entities -> entities.map { it.toModel() } }
    }

    override fun observeLibraryCount(query: LibraryQuery): Flow<Int> {
        val binding = query.binding(System.currentTimeMillis())
        return documentDao.observeLibraryCount(
            binding.search?.let(::likePattern), binding.type, binding.state,
            binding.createdFrom, binding.tagId,
        )
    }

    override suspend fun markState(id: String, state: IngestState, at: Long): Boolean =
        documentDao.updateState(id, state.name, at, SyncStatus.PENDING.name) > 0

    override suspend fun pendingIngest(limit: Int): List<Document> =
        documentDao.byState(IngestState.QUEUED.name, limit.coerceIn(1, MAX_PAGE_SIZE))
            .map { it.toModel() }

    override suspend fun softDelete(id: String, at: Long): Boolean {
        val deleted = database.writeTransactionResult {
            val changed = documentDao.softDelete(id, at, SyncStatus.PENDING.name) > 0
            if (changed) recorder.document(id, "DELETE", at)
            changed
        }
        if (deleted) index.remove(id)
        return deleted
    }

    override suspend fun softDeleteMany(ids: List<String>, at: Long): Int =
        if (ids.isEmpty()) {
            0
        } else {
            val deleted = database.transactionDao().runForCount {
                val changed = documentDao.softDeleteMany(ids, at, SyncStatus.PENDING.name)
                ids.forEach { recorder.document(it, "DELETE", at) }
                changed
            }
            ids.forEach { index.remove(it) }
            deleted
        }

    override suspend fun updateMetadata(
        id: String,
        title: String,
        summary: String?,
        at: Long,
    ): Boolean {
        val updated = database.writeTransactionResult {
            val changed = documentDao.updateMetadata(id, title, summary, at, SyncStatus.PENDING.name) > 0
            if (changed) recorder.document(id, "UPSERT", at)
            changed
        }
        if (updated) index.reindex(id)
        return updated
    }

    companion object {
        /** Upper bound for one library page so a caller cannot read the whole table. */
        const val MAX_PAGE_SIZE = 200
    }
}

private fun DocumentEntity.toModel(): Document = Document(
    id = id,
    contentHash = contentHash,
    name = name,
    title = title,
    mimeType = mimeType,
    fileSize = fileSize,
    storagePath = storagePath,
    type = DocType.valueOf(type),
    state = IngestState.valueOf(state),
    summary = summary,
    checksum = checksum,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = SyncStatus.valueOf(syncStatus),
    version = version,
)

private fun Document.toEntity(): DocumentEntity = DocumentEntity(
    id = id,
    contentHash = contentHash,
    name = name,
    title = title,
    mimeType = mimeType,
    fileSize = fileSize,
    storagePath = storagePath,
    type = type.name,
    state = state.name,
    summary = summary,
    checksum = checksum,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus.name,
    version = version,
)
