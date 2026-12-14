package com.keepsake.server.api.storage

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.storage.ByteRange
import com.keepsake.server.domain.storage.DownloadPlan
import com.keepsake.server.domain.storage.DownloadResult
import com.keepsake.server.domain.storage.DownloadService
import com.keepsake.server.domain.storage.DownloadSession
import com.keepsake.server.domain.storage.StoragePolicy
import com.keepsake.server.domain.storage.StorageRepository
import io.mockk.every
import io.mockk.mockk
import java.io.OutputStream
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class DownloadStreamControllerTest {
    private val downloads = mockk<DownloadService>()
    private val repository = mockk<StorageRepository>(relaxed = true)
    private val mvc = TestMvc.build(DownloadController(downloads, repository, StoragePolicy()))
    private val owner = StorageApiFixtures.owner
    private val downloadId = UUID.randomUUID()
    private val session = DownloadSession(
        downloadId, UUID.randomUUID(), owner, UUID.randomUUID(), null,
        StorageApiFixtures.now, StorageApiFixtures.now.plusSeconds(300),
    )
    private val version = StorageApiFixtures.version(session.documentId)

    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    private fun stream(plan: DownloadPlan, body: ByteArray, rangeHeader: String? = null) {
        every { downloads.plan(owner, downloadId, rangeHeader) } returns plan
        every { downloads.stream(any(), any()) } answers {
            secondArg<OutputStream>().write(body)
            DownloadResult(plan.version, body.size.toLong(), plan.version.fileSize, plan.version.sha256, plan.partial)
        }
    }

    @Test
    fun `a whole download streams with its headers`() {
        stream(DownloadPlan(session, version, null), byteArrayOf(1, 2, 3))
        val response = mvc.perform(get("/api/v1/downloads/$downloadId").principal(principal()))
            .andExpect(status().isOk)
            .andExpect(header().string(HttpHeaders.ACCEPT_RANGES, "bytes"))
            .andExpect(header().string("X-Content-SHA256", version.sha256))
            .andExpect(header().string(HttpHeaders.ETAG, "\"${version.sha256}\""))
            .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"lease.pdf\""))
            .andReturn()
        assertArrayEquals(byteArrayOf(1, 2, 3), response.response.contentAsByteArray)
    }

    @Test
    fun `a range download answers with partial content`() {
        stream(DownloadPlan(session, version, ByteRange(0, 2)), byteArrayOf(1, 2, 3), "bytes=0-2")
        mvc.perform(
            get("/api/v1/downloads/$downloadId").principal(principal()).header(HttpHeaders.RANGE, "bytes=0-2")
        )
            .andExpect(status().isPartialContent)
            .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 0-2/10"))
    }

    @Test
    fun `a filename cannot break the disposition header`() {
        val unsafe = version.copy(originalFilename = "a\"b\\c\r\n.pdf")
        stream(DownloadPlan(session, unsafe, null), ByteArray(0))
        mvc.perform(get("/api/v1/downloads/$downloadId").principal(principal()))
            .andExpect(header().string(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"abc.pdf\"",
            ))
    }
}
