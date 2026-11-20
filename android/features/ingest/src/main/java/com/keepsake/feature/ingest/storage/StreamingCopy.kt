package com.keepsake.feature.ingest.storage

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest

/** Size and SHA-256 of one completed private copy. */
internal data class CopyResult(val sizeBytes: Long, val sha256: String)

/**
 * Copies a source stream into [target] with a fixed buffer, hashing as it goes so the
 * content is never held in memory.
 */
internal class StreamingCopy(
    private val target: File,
    private val onProgress: (Long) -> Unit,
) {
    fun copyFrom(openStream: () -> InputStream): CopyResult {
        val digest = MessageDigest.getInstance("SHA-256")
        var copied = 0L
        FileOutputStream(target).use { output ->
            openStream().use { source ->
                val buffer = ByteArray(BUFFER_BYTES)
                while (true) {
                    val read = source.read(buffer)
                    if (read < 0) break
                    copied += read
                    digest.update(buffer, 0, read)
                    output.write(buffer, 0, read)
                    onProgress(copied)
                }
            }
            output.fd.sync()
        }
        return CopyResult(copied, digest.digest().hex())
    }

    private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it) }

    private companion object {
        const val BUFFER_BYTES = 64 * 1024
    }
}
