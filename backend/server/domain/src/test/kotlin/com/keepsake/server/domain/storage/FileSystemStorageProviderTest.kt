package com.keepsake.server.domain.storage

import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class FileSystemStorageProviderTest {

    @TempDir
    lateinit var directory: Path

    private fun key(): String =
        ObjectKeyFactory.key(UUID.randomUUID(), UUID.randomUUID(), 1)

    @Test
    fun aSmallObjectIsStoredAndReadBack() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        provider.put(key, "hello".toByteArray().inputStream(), 5, "text/plain")
        assertTrue(provider.exists(key))
        assertArrayEquals("hello".toByteArray(), provider.open(key).readBytes())
        assertEquals(5, provider.metadata(key)?.size)
        provider.delete(key)
        assertFalse(provider.exists(key))
    }

    @Test
    fun aMultipartObjectIsAssembledInPartOrder() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        val ref = provider.initiateMultipart(key, "application/pdf")
        val one = provider.uploadPart(ref, key, 2, "world".toByteArray().inputStream(), 5)
        provider.uploadPart(ref, key, 1, "hello ".toByteArray().inputStream(), 6)
        val complete = provider.completeMultipart(
            ref, key, listOf(StoragePart(1, one), StoragePart(2, one)),
        )
        assertEquals(11, complete.size)
        assertArrayEquals("hello world".toByteArray(), provider.open(key).readBytes())
    }

    @Test
    fun cancellationRemovesStagedParts() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        val ref = provider.initiateMultipart(key, "application/pdf")
        provider.uploadPart(ref, key, 1, "x".toByteArray().inputStream(), 1)
        provider.cancelMultipart(ref, key)
        assertFalse(provider.exists(key))
    }

    @Test
    fun keysCannotEscapeTheStorageRoot() {
        val provider = FileSystemStorageProvider(directory)
        assertThrows(IllegalArgumentException::class.java) {
            provider.put("../escape", "x".toByteArray().inputStream(), 1, "text/plain")
        }
    }

    @Test
    fun aWrongObjectSizeIsRejected() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        assertThrows(IntegrityException::class.java) {
            provider.put(key, "hello".toByteArray().inputStream(), 6, "text/plain")
        }
        assertFalse(provider.exists(key))
    }

    @Test
    fun anUnknownUploadHasNoStagedPart() {
        val provider = FileSystemStorageProvider(directory)
        assertThrows(IllegalStateException::class.java) {
            provider.uploadPart("missing", key(), 1, "x".toByteArray().inputStream(), 1)
        }
    }

    @Test
    fun aPartWithTheWrongSizeIsRejected() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        val ref = provider.initiateMultipart(key, "application/pdf")
        assertThrows(IntegrityException::class.java) {
            provider.uploadPart(ref, key, 1, "x".toByteArray().inputStream(), 2)
        }
    }

    @Test
    fun aMissingPartCannotBeCompleted() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        val ref = provider.initiateMultipart(key, "application/pdf")
        provider.uploadPart(ref, key, 1, "x".toByteArray().inputStream(), 1)
        assertThrows(IntegrityException::class.java) {
            provider.completeMultipart(ref, key, listOf(StoragePart(2, "fs-2-1")))
        }
    }

    @Test
    fun aMissingObjectHasNoMetadata() {
        val provider = FileSystemStorageProvider(directory)
        assertEquals(null, provider.metadata(key()))
    }

    @Test
    fun aBoundedStreamStopsAtTheLimit() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        provider.put(key, "0123456789".toByteArray().inputStream(), 10, "text/plain")
        provider.open(key, 3, 3).use { stream ->
            assertEquals('3'.code, stream.read())
            assertEquals('4'.code, stream.read())
            assertEquals('5'.code, stream.read())
            assertEquals(-1, stream.read())
        }
    }

    @Test
    fun progressIsReportedForEveryChunk() {
        val chunks = mutableListOf<Long>()
        val total = "12345".toByteArray().inputStream().let { input ->
            input.copyToWithProgress(java.io.ByteArrayOutputStream()) { chunks += it }
        }
        assertEquals(5L, total)
        assertEquals(listOf(5L), chunks)
    }

    @Test
    fun aRangeReadStartsAtTheOffset() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        provider.put(key, "0123456789".toByteArray().inputStream(), 10, "text/plain")
        assertArrayEquals("345".toByteArray(), provider.open(key, 3, 3).readBytes())
        assertTrue(Files.exists(directory))
    }
}
