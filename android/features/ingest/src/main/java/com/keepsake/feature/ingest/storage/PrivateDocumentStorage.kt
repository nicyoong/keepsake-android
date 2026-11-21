package com.keepsake.feature.ingest.storage

import com.keepsake.domain.ingest.DocumentFileStorage
import com.keepsake.domain.ingest.StagedFile
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream

/**
 * Private storage under files/keepsake. Staged copies move to documents/{id}/original.{ext}
 * and database paths stay relative, so no absolute path reaches the interface.
 */
class PrivateDocumentStorage(private val root: File) : DocumentFileStorage {

    override suspend fun stage(
        documentId: String,
        extension: String,
        maxBytes: Long,
        openStream: () -> InputStream,
        onProgress: (Long) -> Unit,
    ): StagedFile {
        val target = File(File(root, STAGING).apply { mkdirs() }, "$documentId.part")
        val copy = StreamingCopy(target, maxBytes, onProgress).copyFrom(openStream)
        return StagedFile(documentId, "$STAGING/$documentId.part", extension, copy.sizeBytes, copy.sha256)
    }

    override suspend fun promote(staged: StagedFile): String {
        val source = resolve(staged.stagingPath)
        val folder = File(root, "$DOCUMENTS/${staged.documentId}").apply { mkdirs() }
        val target = File(folder, "original.${staged.extension}")
        if (!source.renameTo(target)) {
            val temporary = File(folder, "original.tmp")
            source.copyTo(temporary, overwrite = true)
            if (!temporary.renameTo(target)) {
                temporary.delete()
                throw IOException("could not move the staged file")
            }
            source.delete()
        }
        return "$DOCUMENTS/${staged.documentId}/${target.name}"
    }

    override suspend fun delete(relativePath: String) {
        resolve(relativePath).delete()
    }

    override suspend fun exists(relativePath: String): Boolean = resolve(relativePath).isFile

    override suspend fun open(relativePath: String): InputStream = FileInputStream(resolve(relativePath))

    override fun localFile(relativePath: String): File = resolve(relativePath)

    override suspend fun cleanStaging(olderThanMillis: Long): Int {
        val cutoff = System.currentTimeMillis() - olderThanMillis
        return File(root, STAGING).listFiles().orEmpty().count { it.lastModified() < cutoff && it.delete() }
    }

    private fun resolve(relativePath: String): File {
        require(relativePath.isNotBlank() && ".." !in relativePath) { "unsafe path" }
        val base = root.canonicalFile
        val file = File(base, relativePath).canonicalFile
        require(file.path.startsWith(base.path + File.separator)) { "unsafe path" }
        return file
    }

    companion object {
        const val DOCUMENTS = "keepsake/documents"
        const val STAGING = "keepsake/staging"
    }
}
