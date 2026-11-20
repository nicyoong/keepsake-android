package com.keepsake.domain.ingest

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class FakeDocumentFileStorageTest {
    private val bytes = byteArrayOf(1, 2, 3, 4)
    private val storage = FakeDocumentFileStorage()

    @Test
    fun `staging then promoting keeps the bytes in the final folder`() = runTest {
        val staged = storage.stage("d1", "pdf", 10L, { ByteArrayInputStream(bytes) })

        assertEquals(4L, staged.sizeBytes)
        assertTrue(staged.stagingPath.startsWith("staging/"))
        assertEquals("documents/d1/original.pdf", storage.promote(staged))
        assertTrue(storage.exists("documents/d1/original.pdf"))
        assertEquals(bytes.toList(), storage.open("documents/d1/original.pdf").use { it.readBytes() }.toList())
    }

    @Test
    fun `empty and oversized sources are rejected with their reason`() = runTest {
        val empty = runCatching {
            storage.stage("d1", "pdf", 10L, { ByteArrayInputStream(ByteArray(0)) })
        }.exceptionOrNull() as IngestionException
        assertTrue(empty.error is IngestionError.EmptyFile)

        val large = runCatching {
            storage.stage("d1", "pdf", 3L, { ByteArrayInputStream(bytes) })
        }.exceptionOrNull() as IngestionException
        assertEquals(3L, (large.error as IngestionError.FileTooLarge).limitBytes)
    }

    @Test
    fun `delete is safe for an unknown path`() = runTest {
        storage.delete("documents/missing/original.pdf")
        assertFalse(storage.exists("documents/missing/original.pdf"))
    }
}
