package com.keepsake.server.api.documents

import com.keepsake.server.api.TestMvc

import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentService
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class DocumentControllerTest {

    private val documents = mockk<DocumentService>()
    private lateinit var mvc: MockMvc
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val document = DocumentMetadata(
        id = id,
        ownerId = owner,
        clientId = "device-doc-1",
        title = "Lease",
        originalFilename = "lease.pdf",
        mimeType = "application/pdf",
        fileSize = 1024,
        documentType = DocumentType.PDF,
        creationDate = null,
        lastModifiedAt = null,
        processingStatus = ProcessingStatus.QUEUED,
        tags = listOf("home"),
        createdAt = now,
        updatedAt = now,
    )

    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(DocumentController(documents))
    }

    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    @Test
    fun createReturnsCreatedWithTheServerId() {
        every { documents.create(owner, any(), any()) } returns document
        mvc.perform(
            post("/api/v1/documents")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"title":"Lease","originalFilename":"lease.pdf","mimeType":"application/pdf",
                       "documentType":"PDF","fileSize":1024,"tags":["home"],"clientId":"device-doc-1"}"""
                )
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(id.toString()))
            .andExpect(jsonPath("$.clientId").value("device-doc-1"))
            .andExpect(jsonPath("$.ownerId").doesNotExist())
    }

    @Test
    fun validationFailureListsTheField() {
        mvc.perform(
            post("/api/v1/documents")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":" ","originalFilename":"x.pdf","mimeType":"application/pdf","documentType":"PDF"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fieldErrors[0].field").value("title"))
    }

    @Test
    fun listUsesThePageConvention() {
        every { documents.list(owner, 0, 1) } returns PageResult(listOf(document), 0, 1, 2)
        mvc.perform(get("/api/v1/documents?page=0&size=1").principal(principal()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items[0].title").value("Lease"))
            .andExpect(jsonPath("$.hasNext").value(true))
    }

    @Test
    fun anotherAccountsDocumentIsNotFound() {
        every { documents.read(owner, id) } throws NotFoundException("DOCUMENT_NOT_FOUND", "Document not found")
        mvc.perform(get("/api/v1/documents/$id").principal(principal()))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"))
    }

    @Test
    fun updateReturnsTheChangedMetadata() {
        every { documents.update(owner, id, any(), any()) } returns document.copy(title = "New lease", version = 1)
        mvc.perform(
            patch("/api/v1/documents/$id")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":"New lease","tags":[]}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.title").value("New lease"))
            .andExpect(jsonPath("$.version").value(1))
    }

    @Test
    fun deleteReturnsNoContent() {
        every { documents.softDelete(owner, id, any()) } returns true
        mvc.perform(delete("/api/v1/documents/$id").principal(principal()))
            .andExpect(status().isNoContent)
        verify { documents.softDelete(owner, id, any()) }
    }

    @Test
    fun malformedIdentifierIsRejected() {
        mvc.perform(get("/api/v1/documents/not-a-uuid").principal(principal()))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
    }
}
