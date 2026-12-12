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
    fun aRangeReadStartsAtTheOffset() {
        val provider = FileSystemStorageProvider(directory)
        val key = key()
        provider.put(key, "0123456789".toByteArray().inputStream(), 10, "text/plain")
        assertArrayEquals("345".toByteArray(), provider.open(key, 3, 3).readBytes())
        assertTrue(Files.exists(directory))
    }
}
