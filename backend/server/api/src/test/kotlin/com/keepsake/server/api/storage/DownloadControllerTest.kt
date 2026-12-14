package com.keepsake.server.api.storage

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.storage.DownloadPlan
import com.keepsake.server.domain.storage.DownloadService
import com.keepsake.server.domain.storage.DownloadSession
import com.keepsake.server.domain.storage.StoragePolicy
import com.keepsake.server.domain.storage.StorageQuota
import com.keepsake.server.domain.storage.StorageRepository
import io.mockk.every
import io.mockk.mockk
import java.util.UUID
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class DownloadControllerTest {
    private val downloads = mockk<DownloadService>()
    private val repository = mockk<StorageRepository>()
    private val mvc = TestMvc.build(DownloadController(downloads, repository, StoragePolicy()))
    private val owner = StorageApiFixtures.owner
    private val documentId = UUID.randomUUID()
    private val session = DownloadSession(
        UUID.randomUUID(), documentId, owner, UUID.randomUUID(), null,
        StorageApiFixtures.now, StorageApiFixtures.now.plusSeconds(300),
    )

    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    @Test
    fun `a created download returns its ticket`() {
        val version = StorageApiFixtures.version(documentId)
        every { downloads.createSession(owner, documentId, null, null) } returns session
        every { downloads.plan(owner, session.id, null) } returns DownloadPlan(session, version, null)
        mvc.perform(post("/api/v1/documents/$documentId/downloads").principal(principal()))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.downloadId").value(session.id.toString()))
            .andExpect(jsonPath("$.fileSize").value(10))
            .andExpect(jsonPath("$.sha256").value(StorageApiFixtures.sha))
    }

    @Test
    fun `the requested version is passed through`() {
        val versionId = UUID.randomUUID()
        val version = StorageApiFixtures.version(documentId)
        every { downloads.createSession(owner, documentId, versionId, "device-9") } returns session
        every { downloads.plan(owner, session.id, null) } returns DownloadPlan(session, version, null)
        mvc.perform(
            post("/api/v1/documents/$documentId/downloads")
                .principal(principal())
                .contentType("application/json")
                .content("""{"versionId":"$versionId","deviceId":"device-9"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.versionId").value(session.versionId.toString()))
    }

    @Test
    fun `storage usage shows the free bytes`() {
        every { repository.quota(owner, any()) } returns
            StorageQuota(owner, maxBytes = 100, usedBytes = 30, reservedBytes = 20)
        mvc.perform(get("/api/v1/storage/usage").principal(principal()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.usedBytes").value(30))
            .andExpect(jsonPath("$.reservedBytes").value(20))
            .andExpect(jsonPath("$.availableBytes").value(50))
    }
}
