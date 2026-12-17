package com.keepsake.server.api.automation

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.automation.AutomationService
import com.keepsake.server.domain.automation.AuditRecord
import com.keepsake.server.domain.automation.AutomationRepository
import com.keepsake.server.domain.automation.WorkflowState
import com.keepsake.server.domain.automation.ExecutionRecord
import io.mockk.every
import io.mockk.mockk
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

class AutomationEventControllerTest {
    private val owner: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val repo = mockk<AutomationRepository>()
    private val service = AutomationService(repo, clock = { 1_000L })
    private lateinit var mvc: MockMvc
    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    @BeforeEach fun setUp() { mvc = TestMvc.build(AutomationEventController(service)) }

    @Test fun `valid event is accepted and invalid type is rejected`() {
        every { repo.documentOwned(any(), any()) } returns true
        every { repo.enqueueEvent(any()) } returns true
        mvc.perform(post("/api/v1/automation/events").principal(principal()).contentType(MediaType.APPLICATION_JSON)
            .content("""{"type":"DOCUMENT_IMPORTED","aggregateId":"d1","occurredAt":1000}"""))
            .andExpect(status().isAccepted).andExpect(jsonPath("$.accepted").value(true))
        mvc.perform(post("/api/v1/automation/events").principal(principal()).contentType(MediaType.APPLICATION_JSON)
            .content("""{"type":"BAD","aggregateId":"d1","occurredAt":1000}"""))
            .andExpect(status().isBadRequest).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
    }

    @Test fun `executions and audit lists are account scoped`() {
        every { repo.executions(owner.toString(), 10) } returns listOf(ExecutionRecord("x1", owner.toString(), "e1", "r1", state = WorkflowState.COMPLETED))
        every { repo.audits(owner.toString(), 10) } returns listOf(AuditRecord("a1", owner.toString(), phase = "TEST", message = "ok", occurredAt = 10L))
        mvc.perform(get("/api/v1/automation/executions?limit=10").principal(principal()))
            .andExpect(status().isOk).andExpect(jsonPath("$[0].state").value("COMPLETED"))
        mvc.perform(get("/api/v1/automation/audit?limit=10").principal(principal()))
            .andExpect(status().isOk).andExpect(jsonPath("$[0].phase").value("TEST"))
    }
}
