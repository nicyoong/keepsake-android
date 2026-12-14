package com.keepsake.server.api.storage

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.storage.StoragePolicy
import com.keepsake.server.domain.storage.StorageRepository
import com.keepsake.server.domain.storage.UploadService
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import java.util.UUID
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class UploadControllerTest {
    private val uploads = mockk<UploadService>()
    private val repository = mockk<StorageRepository>(relaxed = true)
    private val mvc = TestMvc.build(UploadController(uploads, repository, StoragePolicy()))
    private val owner = StorageApiFixtures.owner
    private val documentId = UUID.randomUUID()

    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    @Test
    fun `a created upload returns the session and its parts`() {
        val view = StorageApiFixtures.view()
        every { uploads.createSession(owner, documentId, any()) } returns view
        mvc.perform(
            post("/api/v1/documents/$documentId/uploads")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"expectedSize":10,"sha256":"${StorageApiFixtures.sha}",
                       "mimeType":"application/pdf","originalFilename":"lease.pdf"}"""
                )
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.uploadId").value(view.session.id.toString()))
            .andExpect(jsonPath("$.uploadedParts[0].etag").value("etag-1"))
            .andExpect(jsonPath("$.nextPartNumber").value(2))
    }

    @Test
    fun `a negative size is a validation error`() {
        mvc.perform(
            post("/api/v1/documents/$documentId/uploads")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"expectedSize":-1,"sha256":"${StorageApiFixtures.sha}",
                       "mimeType":"application/pdf","originalFilename":"lease.pdf"}"""
                )
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fieldErrors[0].field").value("expectedSize"))
    }

    @Test
    fun `an upload can be read again`() {
        val id = UUID.randomUUID()
        every { uploads.session(owner, id) } returns StorageApiFixtures.view()
        mvc.perform(get("/api/v1/uploads/$id").principal(principal()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.state").value("ACTIVE"))
            .andExpect(jsonPath("$.expectedSize").value(10))
    }

    @Test
    fun `a cancelled upload returns no content`() {
        val id = UUID.randomUUID()
        every { uploads.cancel(owner, id) } just runs
        mvc.perform(delete("/api/v1/uploads/$id").principal(principal()))
            .andExpect(status().isNoContent)
        verify { uploads.cancel(owner, id) }
    }
}
