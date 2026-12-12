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
