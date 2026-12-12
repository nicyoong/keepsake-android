package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.persistence.documents.DocumentJpaEntity
import com.keepsake.server.persistence.documents.DocumentJpaRepository
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JpaSyncStoreDocumentTest {
    private val mapper = ObjectMapper().registerKotlinModule()
    private val documents = mockk<DocumentJpaRepository>()
    private val store = JpaSyncStore(
        mockk(), mockk(), mockk(), SyncOutcomeCodec(mapper), mapper, documents,
        mockk(), mockk(), mockk(), mockk(),
    )
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()

    private val payload = mapOf(
        "title" to "Lease", "originalFilename" to "lease.pdf",
        "mimeType" to "application/pdf", "documentType" to "PDF",
    )

    @Test
    fun `a create starts at version one`() {
        every { documents.existsById(id) } returns false
        every { documents.save(any()) } answers { firstArg<DocumentJpaEntity>() }
        val created = store.create(owner, SyncResourceType.DOCUMENT, id, payload, Instant.EPOCH)!!
        assertEquals(1L, created.version)
        assertEquals("Lease", created.payload["title"])
    }

    @Test
    fun `a stale update is refused`() {
        val row = DocumentJpaEntity(id = id, ownerId = owner, version = 3)
        every { documents.findByIdAndOwnerId(id, owner) } returns row
        assertNull(store.update(owner, SyncResourceType.DOCUMENT, id, 2L, payload, Instant.EPOCH))
    }
}
