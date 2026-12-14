package com.keepsake.server.persistence.storage

import com.keepsake.server.domain.storage.UploadPart
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class JpaStoragePartTest {
    private val parts = mockk<UploadPartJpaRepository>(relaxed = true)
    private val repository = JpaStorageRepository(
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), parts,
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
    )
    private val now = Instant.parse("2026-01-01T10:00:00Z")

    @Test
    fun `parts are listed in part order`() {
        every { parts.findAllBySessionIdOrderByPartNumberAsc(any()) } returns listOf(
            UploadPartJpaEntity(partNumber = 1, sha256 = "a", etag = "e1", createdAt = now),
            UploadPartJpaEntity(partNumber = 2, sha256 = "b", etag = "e2", createdAt = now),
        )
        assertEquals(listOf(1, 2), repository.parts(UUID.randomUUID()).map { it.partNumber })
    }

    @Test
    fun `a saved part is updated when its number already exists`() {
        val existing = UploadPartJpaEntity(partNumber = 1, sessionId = UUID.randomUUID())
        every { parts.findBySessionIdAndPartNumber(existing.sessionId, 1) } returns existing
        val captured = slot<UploadPartJpaEntity>()
        every { parts.save(capture(captured)) } answers { firstArg() }

        repository.savePart(existing.sessionId, UploadPart(1, 5, 5, "a".repeat(64), "etag-1", now))

        assertEquals(5L, captured.captured.plainSize)
        assertEquals("etag-1", captured.captured.etag)
    }

    @Test
    fun `a new part number creates a row`() {
        val sessionId = UUID.randomUUID()
        val captured = slot<UploadPartJpaEntity>()
        every { parts.findBySessionIdAndPartNumber(sessionId, 2) } returns null
        every { parts.save(capture(captured)) } answers { firstArg() }

        repository.savePart(sessionId, UploadPart(2, 7, 7, "b".repeat(64), "etag-2", now))

        assertEquals(sessionId, captured.captured.sessionId)
        assertEquals(2, captured.captured.partNumber)
    }
}
