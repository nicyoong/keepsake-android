package com.keepsake.core.database

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.DocumentRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local-first [DocumentRepository] backed by Room. import() persists a row in the
 * queued state; extraction and embedding are separate pipelines (M3).
 */
@Singleton
class LocalDocumentRepository @Inject constructor(
    private val documentDao: DocumentDao,
) : DocumentRepository {

    override suspend fun import(path: String): Document {
        val document = Document(
            id = path,
            contentHash = "",
            name = path.substringAfterLast('/'),
            type = DocType.TXT,
            createdAt = System.currentTimeMillis(),
            state = IngestState.QUEUED,
        )
        documentDao.upsert(document.toEntity())
        return document
    }

    override suspend fun list(): List<Document> =
        documentDao.all().map { it.toModel() }

    override suspend fun byId(id: String): Document? =
        documentDao.byId(id)?.toModel()
}

private fun DocumentEntity.toModel(): Document =
    Document(
        id = id,
        contentHash = contentHash,
        name = name,
        type = runCatching { DocType.valueOf(type) }.getOrDefault(DocType.TXT),
        createdAt = createdAt,
        state = runCatching { IngestState.valueOf(state) }.getOrDefault(IngestState.QUEUED),
        summary = summary,
        checksum = checksum,
    )

private fun Document.toEntity(): DocumentEntity =
    DocumentEntity(
        id = id,
        contentHash = contentHash,
        name = name,
        type = type.name,
        createdAt = createdAt,
        state = state.name,
        summary = summary,
        checksum = checksum,
    )
