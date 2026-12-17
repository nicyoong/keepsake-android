package com.keepsake.server.api.automation

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.automation.*
import io.mockk.*
import java.util.UUID
import org.junit.jupiter.api.*
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

class AutomationRuleControllerTest {
    private val owner: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val service = mockk<AutomationService>()
    private lateinit var mvc: MockMvc
    private val rule = AutomationRule("r1", owner.toString(), "Rule", trigger = RuleTrigger.FIELD_CONFIRMED, conditions = emptyList(), actions = listOf(RuleAction.MarkForReview("check")), createdAt = 10L)
    private val suggestion = SuggestionRecord("s1", owner.toString(), "INVOICE_DUE", "d1", null, "due_date", "2026-06-01", "evidence", false, "k1", createdAt = 10L)
    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)
    @BeforeEach fun setUp() {
        mockkStatic("com.keepsake.server.domain.automation.AutomationRuleOpsKt", "com.keepsake.server.domain.automation.AutomationUserOpsKt")
        mvc = TestMvc.build(AutomationRuleController(service))
    }
    @AfterEach fun tearDown() = unmockkAll()
    @Test fun `rules create list enable and delete`() {
        every { service.listRules(owner) } returns listOf(rule); every { service.createRuleFromTemplate(owner, "INVOICE_DUE") } returns rule
        every { service.setRuleEnabled(owner, "r1", false) } returns rule.copy(enabled = false, version = 2); every { service.deleteRule(owner, "r1") } returns true
        mvc.perform(get("/api/v1/automation/rules").principal(principal())).andExpect(status().isOk).andExpect(jsonPath("$[0].actions[0]").value("MarkForReview"))
        mvc.perform(post("/api/v1/automation/rules").principal(principal()).contentType(MediaType.APPLICATION_JSON).content("""{"template":"INVOICE_DUE"}""")).andExpect(status().isCreated).andExpect(jsonPath("$.id").value("r1"))
        mvc.perform(patch("/api/v1/automation/rules/r1/enabled").principal(principal()).contentType(MediaType.APPLICATION_JSON).content("""{"enabled":false}""")).andExpect(status().isOk).andExpect(jsonPath("$.enabled").value(false))
        mvc.perform(delete("/api/v1/automation/rules/r1").principal(principal())).andExpect(status().isNoContent)
    }
    @Test fun `suggestions need approval or dismissal`() {
        every { service.listSuggestions(owner) } returns listOf(suggestion); every { service.approveSuggestion(owner, "s1") } returns rule; every { service.dismissSuggestion(owner, "s1") } returns suggestion.copy(status = "DISMISSED")
        mvc.perform(get("/api/v1/automation/suggestions").principal(principal())).andExpect(status().isOk).andExpect(jsonPath("$[0].template").value("INVOICE_DUE"))
        mvc.perform(post("/api/v1/automation/suggestions/s1/approve").principal(principal())).andExpect(status().isOk).andExpect(jsonPath("$.id").value("r1"))
        mvc.perform(post("/api/v1/automation/suggestions/s1/dismiss").principal(principal())).andExpect(status().isOk).andExpect(jsonPath("$.status").value("DISMISSED"))
    }
}
