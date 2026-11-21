package com.keepsake.feature.ingest.storage

import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PrivateDocumentStorageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val bytes = "%PDF-1.7\nhello".toByteArray()
    private val storage by lazy { PrivateDocumentStorage(folder.root) }
    @Test
    fun `promotion moves the staged copy into its own folder`() = runBlocking {
        val staged = storage.stage("d1", "pdf", 1_000L, { ByteArrayInputStream(bytes) })

        val path = storage.promote(staged)

        assertEquals("keepsake/documents/d1/original.pdf", path)
        assertTrue(storage.exists(path))
        assertFalse(File(folder.root, staged.stagingPath).exists())
        assertEquals(bytes.toList(), storage.open(path).readBytes().toList())
    }

    @Test
    fun `staging cleanup removes only files older than the limit`() = runBlocking {
        val staging = File(folder.root, PrivateDocumentStorage.STAGING).apply { mkdirs() }
        val old = File(staging, "old.part").apply { writeText("x"); setLastModified(1_000L) }
        val recent = File(staging, "recent.part").apply { writeText("y") }

        assertEquals(1, storage.cleanStaging(60_000L))
        assertFalse(old.exists())
        assertTrue(recent.exists())
    }

    @Test
    fun `a parser gets the private file for random access`() = runBlocking {
        val path = storage.promote(
            storage.stage("d1", "pdf", 1_000L, { ByteArrayInputStream(bytes) }),
        )

        val file = storage.localFile(path)
        assertTrue(file.isFile)
        assertEquals(bytes.toList(), file.readBytes().toList())
        assertTrue(runCatching { storage.localFile("../escape.pdf") }.isFailure)
    }

    @Test
    fun `a path that escapes the root is refused and delete is safe`() = runBlocking {
        assertTrue(runCatching { storage.open("../escape.pdf") }.isFailure)
        storage.delete("keepsake/documents/missing/original.pdf")
        assertFalse(storage.exists("keepsake/documents/missing/original.pdf"))
    }
}
