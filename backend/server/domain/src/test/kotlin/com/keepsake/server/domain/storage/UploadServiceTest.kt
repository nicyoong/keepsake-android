package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class UploadServiceTest {

    @TempDir
    lateinit var directory: Path

    private val owner = UUID.randomUUID()
    private val documents = FakeDocuments()
    private val repository = InMemoryStorageRepository()
    private val clock = MutableClock(java.time.Instant.parse("2026-01-01T10:00:00Z"))
    private val published = mutableListOf<DocumentVersion>()
    private lateinit var storage: FileSystemStorageProvider
    private lateinit var service: UploadService
