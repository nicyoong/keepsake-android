package com.keepsake.feature.ingest.importer

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.keepsake.domain.ingest.ImportNaming
import com.keepsake.domain.ingest.ImportableFile
import java.io.IOException
import java.io.InputStream

/**
 * Reads a picked document URI lazily. The display name and declared size are hints from
 * the provider; the engine validates the actual bytes before anything is stored.
 */
class ContentUriImportSources(private val resolver: ContentResolver) : ImportSources {

    override fun file(uri: String): ImportableFile? {
        val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        val mimeType = runCatching { resolver.getType(parsed) }.getOrNull()
        val (name, size) = columns(parsed)
        return object : ImportableFile {
            override val displayName = ImportNaming.displayName(name)
            override val declaredMimeType = mimeType
            override val declaredSizeBytes = size
            override fun openStream(): InputStream =
                resolver.openInputStream(parsed) ?: throw IOException("no stream for the picked document")
        }
    }

    private fun columns(uri: Uri): Pair<String?, Long?> = runCatching {
        resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null to null
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            val name = if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                cursor.getString(nameIndex)
            } else {
                null
            }
            val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                cursor.getLong(sizeIndex)
            } else {
                null
            }
            name to size
        }
    }.getOrNull() ?: (null to null)
}
