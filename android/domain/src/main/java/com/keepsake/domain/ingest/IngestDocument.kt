package com.keepsake.domain.ingest

import com.keepsake.core.common.Ulid
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.DocumentRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class IngestDocument(
    private val documents: DocumentRepository,
    private val storage: DocumentFileStorage,
    private val rules: ImportRules = ImportRules(),
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { Ulid.new() },
) {
    private val commitLock = Mutex()

    suspend operator fun invoke(
        file: ImportableFile,
        onProgress: (ImportProgress) -> Unit = {},
    ): IngestionResult = try {
        import(file, onProgress)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IngestionException) {
        IngestionResult.Rejected(e.error)
    } catch (e: Exception) {
        IngestionResult.Rejected(IngestionError.StorageFailure(e.message ?: "storage"))
    }

    private suspend fun import(
        file: ImportableFile,
        onProgress: (ImportProgress) -> Unit,
    ): IngestionResult {
        val detected = SourceInspector.inspect(file)
        rules.validate(file.declaredMimeType, file.declaredSizeBytes, detected)
            ?.let { throw IngestionException(it) }
        val documentId = newId()
        val staged = storage.stage(
            documentId = documentId, extension = detected.extension,
            maxBytes = rules.maxFileSizeBytes,
            openStream = file::openStream,
            onProgress = { copied -> onProgress(ImportProgress(copied, file.declaredSizeBytes)) },
        )
        return commitLock.withLock { commit(documentId, staged, detected, file.displayName) }
    }

    /** Runs the duplicate check, move and insert as one serialized step. */
    private suspend fun commit(
        documentId: String,
        staged: StagedFile,
        detected: DetectedFormat,
        rawName: String,
    ): IngestionResult {
        val existing = try {
            documents.byContentHash(staged.sha256)
        } catch (e: Exception) {
            storage.delete(staged.stagingPath)
            throw IngestionException(IngestionError.DatabaseFailure(e.message ?: "database"), e)
        }
        if (existing != null) {
            storage.delete(staged.stagingPath)
            return IngestionResult.Duplicate(existing.id, existing.title)
        }
        val path = try {
            storage.promote(staged)
        } catch (e: CancellationException) {
            storage.delete(staged.stagingPath)
            throw e
        } catch (e: Exception) {
            storage.delete(staged.stagingPath)
            throw IngestionException(IngestionError.StorageFailure(e.message ?: "storage"), e)
        }
        val at = now()
        val name = ImportNaming.displayName(rawName)
        val document = Document(
            id = documentId,
            contentHash = staged.sha256,
            name = name,
            title = name,
            mimeType = detected.mimeType,
            fileSize = staged.sizeBytes,
            storagePath = path,
            type = detected.type,
            state = IngestState.QUEUED,
            checksum = staged.sha256,
            createdAt = at,
            updatedAt = at,
        )
        val created = try {
            documents.create(document)
        } catch (e: Exception) {
            storage.delete(path)
            throw IngestionException(IngestionError.DatabaseFailure(e.message ?: "database"), e)
        }
        if (!created) {
            storage.delete(path)
            throw IngestionException(IngestionError.DatabaseFailure("document id already exists"))
        }
        return IngestionResult.Imported(document)
    }
}
