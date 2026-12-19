package com.keepsake.server.domain.documents

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.ForbiddenException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DocumentServiceTest {

    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val owner = UUID.randomUUID()

    private class FakeDocuments : DocumentRepository {
        val rows = linkedMapOf<UUID, DocumentMetadata>()
        override fun findById(ownerId: UUID, id: UUID): DocumentMetadata? =
            rows[id]?.takeIf { it.ownerId == ownerId && it.deletedAt == null }

        override fun findByClientId(ownerId: UUID, clientId: String): DocumentMetadata? =
            rows.values.firstOrNull { it.ownerId == ownerId && it.clientId == clientId && it.deletedAt == null }

        override fun findAll(ownerId: UUID, page: Int, size: Int): PageResult<DocumentMetadata> {
            val all = rows.values.filter { it.ownerId == ownerId && it.deletedAt == null }
            return PageResult(all.drop(page * size).take(size), page, size, all.size.toLong())
        }

        override fun save(document: DocumentMetadata): DocumentMetadata {
            rows[document.id] = document
            return document
        }

        override fun softDelete(ownerId: UUID, id: UUID, at: Instant): Boolean {
            val row = rows[id]?.takeIf { it.ownerId == ownerId } ?: return false
            rows[id] = row.copy(deletedAt = row.deletedAt ?: at, updatedAt = at)
            return true
        }
    }

    private fun command(title: String = "Lease", tags: List<String> = listOf("home")) = CreateDocumentCommand(
        clientId = "device-1",
        title = title,
        originalFilename = "lease.pdf",
        mimeType = "application/pdf",
        fileSize = 1024,
        documentType = DocumentType.PDF,
        creationDate = null,
        lastModifiedAt = null,
        tags = tags,
    )

    @Test
    fun createTrimsTextAndNormalizesTags() {
        val service = DocumentService(FakeDocuments())
        val created = service.create(owner, command(title = "  Lease  ", listOf("Home", " home ", "")), now)
        assertEquals("Lease", created.title)
        assertEquals(listOf("Home"), created.tags)
        assertEquals(ProcessingStatus.QUEUED, created.processingStatus)
        assertEquals(now, created.createdAt)
    }

    @Test
    fun duplicateClientIdIsRejectedForTheSameOwner() {
        val service = DocumentService(FakeDocuments())
        service.create(owner, command(), now)
        assertThrows(ConflictException::class.java) { service.create(owner, command(), now) }
    }

    @Test
    fun anotherOwnerCannotReadOrChangeTheDocument() {
        val repo = FakeDocuments()
        val service = DocumentService(repo)
        val created = service.create(owner, command(), now)
        val stranger = UUID.randomUUID()
        assertThrows(NotFoundException::class.java) { service.get(stranger, created.id) }
        assertThrows(NotFoundException::class.java) { service.update(stranger, created.id, UpdateDocumentCommand(null, null, null, null, null, null, null, null, null), now) }
        assertThrows(NotFoundException::class.java) { service.softDelete(stranger, created.id, now) }
    }

    @Test
    fun updateOnlyChangesSuppliedFields() {
        val service = DocumentService(FakeDocuments())
        val created = service.create(owner, command(), now)
        val updated = service.update(
            owner,
            created.id,
            UpdateDocumentCommand(
                title = "New lease",
                originalFilename = null,
                mimeType = null,
                fileSize = null,
                documentType = null,
                creationDate = null,
                lastModifiedAt = null,
                processingStatus = ProcessingStatus.READY,
                tags = null,
            ),
            now.plusSeconds(30),
        )
        assertEquals("New lease", updated.title)
        assertEquals("lease.pdf", updated.originalFilename)
        assertEquals(ProcessingStatus.READY, updated.processingStatus)
        assertEquals(created.version + 1, updated.version)
    }

    @Test
    fun softDeleteHidesTheDocumentFromReadsAndList() {
        val service = DocumentService(FakeDocuments())
        val created = service.create(owner, command(), now)
        assertTrue(service.softDelete(owner, created.id, now))
        assertThrows(NotFoundException::class.java) { service.get(owner, created.id) }
        assertEquals(0, service.list(owner, 0, 20).total)
    }

    @Test
    fun readsAndDeletesAreAudited() {
        val seen = mutableListOf<com.keepsake.server.domain.security.SecurityAuditEvent>()
        val audit = object : com.keepsake.server.domain.security.AuditTrail {
            override fun record(event: com.keepsake.server.domain.security.SecurityAuditEvent) { seen += event }
        }
        val service = DocumentService(FakeDocuments(), audit)
        val created = service.create(owner, command(), now)
        service.read(owner, created.id)
        service.softDelete(owner, created.id, now)
        assertEquals(listOf("DOCUMENT_ACCESSED", "DOCUMENT_DELETED"), seen.map { it.action })
        assertEquals(created.id.toString(), seen.first().resourceId)
    }

    @Test
    fun blankTitleAndOverlongTagAreRejected() {
        val service = DocumentService(FakeDocuments())
        assertThrows(com.keepsake.server.common.BadRequestException::class.java) {
            service.create(owner, command(title = "  "), now)
        }
        assertThrows(com.keepsake.server.common.BadRequestException::class.java) {
            service.create(owner, command(tags = listOf("x".repeat(51))), now)
        }
    }
}
