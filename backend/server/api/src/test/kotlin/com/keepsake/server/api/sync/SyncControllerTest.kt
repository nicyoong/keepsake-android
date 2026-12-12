package com.keepsake.server.api.sync

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.sync.SyncBatchResult
import com.keepsake.server.domain.sync.SyncChange
import com.keepsake.server.domain.sync.SyncChangeType
import com.keepsake.server.domain.sync.SyncConflict
import com.keepsake.server.domain.sync.SyncOutcome
import com.keepsake.server.domain.sync.SyncOutcomeStatus
import com.keepsake.server.domain.sync.SyncPullPage
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.domain.sync.SyncService
import com.keepsake.server.domain.sync.SyncStatus
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class SyncControllerTest {
    private val sync = mockk<SyncService>()
    private lateinit var mvc: MockMvc
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val principal = UsernamePasswordAuthenticationToken(owner.toString(), null)
    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(SyncController(sync))
    }

    @Test
    fun `a push returns one outcome for the operation`() {
        every { sync.push(owner, any()) } returns SyncBatchResult(
            listOf(SyncOutcome("op-1", SyncOutcomeStatus.ACCEPTED, 1L)),
            Instant.EPOCH,
        )
        mvc.perform(
            post("/api/v1/sync/push").principal(principal).contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"deviceId":"$device","protocolVersion":1,"operations":[{"operationId":"op-1",
                    "resourceType":"DOCUMENT","resourceId":"$id","operationType":"UPSERT",
                    "baseVersion":0,"payloadVersion":1,"payload":{"title":"Lease"}}]}""",
                ),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.outcomes[0].status").value("ACCEPTED"))
            .andExpect(jsonPath("$.outcomes[0].resourceVersion").value(1))
    }
    @Test
    fun `a conflict response exposes both versions`() {
        val conflict = SyncConflict(
            SyncResourceType.DOCUMENT, id, 1L, 2L,
            mapOf("title" to "Server"), mapOf("title" to "Client"), setOf("title"), false,
        )
        every { sync.push(owner, any()) } returns SyncBatchResult(
            listOf(SyncOutcome("op-1", SyncOutcomeStatus.CONFLICT, 2L, conflict)),
            Instant.EPOCH,
        )
        mvc.perform(
            post("/api/v1/sync/push").principal(principal).contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"deviceId":"$device","protocolVersion":1,"operations":[{"operationId":"op-1",
                    "resourceType":"DOCUMENT","resourceId":"$id","operationType":"UPSERT",
                    "baseVersion":1,"payloadVersion":1,"payload":{"title":"Client"}}]}""",
                ),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.outcomes[0].status").value("CONFLICT"))
            .andExpect(jsonPath("$.outcomes[0].conflict.serverPayload.title").value("Server"))
            .andExpect(jsonPath("$.outcomes[0].conflict.clientPayload.title").value("Client"))
    }

    @Test
    fun `a pull returns the page and its next cursor`() {
        val change = SyncChange(
            1L, SyncResourceType.DOCUMENT, id, 1L, SyncChangeType.CREATED,
            owner, Instant.EPOCH, false, mapOf("title" to "Lease"),
        )
        every { sync.pull(owner, "", 50) } returns SyncPullPage(listOf(change), "next", false, 1L)
        mvc.perform(get("/api/v1/sync/pull").principal(principal))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.changes[0].sequence").value(1))
            .andExpect(jsonPath("$.nextCursor").value("next"))
    }

    @Test
    fun `status reports the latest server sequence`() {
        every { sync.status(owner) } returns SyncStatus(12L, Instant.EPOCH, null)
        mvc.perform(get("/api/v1/sync/status").principal(principal))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.latestSequence").value(12))
    }
}
