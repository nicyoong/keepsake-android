package com.keepsake.feature.ingest.storage

import com.keepsake.domain.ingest.IngestionError
import com.keepsake.domain.ingest.IngestionException
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StreamingCopyTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `the copy is hashed and reported while streaming`() {
        val bytes = "%PDF-1.7\nhello".toByteArray()
        val file = File(folder.root, "staged.part")
        val progress = mutableListOf<Long>()

        val result = StreamingCopy(file, 1_000L) { progress += it }.copyFrom { ByteArrayInputStream(bytes) }
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

        assertEquals(sha, result.sha256)
        assertEquals(bytes.size.toLong(), result.sizeBytes)
        assertEquals(listOf(bytes.size.toLong()), progress)
        assertEquals(bytes.toList(), file.readBytes().toList())
    }

    @Test
    fun `oversized, empty and unreadable sources are rejected and cleaned`() {
        val bytes = "%PDF-1.7\nhello".toByteArray()
        val oversized = File(folder.root, "large.part")
        val large = runCatching {
            StreamingCopy(oversized, 4L) {}.copyFrom { ByteArrayInputStream(bytes) }
        }.exceptionOrNull() as IngestionException
        assertEquals(4L, (large.error as IngestionError.FileTooLarge).limitBytes)
        assertFalse(oversized.exists())

        val empty = File(folder.root, "empty.part")
        val emptyFailure = runCatching {
            StreamingCopy(empty, 10L) {}.copyFrom { ByteArrayInputStream(ByteArray(0)) }
        }.exceptionOrNull() as IngestionException
        assertTrue(emptyFailure.error is IngestionError.EmptyFile)

        val denied = runCatching {
            StreamingCopy(File(folder.root, "denied.part"), 10L) {}.copyFrom { throw IOException("no") }
        }.exceptionOrNull() as IngestionException
        assertTrue(denied.error is IngestionError.Inaccessible)
    }
}
