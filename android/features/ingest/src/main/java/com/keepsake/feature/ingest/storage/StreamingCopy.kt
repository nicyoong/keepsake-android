package com.keepsake.feature.ingest.storage

import com.keepsake.domain.ingest.IngestionError
import com.keepsake.domain.ingest.IngestionException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException

/** Size and SHA-256 of one completed private copy. */
internal data class CopyResult(val sizeBytes: Long, val sha256: String)

/**
 * Copies a source stream into [target] with a fixed buffer, hashing as it goes. The
 * limit is enforced on real bytes, and a failed or cancelled copy is deleted before
 * the error leaves this class.
 */
internal class StreamingCopy(
    private val target: File,
    private val maxBytes: Long,
    private val onProgress: (Long) -> Unit,
) {
    fun copyFrom(openStream: () -> InputStream): CopyResult {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = try {
            openStream()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IngestionException(IngestionError.Inaccessible, e)
        }
        var copied = 0L
        try {
            FileOutputStream(target).use { output ->
                input.use { source ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        copied += read
                        if (copied > maxBytes) {
                            throw IngestionException(IngestionError.FileTooLarge(maxBytes))
                        }
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                        onProgress(copied)
                    }
                }
                output.fd.sync()
            }
            if (copied == 0L) throw IngestionException(IngestionError.EmptyFile)
            return CopyResult(copied, digest.digest().hex())
        } catch (e: CancellationException) {
            target.delete()
            throw e
        } catch (e: IngestionException) {
            target.delete()
            throw e
        } catch (e: IOException) {
            target.delete()
            throw IngestionException(IngestionError.StorageFailure(e.message ?: "storage"), e)
        }
    }

    private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it) }

    private companion object {
        const val BUFFER_BYTES = 64 * 1024
    }
}
