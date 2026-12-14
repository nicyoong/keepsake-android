package com.keepsake.server.api.storage

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.storage.StoragePolicy
import com.keepsake.server.domain.storage.StorageRepository
import com.keepsake.server.domain.storage.UploadPartView
import com.keepsake.server.domain.storage.UploadService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.UUID
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class UploadPartControllerTest {
    private val uploads = mockk<UploadService>()
    private val repository = mockk<StorageRepository>(relaxed = true)
    private val owner = StorageApiFixtures.owner
    private val uploadId = UUID.randomUUID()

    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    @Test
    fun `a part is sent to the upload service`() {
        val mvc = TestMvc.build(UploadController(uploads, repository, StoragePolicy(partSize = 16)))
        every { uploads.putPart(owner, uploadId, 1, StorageApiFixtures.sha, any()) } returns
            UploadPartView(1, 5, StorageApiFixtures.sha, "etag-1", alreadyStored = false)
        mvc.perform(
            post("/api/v1/uploads/$uploadId/parts?partNumber=1")
                .principal(principal())
                .header("X-Part-SHA256", StorageApiFixtures.sha)
                .content(byteArrayOf(1, 2, 3, 4, 5))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.partNumber").value(1))
            .andExpect(jsonPath("$.etag").value("etag-1"))
            .andExpect(jsonPath("$.alreadyStored").value(false))
    }

    @Test
    fun `an oversized part is rejected before the service runs`() {
        val mvc = TestMvc.build(UploadController(uploads, repository, StoragePolicy(partSize = 4)))
        mvc.perform(
            post("/api/v1/uploads/$uploadId/parts?partNumber=1")
                .principal(principal())
                .header("X-Part-SHA256", StorageApiFixtures.sha)
                .content(byteArrayOf(1, 2, 3, 4, 5, 6))
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("PART_TOO_LARGE"))
        verify(exactly = 0) { uploads.putPart(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `completing an upload returns the new version`() {
        val mvc = TestMvc.build(UploadController(uploads, repository, StoragePolicy()))
        val version = StorageApiFixtures.version(documentId = UUID.randomUUID())
        every { uploads.complete(owner, uploadId) } returns version
        mvc.perform(post("/api/v1/uploads/$uploadId/complete").principal(principal()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.versionId").value(version.id.toString()))
            .andExpect(jsonPath("$.state").value("AVAILABLE"))
    }

    @Test
    fun `the version list is returned for a document`() {
        val mvc = TestMvc.build(UploadController(uploads, repository, StoragePolicy()))
        val documentId = UUID.randomUUID()
        every { repository.versions(owner, documentId) } returns listOf(
            StorageApiFixtures.version(documentId),
            StorageApiFixtures.version(documentId),
        )
        mvc.perform(get("/api/v1/documents/$documentId/versions").principal(principal()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].versionNumber").value(1))
    }
}
