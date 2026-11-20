package com.keepsake.domain.ingest

import kotlinx.coroutines.CancellationException

/**
 * Reads only the leading bytes of a source. The source is closed immediately, so a
 * large document is never copied in memory just to learn what it is.
 */
object SourceInspector {
    const val HEADER_BYTES = 8

    fun inspect(file: ImportableFile): DetectedFormat {
        val header = try {
            file.openStream().use { stream ->
                val bytes = ByteArray(HEADER_BYTES)
                val read = stream.read(bytes)
                if (read > 0) bytes.copyOf(read) else bytes
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IngestionException(IngestionError.Inaccessible, e)
        }
        return FileSignature.detect(header)
            ?: throw IngestionException(IngestionError.UnsupportedFormat)
    }
}
