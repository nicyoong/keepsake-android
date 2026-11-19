package com.keepsake.core.database

import com.keepsake.core.common.Ulid
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.DocumentRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Local-first [DocumentRepository]. import() stores a queued row; extraction is M3. */
@Singleton
class LocalDocumentRepository @Inject constructor(
    private val documentDao: DocumentDao,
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
        documentDao.upsert(document.toEntity())
        return document
    }

    override suspend fun list(): List<Document> =
        documentDao.all().map { it.toModel() }

    override suspend fun byId(id: String): Document? =
        documentDao.byId(id)?.toModel()
}

private fun DocumentEntity.toModel(): Document = Document(
    id = id,
    contentHash = contentHash,
    name = name,
    type = DocType.valueOf(type),
    createdAt = createdAt,
)

private fun Document.toEntity(): DocumentEntity = DocumentEntity(
    id = id,
    contentHash = contentHash,
    name = name,
    type = type.name,
    createdAt = createdAt,
)
